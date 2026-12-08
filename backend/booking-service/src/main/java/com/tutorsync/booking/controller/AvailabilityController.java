package com.tutorsync.booking.controller;

import com.tutorsync.booking.dto.AvailabilityRequest;
import com.tutorsync.booking.dto.AvailabilityResponse;
import com.tutorsync.booking.service.AvailabilityService;
import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/availability")
@RequiredArgsConstructor
@Tag(name = "Availability", description = "Tutor weekly availability management")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @PostMapping
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Add an availability window (tutors only)")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> addSlot(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId,
            @Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Availability added", availabilityService.addSlot(tutorUserId, request)));
    }

    @GetMapping("/tutor/{tutorId}")
    @Operation(summary = "Get active availability windows for a tutor")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> getTutorAvailability(@PathVariable UUID tutorId) {
        return ResponseEntity.ok(ApiResponse.ok(availabilityService.getTutorAvailability(tutorId)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TUTOR')")
    @Operation(summary = "Remove an availability window")
    public ResponseEntity<ApiResponse<Void>> deleteSlot(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID tutorUserId) {
        availabilityService.deleteSlot(id, tutorUserId);
        return ResponseEntity.ok(ApiResponse.message("Availability removed"));
    }
}
