package com.schoolmate.fee.repository;

import com.schoolmate.fee.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    List<Invoice> findAllBySchoolId(UUID schoolId);

    List<Invoice> findAllByStudentId(UUID studentId);

    Optional<Invoice> findByPaystackReference(String reference);

    @Query("select coalesce(sum(i.amountDue - i.amountPaid), 0) from Invoice i " +
            "where i.schoolId = :schoolId and i.status <> com.schoolmate.fee.enums.InvoiceStatus.PAID")
    BigDecimal sumOutstandingBySchoolId(@Param("schoolId") UUID schoolId);
}
