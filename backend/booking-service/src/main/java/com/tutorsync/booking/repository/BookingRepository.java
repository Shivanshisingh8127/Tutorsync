package com.tutorsync.booking.repository;

import com.tutorsync.booking.entity.BookingEntity;
import com.tutorsync.booking.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<BookingEntity, UUID> {

    Page<BookingEntity> findByStudentIdOrderByStartAtDesc(UUID studentId, Pageable pageable);

    Page<BookingEntity> findByTutorIdOrderByStartAtDesc(UUID tutorId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM BookingEntity b
            WHERE b.tutorId = :tutorId
              AND b.status IN :activeStatuses
              AND b.startAt < :endAt
              AND b.endAt > :startAt
            """)
    List<BookingEntity> findOverlappingBookingsForTutor(
            UUID tutorId, Instant startAt, Instant endAt, List<BookingStatus> activeStatuses);

    @Query("""
            SELECT COUNT(b) > 0 FROM BookingEntity b
            WHERE b.tutorId = :tutorId
              AND b.id <> :excludeBookingId
              AND b.status IN :activeStatuses
              AND b.startAt < :endAt
              AND b.endAt > :startAt
            """)
    boolean existsOverlappingExcludingBooking(
            UUID tutorId, UUID excludeBookingId, Instant startAt, Instant endAt, List<BookingStatus> activeStatuses);
}
