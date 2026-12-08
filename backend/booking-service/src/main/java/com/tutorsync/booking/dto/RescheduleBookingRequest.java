package com.tutorsync.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class RescheduleBookingRequest {

    @NotNull(message = "New start time is required")
    @Future(message = "New start time must be in the future")
    private Instant startAt;

    @NotNull(message = "New end time is required")
    @Future(message = "New end time must be in the future")
    private Instant endAt;
}
