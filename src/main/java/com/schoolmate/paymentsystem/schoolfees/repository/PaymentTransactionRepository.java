package com.schoolmate.paymentsystem.schoolfees.repository;

import com.schoolmate.paymentsystem.schoolfees.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {
    Optional<PaymentTransaction> findByReference(String reference);

    boolean existsByReference(String reference);

    List<PaymentTransaction> findAllBySchoolIdAndInvoiceId(UUID schoolId, UUID invoiceId);
}
