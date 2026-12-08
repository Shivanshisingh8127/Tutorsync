package com.tutorsync.session.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateSessionRequest {
    @NotNull(message = "Booking ID is required")
    private UUID bookingId;
}
