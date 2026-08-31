package com.schoolmate.fee.service;

import com.schoolmate.academic.entity.SchoolClass;
import com.schoolmate.academic.entity.Term;
import com.schoolmate.academic.repository.SchoolClassRepository;
import com.schoolmate.academic.repository.TermRepository;
import com.schoolmate.audit.service.AuditService;
import com.schoolmate.common.ApiException;
import com.schoolmate.fee.dto.FeeStructureRequest;
import com.schoolmate.fee.dto.FeeStructureResponse;
import com.schoolmate.fee.dto.InvoiceResponse;
import com.schoolmate.fee.entity.FeeStructure;
import com.schoolmate.fee.entity.Invoice;
import com.schoolmate.fee.enums.InvoiceStatus;
import com.schoolmate.fee.repository.FeeStructureRepository;
import com.schoolmate.fee.repository.InvoiceRepository;
import com.schoolmate.payment.PaymentInitResponse;
import com.schoolmate.payment.PaystackService;
import com.schoolmate.security.TenantContext;
import com.schoolmate.student.entity.Student;
import com.schoolmate.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TermRepository termRepository;
    private final PaystackService paystackService;
    private final AuditService auditService;

    public FeeService(FeeStructureRepository feeStructureRepository, InvoiceRepository invoiceRepository,
                       StudentRepository studentRepository, SchoolClassRepository schoolClassRepository,
                       TermRepository termRepository, PaystackService paystackService, AuditService auditService) {
        this.feeStructureRepository = feeStructureRepository;
        this.invoiceRepository = invoiceRepository;
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.termRepository = termRepository;
        this.paystackService = paystackService;
        this.auditService = auditService;
    }

    public List<FeeStructureResponse> listFeeStructures() {
        return feeStructureRepository.findAllBySchoolId(TenantContext.get()).stream()
                .map(FeeStructureResponse::from).toList();
    }

    public FeeStructureResponse createFeeStructure(FeeStructureRequest request) {
        SchoolClass schoolClass = schoolClassRepository.findById(request.classId())
                .orElseThrow(() -> ApiException.notFound("Class not found"));
        Term term = termRepository.findById(request.termId())
                .orElseThrow(() -> ApiException.notFound("Term not found"));

        FeeStructure fee = new FeeStructure();
        fee.setSchoolId(TenantContext.get());
        fee.setSchoolClass(schoolClass);
        fee.setTerm(term);
        fee.setName(request.name());
        fee.setAmount(request.amount());
        fee = feeStructureRepository.save(fee);
        auditService.log("FEE_STRUCTURE_CREATED", "FeeStructure", fee.getId(),
                fee.getName() + " — " + schoolClass.getName() + " (" + fee.getAmount() + ")");
        return FeeStructureResponse.from(fee);
    }

    /** Generates one invoice per fee structure for every student in a class arm's class, for a term. */
    public List<InvoiceResponse> generateInvoices(UUID classArmId, UUID termId) {
        List<Student> students = studentRepository.findAllByClassArmId(classArmId);
        if (students.isEmpty()) {
            return List.of();
        }

        UUID schoolClassId = students.get(0).getClassArm().getSchoolClass().getId();
        List<FeeStructure> fees = feeStructureRepository.findAllBySchoolClassIdAndTermId(schoolClassId, termId);

        List<InvoiceResponse> results = students.stream()
                .flatMap(student -> fees.stream().map(fee -> generateOne(student, fee)))
                .map(InvoiceResponse::from)
                .toList();

        auditService.log("INVOICES_GENERATED", "Invoice", null, results.size() + " invoice(s) for class arm " + classArmId);
        return results;
    }

    public List<InvoiceResponse> listInvoicesForStudent(UUID studentId) {
        return invoiceRepository.findAllByStudentId(studentId).stream().map(InvoiceResponse::from).toList();
    }

    public PaymentInitResponse initiatePayment(UUID invoiceId, String callbackUrl) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> ApiException.notFound("Invoice not found"));

        BigDecimal outstanding = invoice.getAmountDue().subtract(invoice.getAmountPaid());
        String email = invoice.getStudent().getGuardianEmail() != null
                ? invoice.getStudent().getGuardianEmail()
                : "guardian@schoolmate.ng";

        PaymentInitResponse init = paystackService.initialize(email, outstanding, callbackUrl);
        invoice.setPaystackReference(init.reference());
        invoiceRepository.save(invoice);
        return init;
    }

    public InvoiceResponse confirmPayment(String reference) {
        Invoice invoice = invoiceRepository.findByPaystackReference(reference)
                .orElseThrow(() -> ApiException.notFound("Invoice not found for this reference"));

        if (paystackService.verify(reference)) {
            invoice.setAmountPaid(invoice.getAmountDue());
            invoice.setStatus(InvoiceStatus.PAID);
            invoiceRepository.save(invoice);
        }

        return InvoiceResponse.from(invoice);
    }

    private Invoice generateOne(Student student, FeeStructure fee) {
        Invoice invoice = new Invoice();
        invoice.setSchoolId(TenantContext.get());
        invoice.setStudent(student);
        invoice.setTerm(fee.getTerm());
        invoice.setDescription(fee.getName());
        invoice.setAmountDue(fee.getAmount());
        return invoiceRepository.save(invoice);
    }
}
