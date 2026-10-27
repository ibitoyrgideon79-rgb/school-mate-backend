package com.schoolmate.paymentsystem.schoolfees.service;

import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.academicmanagement.setup.repository.SchoolClassRepository;
import com.schoolmate.academicmanagement.setup.repository.TermRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.systemservices.shared.ApiException;
import com.schoolmate.paymentsystem.schoolfees.dto.FeeStructureRequest;
import com.schoolmate.paymentsystem.schoolfees.dto.FeeStructureResponse;
import com.schoolmate.paymentsystem.schoolfees.dto.InvoiceResponse;
import com.schoolmate.paymentsystem.schoolfees.entity.FeeStructure;
import com.schoolmate.paymentsystem.schoolfees.entity.Invoice;
import com.schoolmate.paymentsystem.schoolfees.entity.PaymentTransaction;
import com.schoolmate.paymentsystem.schoolfees.enums.InvoiceStatus;
import com.schoolmate.paymentsystem.schoolfees.repository.FeeStructureRepository;
import com.schoolmate.paymentsystem.schoolfees.repository.InvoiceRepository;
import com.schoolmate.paymentsystem.schoolfees.repository.PaymentTransactionRepository;
import com.schoolmate.paymentsystem.integrations.paystack.dto.PaymentInitResponse;
import com.schoolmate.paymentsystem.integrations.paystack.service.PaystackService;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * {@code @Transactional} at class level: FeeStructureResponse/InvoiceResponse read
 * getSchoolClass()/getTerm()/getStudent() on entities loaded without a fetch join — see
 * AcademicService for why that needs to happen inside the loading transaction, not after.
 */
@Service
@Transactional
public class FeeService {

    private final FeeStructureRepository feeStructureRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TermRepository termRepository;
    private final PaystackService paystackService;
    private final AuditService auditService;

    public FeeService(FeeStructureRepository feeStructureRepository, InvoiceRepository invoiceRepository,
                       PaymentTransactionRepository transactionRepository, StudentRepository studentRepository,
                       SchoolClassRepository schoolClassRepository, TermRepository termRepository,
                       PaystackService paystackService, AuditService auditService) {
        this.feeStructureRepository = feeStructureRepository;
        this.invoiceRepository = invoiceRepository;
        this.transactionRepository = transactionRepository;
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.termRepository = termRepository;
        this.paystackService = paystackService;
        this.auditService = auditService;
    }

    public List<FeeStructureResponse> listFeeStructures() {
        UUID schoolId = TenantContext.require();
        return feeStructureRepository.findAllBySchoolId(schoolId).stream()
                .map(FeeStructureResponse::from).toList();
    }

    public FeeStructureResponse createFeeStructure(FeeStructureRequest request) {
        UUID schoolId = TenantContext.require();
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.classId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Class not found"));
        Term term = termRepository.findByIdAndSchoolId(request.termId(), schoolId)
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        FeeStructure fee = new FeeStructure();
        fee.setSchoolId(schoolId);
        fee.setSchoolClass(schoolClass);
        fee.setTerm(term);
        fee.setName(request.name());
        fee.setAmount(request.amount());
        fee = feeStructureRepository.save(fee);
        auditService.log("FEE_STRUCTURE_CREATED", "FeeStructure", fee.getId(),
                fee.getName() + " — " + schoolClass.getName() + " (" + fee.getAmount() + ")");
        return FeeStructureResponse.from(fee);
    }

    /**
     * Generates one invoice per fee structure for every student in a class arm's class, for a term.
     * Strictly idempotent: will NOT create duplicate invoices if already generated.
     */
    public List<InvoiceResponse> generateInvoices(UUID classArmId, UUID termId) {
        UUID schoolId = TenantContext.require();
        List<Student> students = studentRepository.findAllBySchoolIdAndClassArmId(schoolId, classArmId);
        if (students.isEmpty()) {
            return List.of();
        }

        UUID schoolClassId = students.get(0).getClassArm().getSchoolClass().getId();
        List<FeeStructure> fees = feeStructureRepository.findAllBySchoolIdAndSchoolClassIdAndTermId(schoolId, schoolClassId, termId);

        List<InvoiceResponse> results = students.stream()
                .flatMap(student -> fees.stream().map(fee -> getOrCreateInvoice(schoolId, student, fee)))
                .map(InvoiceResponse::from)
                .toList();

        auditService.log("INVOICES_GENERATED", "Invoice", null, results.size() + " invoice(s) for class arm " + classArmId);
        return results;
    }

