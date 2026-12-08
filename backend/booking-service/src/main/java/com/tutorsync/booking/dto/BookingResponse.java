package com.tutorsync.booking.dto;

import com.tutorsync.booking.entity.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    private UUID id;
    private UUID studentId;
    private UUID tutorId;
    private String subjectName;
    private Instant startAt;
    private Instant endAt;
    private BigDecimal hourlyRate;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private String notes;
    private String cancellationReason;
    private Instant createdAt;
}
