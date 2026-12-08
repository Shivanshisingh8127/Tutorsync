package com.tutorsync.payment.repository;

import com.tutorsync.payment.entity.PaymentEntity;
import com.tutorsync.payment.entity.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {
    Optional<PaymentEntity> findByIdempotencyKey(String idempotencyKey);
    boolean existsByBookingIdAndStatus(UUID bookingId, PaymentStatus status);
    Page<PaymentEntity> findByStudentIdOrderByCreatedAtDesc(UUID studentId, Pageable pageable);
    Page<PaymentEntity> findByTutorIdOrderByCreatedAtDesc(UUID tutorId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.tutorEarnings), 0) FROM PaymentEntity p WHERE p.tutorId = :tutorId AND p.status = 'COMPLETED'")
    BigDecimal sumTutorEarnings(UUID tutorId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM PaymentEntity p WHERE p.status = 'COMPLETED'")
    BigDecimal sumTotalRevenue();

    long countByStatus(PaymentStatus status);
}
