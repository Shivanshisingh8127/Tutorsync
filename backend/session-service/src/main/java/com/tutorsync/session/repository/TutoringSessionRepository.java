package com.tutorsync.session.repository;

import com.tutorsync.session.entity.TutoringSessionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TutoringSessionRepository extends JpaRepository<TutoringSessionEntity, UUID> {
    Optional<TutoringSessionEntity> findByBookingId(UUID bookingId);
    Page<TutoringSessionEntity> findByStudentIdOrTutorIdOrderByCreatedAtDesc(
            UUID studentId, UUID tutorId, Pageable pageable);
}
