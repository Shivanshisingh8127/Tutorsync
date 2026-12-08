package com.tutorsync.user.repository;

import com.tutorsync.user.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByTutorIdOrderByCreatedAtDesc(UUID tutorId, Pageable pageable);
    boolean existsByBookingId(UUID bookingId);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.tutor.id = :tutorId")
    Double calculateAverageRating(UUID tutorId);

    int countByTutorId(UUID tutorId);
}
