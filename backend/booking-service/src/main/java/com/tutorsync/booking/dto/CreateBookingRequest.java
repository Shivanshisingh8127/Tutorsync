package com.tutorsync.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class CreateBookingRequest {

    @NotNull(message = "Tutor ID is required")
    private UUID tutorId;

    @NotBlank(message = "Subject name is required")
    private String subjectName;

    @NotNull(message = "Start time is required")
    @Future(message = "Booking start time must be in the future")
    private Instant startAt;

    @NotNull(message = "End time is required")
    @Future(message = "Booking end time must be in the future")
    private Instant endAt;

    private String notes;
}
