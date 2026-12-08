package com.tutorsync.assignment.controller;

import com.tutorsync.assignment.dto.*;
import com.tutorsync.assignment.service.AssignmentService;
import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.common.security.UserRole;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Assignments", description = "Assignment creation, student submission, and tutor evaluation")
public class AssignmentController {

    private final AssignmentService assignmentService;

    @PostMapping("/api/assignments")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Create an assignment for a student (tutors only)")
    public ResponseEntity<ApiResponse<AssignmentResponse>> create(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId,
            @Valid @RequestBody CreateAssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assignment created", assignmentService.createAssignment(tutorUserId, request)));
    }

    @GetMapping("/api/assignments")
    @Operation(summary = "List assignments for current student or tutor")
    public ResponseEntity<ApiResponse<Page<AssignmentResponse>>> list(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.listAssignments(userId, role, pageable)));
    }

    @PostMapping("/api/assignments/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit an assignment before deadline (students only)")
    public ResponseEntity<ApiResponse<SubmissionResponse>> submit(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID studentUserId,
            @Valid @RequestBody SubmitAssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assignment submitted", assignmentService.submitAssignment(id, studentUserId, request)));
    }

    @GetMapping("/api/assignments/{id}/submissions")
    @Operation(summary = "List submissions for an assignment")
    public ResponseEntity<ApiResponse<List<SubmissionResponse>>> getSubmissions(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getSubmissions(id, userId, role)));
    }

    @PutMapping("/api/submissions/{id}/evaluate")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Grade and provide feedback on a student submission (tutors only)")
    public ResponseEntity<ApiResponse<SubmissionResponse>> evaluate(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId,
            @Valid @RequestBody EvaluateSubmissionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Submission evaluated", assignmentService.evaluateSubmission(id, tutorUserId, request)));
    }
}
