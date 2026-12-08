package com.tutorsync.user.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.user.dto.*;
import com.tutorsync.user.service.TutorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/tutors")
@RequiredArgsConstructor
@Tag(name = "Tutors", description = "Tutor discovery, subjects, and reviews")
public class TutorController {

    private final TutorService tutorService;

    @GetMapping
    @Operation(summary = "Search approved tutors by keyword, subject, max rate, and min rating")
    public ResponseEntity<ApiResponse<Page<TutorResponse>>> searchTutors(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) BigDecimal maxRate,
            @RequestParam(required = false) BigDecimal minRating,
            @PageableDefault(size = 12) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                tutorService.searchTutors(keyword, subject, maxRate, minRating, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get tutor details by tutor ID or user ID")
    public ResponseEntity<ApiResponse<TutorResponse>> getTutor(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(tutorService.getTutorById(id)));
    }

    @GetMapping("/internal/{userId}")
    @Operation(summary = "Internal endpoint for booking-service to verify tutor")
    public TutorResponse getTutorInternal(@PathVariable UUID userId) {
        return tutorService.getTutorById(userId);
    }

    @PutMapping("/me/subjects")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Update taught subjects for the authenticated tutor")
    public ResponseEntity<ApiResponse<TutorResponse>> updateSubjects(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @Valid @RequestBody UpdateTutorSubjectsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Subjects updated", tutorService.updateSubjects(userId, request.getSubjectIds())));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "List reviews for a tutor")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getReviews(
            @PathVariable UUID id,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(tutorService.getTutorReviews(id, pageable)));
    }

    @PostMapping("/{id}/reviews")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit a review for a tutor (students only)")
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID studentUserId,
            @Valid @RequestBody CreateReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Review submitted", tutorService.addReview(id, studentUserId, request)));
    }
}
