package com.schoolmate.paymentsystem.schoolfees.service;

import com.schoolmate.academicmanagement.setup.entity.ClassArm;
import com.schoolmate.academicmanagement.setup.entity.SchoolClass;
import com.schoolmate.academicmanagement.setup.entity.Term;
import com.schoolmate.academicmanagement.setup.repository.SchoolClassRepository;
import com.schoolmate.academicmanagement.setup.repository.TermRepository;
import com.schoolmate.activityhistory.activity.service.AuditService;
import com.schoolmate.paymentsystem.integrations.paystack.service.PaystackService;
import com.schoolmate.paymentsystem.schoolfees.dto.FeeStructureRequest;
import com.schoolmate.paymentsystem.schoolfees.entity.FeeStructure;
import com.schoolmate.paymentsystem.schoolfees.entity.Invoice;
import com.schoolmate.paymentsystem.schoolfees.entity.PaymentTransaction;
import com.schoolmate.paymentsystem.schoolfees.enums.InvoiceStatus;
import com.schoolmate.paymentsystem.schoolfees.repository.FeeStructureRepository;
import com.schoolmate.paymentsystem.schoolfees.repository.InvoiceRepository;
import com.schoolmate.paymentsystem.schoolfees.repository.PaymentTransactionRepository;
import com.schoolmate.studentmanagement.records.entity.Student;
import com.schoolmate.studentmanagement.records.repository.StudentRepository;
import com.schoolmate.systemservices.security.tenant.TenantContext;
import com.schoolmate.systemservices.shared.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock
    private FeeStructureRepository feeStructureRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private PaymentTransactionRepository transactionRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private SchoolClassRepository schoolClassRepository;
    @Mock
    private TermRepository termRepository;
    @Mock
    private PaystackService paystackService;
    @Mock
    private AuditService auditService;

    private FeeService feeService;
    private final UUID schoolId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        feeService = new FeeService(
                feeStructureRepository,
                invoiceRepository,
                transactionRepository,
                studentRepository,
                schoolClassRepository,
                termRepository,
                paystackService,
                auditService
        );
        TenantContext.set(schoolId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void createFeeStructure_rejectsClassFromAnotherSchool() {
        UUID otherClassId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();

        when(schoolClassRepository.findByIdAndSchoolId(otherClassId, schoolId)).thenReturn(Optional.empty());

        FeeStructureRequest request = new FeeStructureRequest(otherClassId, termId, "Tuition", BigDecimal.valueOf(50000));

        assertThatThrownBy(() -> feeService.createFeeStructure(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Class not found");

        verify(feeStructureRepository, never()).save(any());
    }

    @Test
    void createFeeStructure_savesScopedToSchool() {
        UUID classId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setId(classId);
        schoolClass.setSchoolId(schoolId);
        schoolClass.setName("SS 1");

        Term term = new Term();
        term.setId(termId);
        term.setSchoolId(schoolId);
        term.setLabel("First Term");

        when(schoolClassRepository.findByIdAndSchoolId(classId, schoolId)).thenReturn(Optional.of(schoolClass));
        when(termRepository.findByIdAndSchoolId(termId, schoolId)).thenReturn(Optional.of(term));
        when(feeStructureRepository.save(any(FeeStructure.class))).thenAnswer(inv -> inv.getArgument(0));

        FeeStructureRequest request = new FeeStructureRequest(classId, termId, "Tuition", BigDecimal.valueOf(50000));
        var response = feeService.createFeeStructure(request);

        assertThat(response.name()).isEqualTo("Tuition");
        assertThat(response.amount()).isEqualByComparingTo(BigDecimal.valueOf(50000));

        ArgumentCaptor<FeeStructure> captor = ArgumentCaptor.forClass(FeeStructure.class);
        verify(feeStructureRepository).save(captor.capture());
        assertThat(captor.getValue().getSchoolId()).isEqualTo(schoolId);
    }

    @Test
    void generateInvoices_isIdempotent_doesNotDuplicateExistingInvoices() {
        UUID armId = UUID.randomUUID();
        UUID termId = UUID.randomUUID();
        UUID classId = UUID.randomUUID();

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setId(classId);

        ClassArm arm = new ClassArm();
        arm.setId(armId);
        arm.setSchoolClass(schoolClass);

        Student student = new Student();
        student.setId(UUID.randomUUID());
        student.setClassArm(arm);
        student.setFullName("Kelechi Iheanacho");

        Term term = new Term();
        term.setId(termId);

        FeeStructure fee = new FeeStructure();
        fee.setName("Exam Fee");
        fee.setAmount(BigDecimal.valueOf(15000));
        fee.setTerm(term);

        Invoice existingInvoice = new Invoice();
        existingInvoice.setId(UUID.randomUUID());
        existingInvoice.setSchoolId(schoolId);
        existingInvoice.setStudent(student);
        existingInvoice.setTerm(term);
        existingInvoice.setDescription("Exam Fee");
        existingInvoice.setAmountDue(BigDecimal.valueOf(15000));

        when(studentRepository.findAllBySchoolIdAndClassArmId(schoolId, armId)).thenReturn(List.of(student));
        when(feeStructureRepository.findAllBySchoolIdAndSchoolClassIdAndTermId(schoolId, classId, termId)).thenReturn(List.of(fee));
        when(invoiceRepository.findBySchoolIdAndStudentIdAndTermIdAndDescription(schoolId, student.getId(), termId, "Exam Fee"))
                .thenReturn(Optional.of(existingInvoice));

        var result = feeService.generateInvoices(armId, termId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(existingInvoice.getId());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void confirmPayment_recordsTransactionAndGeneratesReceipt() {
        String reference = "PAY_REF_123456";

        Student student = new Student();
        student.setId(UUID.randomUUID());
        student.setFullName("Amaka Okafor");

        Invoice invoice = new Invoice();
        invoice.setId(UUID.randomUUID());
        invoice.setSchoolId(schoolId);
        invoice.setStudent(student);
        invoice.setAmountDue(BigDecimal.valueOf(75000));
        invoice.setAmountPaid(BigDecimal.ZERO);
        invoice.setStatus(InvoiceStatus.PENDING);
        invoice.setPaystackReference(reference);

        when(invoiceRepository.findByPaystackReference(reference)).thenReturn(Optional.of(invoice));
        when(paystackService.verify(reference)).thenReturn(true);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.existsByReference(reference)).thenReturn(false);

        var response = feeService.confirmPayment(reference);

        assertThat(response.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(response.amountPaid()).isEqualByComparingTo(BigDecimal.valueOf(75000));
        assertThat(response.receiptNumber()).startsWith("REC-");
        assertThat(response.paidAt()).isNotNull();

        verify(transactionRepository).save(any(PaymentTransaction.class));
    }

    @Test
    void confirmPayment_isIdempotent_whenAlreadyPaid() {
        String reference = "PAY_REF_ALREADY_PAID";

        Student student = new Student();
        student.setId(UUID.randomUUID());
        student.setFullName("Amaka Okafor");

        Invoice invoice = new Invoice();
        invoice.setId(UUID.randomUUID());
        invoice.setSchoolId(schoolId);
        invoice.setStudent(student);
        invoice.setAmountDue(BigDecimal.valueOf(75000));
        invoice.setAmountPaid(BigDecimal.valueOf(75000));
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaystackReference(reference);
        invoice.setReceiptNumber("REC-EXISTING");

        when(invoiceRepository.findByPaystackReference(reference)).thenReturn(Optional.of(invoice));

        var response = feeService.confirmPayment(reference);

        assertThat(response.status()).isEqualTo(InvoiceStatus.PAID);
        assertThat(response.receiptNumber()).isEqualTo("REC-EXISTING");
        verify(paystackService, never()).verify(any());
        verify(invoiceRepository, never()).save(any());
    }
}