    public List<InvoiceResponse> listInvoicesForStudent(UUID studentId) {
        UUID schoolId = TenantContext.require();
        studentRepository.findByIdAndSchoolId(studentId, schoolId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        return invoiceRepository.findAllBySchoolIdAndStudentId(schoolId, studentId).stream().map(InvoiceResponse::from).toList();
    }

    public PaymentInitResponse initiatePayment(UUID invoiceId, String callbackUrl) {
        UUID schoolId = TenantContext.require();
        Invoice invoice = invoiceRepository.findByIdAndSchoolId(invoiceId, schoolId)
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw ApiException.badRequest("Invoice is already fully paid");
        }

        BigDecimal outstanding = invoice.getAmountDue().subtract(invoice.getAmountPaid());
        String email = invoice.getStudent().getGuardianEmail() != null
                ? invoice.getStudent().getGuardianEmail()
                : "guardian@schoolmate.ng";

        PaymentInitResponse init = paystackService.initialize(email, outstanding, callbackUrl);
        invoice.setPaystackReference(init.reference());
        invoiceRepository.save(invoice);
        return init;
    }

    /**
     * Confirms payment for an invoice with strict idempotency and audit transaction logging.
     * Prevents double processing and multiple credit entries for the same reference.
     */
    public InvoiceResponse confirmPayment(String reference) {
        Invoice invoice = invoiceRepository.findByPaystackReference(reference)
                .orElseThrow(() -> ApiException.notFound("Invoice not found for this reference"));

        // Idempotency: If already paid and recorded, return immediately
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            return InvoiceResponse.from(invoice);
        }

        if (paystackService.verify(reference)) {
            Instant now = Instant.now();
            invoice.setAmountPaid(invoice.getAmountDue());
            invoice.setStatus(InvoiceStatus.PAID);
            invoice.setPaidAt(now);
            invoice.setReceiptNumber("REC-" + System.currentTimeMillis() + "-" + reference.substring(0, Math.min(6, reference.length())).toUpperCase());
            invoice = invoiceRepository.save(invoice);

            // Record immutable financial ledger transaction if not already present
            if (!transactionRepository.existsByReference(reference)) {
                PaymentTransaction transaction = new PaymentTransaction();
                transaction.setSchoolId(invoice.getSchoolId());
                transaction.setInvoice(invoice);
                transaction.setReference(reference);
                transaction.setAmount(invoice.getAmountDue());
                transaction.setStatus("SUCCESS");
                transaction.setGateway("PAYSTACK");
                transaction.setPaidAt(now);
                transactionRepository.save(transaction);
            }

            auditService.log(invoice.getSchoolId(), null, "INVOICE_PAID", "Invoice", invoice.getId(),
                    "Paid " + invoice.getAmountDue() + " via " + reference + ", Receipt: " + invoice.getReceiptNumber());
        }

        return InvoiceResponse.from(invoice);
    }

    private Invoice getOrCreateInvoice(UUID schoolId, Student student, FeeStructure fee) {
        return invoiceRepository.findBySchoolIdAndStudentIdAndTermIdAndDescription(
                schoolId, student.getId(), fee.getTerm().getId(), fee.getName()
        ).orElseGet(() -> {
            Invoice invoice = new Invoice();
            invoice.setSchoolId(schoolId);
            invoice.setStudent(student);
            invoice.setTerm(fee.getTerm());
            invoice.setDescription(fee.getName());
            invoice.setAmountDue(fee.getAmount());
            return invoiceRepository.save(invoice);
        });
    }
}
