package com.tutorsync.booking.controller;

import com.tutorsync.booking.dto.*;
import com.tutorsync.booking.service.BookingService;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Tutoring session booking, rescheduling, and cancellation")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Create a new tutoring booking (students only)")
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID studentUserId,
            @Valid @RequestBody CreateBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Booking created", bookingService.createBooking(studentUserId, request)));
    }

    @GetMapping("/my")
    @Operation(summary = "Get bookings for the authenticated student, tutor, or admin")
    public ResponseEntity<ApiResponse<Page<BookingResponse>>> getMyBookings(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getMyBookings(userId, role, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get booking details by ID")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getBookingById(id, userId, role)));
    }

    @PutMapping("/{id}/reschedule")
    @Operation(summary = "Reschedule an existing booking")
    public ResponseEntity<ApiResponse<BookingResponse>> reschedule(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @Valid @RequestBody RescheduleBookingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Booking rescheduled", bookingService.rescheduleBooking(id, userId, role, request)));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    public ResponseEntity<ApiResponse<BookingResponse>> cancel(
            @PathVariable UUID id,
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @RequestBody(required = false) CancelBookingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Booking cancelled", bookingService.cancelBooking(id, userId, role, request)));
    }

    @GetMapping("/internal/{id}")
    @Operation(summary = "Internal endpoint for session-service and payment-service")
    public BookingResponse getBookingInternal(@PathVariable UUID id) {
        return bookingService.getBookingInternal(id);
    }

    @PutMapping("/internal/{id}/confirm")
    @Operation(summary = "Internal endpoint called by payment-service after payment verification")
    public void confirmBookingInternal(@PathVariable UUID id) {
        bookingService.confirmBooking(id);
    }

    @PutMapping("/internal/{id}/complete")
    @Operation(summary = "Internal endpoint called by session-service when session ends")
    public void completeBookingInternal(@PathVariable UUID id) {
        bookingService.completeBooking(id);
    }
}
