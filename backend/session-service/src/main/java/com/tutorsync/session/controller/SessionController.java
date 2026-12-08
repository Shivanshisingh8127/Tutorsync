package com.tutorsync.session.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.session.dto.CreateSessionRequest;
import com.tutorsync.session.dto.RecordingResponse;
import com.tutorsync.session.dto.SessionResponse;
import com.tutorsync.session.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
@Tag(name = "Sessions", description = "Live tutoring sessions, WebRTC rooms, and recordings")
public class SessionController {

    private final SessionService sessionService;

    @PostMapping
    @Operation(summary = "Create or retrieve a tutoring session for a booking")
    public ResponseEntity<ApiResponse<SessionResponse>> createSession(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @Valid @RequestBody CreateSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(sessionService.createOrGetSession(request.getBookingId(), userId, role)));
    }

    @GetMapping("/my")
    @Operation(summary = "List sessions for current user")
    public ResponseEntity<ApiResponse<Page<SessionResponse>>> mySessions(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.mySessions(userId, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get session details by ID")
    public ResponseEntity<ApiResponse<SessionResponse>> getSession(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.getSession(id, userId, role)));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Start a tutoring session (tutor only)")
    public ResponseEntity<ApiResponse<SessionResponse>> startSession(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId) {
        return ResponseEntity.ok(ApiResponse.ok("Session started", sessionService.startSession(id, tutorUserId)));
    }

    @PostMapping("/{id}/end")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "End a tutoring session (tutor only)")
    public ResponseEntity<ApiResponse<SessionResponse>> endSession(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId) {
        return ResponseEntity.ok(ApiResponse.ok("Session ended", sessionService.endSession(id, tutorUserId)));
    }

    @PostMapping(value = "/{id}/recordings", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a session recording to S3 or local storage")
    public ResponseEntity<ApiResponse<RecordingResponse>> uploadRecording(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Recording uploaded", sessionService.uploadRecording(id, userId, role, file)));
    }

    @GetMapping("/{id}/recordings")
    @Operation(summary = "List recordings with pre-signed access URLs")
    public ResponseEntity<ApiResponse<List<RecordingResponse>>> listRecordings(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(sessionService.listRecordings(id, userId, role)));
    }
}
