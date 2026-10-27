package com.schoolmate.paymentsystem.schoolfees.repository;

import com.schoolmate.paymentsystem.schoolfees.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findAllBySchoolId(UUID schoolId);

    Optional<Invoice> findByIdAndSchoolId(UUID id, UUID schoolId);

    List<Invoice> findAllBySchoolIdAndStudentId(UUID schoolId, UUID studentId);

    Optional<Invoice> findByPaystackReference(String reference);

    Optional<Invoice> findBySchoolIdAndStudentIdAndTermIdAndDescription(UUID schoolId, UUID studentId, UUID termId, String description);

    boolean existsBySchoolIdAndStudentIdAndTermIdAndDescription(UUID schoolId, UUID studentId, UUID termId, String description);

    @Query("select coalesce(sum(i.amountDue - i.amountPaid), 0) from Invoice i " +
            "where i.schoolId = :schoolId and i.status <> com.schoolmate.paymentsystem.schoolfees.enums.InvoiceStatus.PAID")
    BigDecimal sumOutstandingBySchoolId(@Param("schoolId") UUID schoolId);
}
