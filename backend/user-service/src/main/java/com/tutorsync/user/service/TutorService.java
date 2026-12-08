package com.tutorsync.user.service;

import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.user.dto.*;
import com.tutorsync.user.entity.Review;
import com.tutorsync.user.entity.StudentProfile;
import com.tutorsync.user.entity.Subject;
import com.tutorsync.user.entity.TutorProfile;
import com.tutorsync.user.repository.ReviewRepository;
import com.tutorsync.user.repository.StudentProfileRepository;
import com.tutorsync.user.repository.SubjectRepository;
import com.tutorsync.user.repository.TutorProfileRepository;
import jakarta.persistence.criteria.Join;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TutorService {

    private final TutorProfileRepository tutorRepository;
    private final StudentProfileRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final ReviewRepository reviewRepository;

    @Transactional(readOnly = true)
    public Page<TutorResponse> searchTutors(
            String keyword, String subject, BigDecimal maxRate, BigDecimal minRating, Pageable pageable) {

        Specification<TutorProfile> spec = (root, query, cb) -> cb.isTrue(root.get("approved"));

        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("fullName")), pattern),
                    cb.like(cb.lower(root.get("bio")), pattern),
                    cb.like(cb.lower(root.get("qualifications")), pattern)
            ));
        }
        if (subject != null && !subject.isBlank()) {
            spec = spec.and((root, query, cb) -> {
                Join<TutorProfile, Subject> subjects = root.join("subjects");
                return cb.equal(cb.lower(subjects.get("name")), subject.trim().toLowerCase());
            });
        }
        if (maxRate != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("hourlyRate"), maxRate));
        }
        if (minRating != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("avgRating"), minRating));
        }

        return tutorRepository.findAll(spec, pageable).map(this::toTutorResponse);
    }

    @Transactional(readOnly = true)
    public TutorResponse getTutorById(UUID tutorId) {
        TutorProfile tutor = tutorRepository.findById(tutorId)
                .or(() -> tutorRepository.findByUserId(tutorId))
                .orElseThrow(() -> new ResourceNotFoundException("Tutor", tutorId));
        return toTutorResponse(tutor);
    }

    @Transactional(readOnly = true)
    public Page<TutorResponse> listAllTutorsForAdmin(Pageable pageable) {
        return tutorRepository.findAll(pageable).map(this::toTutorResponse);
    }

    @Transactional
    public TutorResponse updateSubjects(UUID userId, Set<Long> subjectIds) {
        TutorProfile tutor = tutorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("TutorProfile", userId));
        List<Subject> subjects = subjectRepository.findAllById(subjectIds);
        tutor.setSubjects(new HashSet<>(subjects));
        return toTutorResponse(tutorRepository.save(tutor));
    }

    @Transactional
    public TutorResponse setApproval(UUID tutorId, boolean approved) {
        TutorProfile tutor = tutorRepository.findById(tutorId)
                .or(() -> tutorRepository.findByUserId(tutorId))
                .orElseThrow(() -> new ResourceNotFoundException("Tutor", tutorId));
        tutor.setApproved(approved);
        return toTutorResponse(tutorRepository.save(tutor));
    }

    @Transactional
    public ReviewResponse addReview(UUID tutorId, UUID studentUserId, CreateReviewRequest request) {
        if (request.getBookingId() != null && reviewRepository.existsByBookingId(request.getBookingId())) {
            throw new ConflictException("A review has already been submitted for this booking");
        }

        TutorProfile tutor = tutorRepository.findById(tutorId)
                .or(() -> tutorRepository.findByUserId(tutorId))
                .orElseThrow(() -> new ResourceNotFoundException("Tutor", tutorId));

        String studentName = studentRepository.findByUserId(studentUserId)
                .map(StudentProfile::getFullName)
                .orElse("Student");

        Review review = reviewRepository.save(Review.builder()
                .tutor(tutor)
                .studentId(studentUserId)
                .studentName(studentName)
                .bookingId(request.getBookingId())
                .rating(request.getRating())
                .comment(request.getComment())
                .build());

        Double avg = reviewRepository.calculateAverageRating(tutor.getId());
        int count = reviewRepository.countByTutorId(tutor.getId());
        tutor.setAvgRating(BigDecimal.valueOf(avg != null ? avg : 0.0).setScale(2, RoundingMode.HALF_UP));
        tutor.setTotalReviews(count);
        tutorRepository.save(tutor);

        return ReviewResponse.builder()
                .id(review.getId())
                .studentId(review.getStudentId())
                .studentName(review.getStudentName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> getTutorReviews(UUID tutorId, Pageable pageable) {
        TutorProfile tutor = tutorRepository.findById(tutorId)
                .or(() -> tutorRepository.findByUserId(tutorId))
                .orElseThrow(() -> new ResourceNotFoundException("Tutor", tutorId));
        return reviewRepository.findByTutorIdOrderByCreatedAtDesc(tutor.getId(), pageable)
                .map(r -> ReviewResponse.builder()
                        .id(r.getId())
                        .studentId(r.getStudentId())
                        .studentName(r.getStudentName())
                        .rating(r.getRating())
                        .comment(r.getComment())
                        .createdAt(r.getCreatedAt())
                        .build());
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listSubjects() {
        return subjectRepository.findAllByOrderByNameAsc().stream()
                .map(s -> SubjectResponse.builder()
                        .id(s.getId())
                        .name(s.getName())
                        .category(s.getCategory())
                        .description(s.getDescription())
                        .build())
                .toList();
    }

    private TutorResponse toTutorResponse(TutorProfile t) {
        return TutorResponse.builder()
                .id(t.getId())
                .userId(t.getUserId())
                .fullName(t.getFullName())
                .bio(t.getBio())
                .qualifications(t.getQualifications())
                .yearsOfExperience(t.getYearsOfExperience())
                .hourlyRate(t.getHourlyRate())
                .approved(t.isApproved())
                .avgRating(t.getAvgRating())
                .totalReviews(t.getTotalReviews())
                .profileImageUrl(t.getProfileImageUrl())
                .subjects(t.getSubjects().stream()
                        .map(s -> SubjectResponse.builder()
                                .id(s.getId())
                                .name(s.getName())
                                .category(s.getCategory())
                                .description(s.getDescription())
                                .build())
                        .toList())
                .build();
    }
}
