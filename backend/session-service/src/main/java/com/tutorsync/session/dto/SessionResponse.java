package com.tutorsync.session.dto;

import com.tutorsync.session.entity.SessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionResponse {
    private UUID id;
    private UUID bookingId;
    private UUID studentId;
    private UUID tutorId;
    private String roomCode;
    private SessionStatus status;
    private Instant startedAt;
    private Instant endedAt;
    private Long durationSeconds;
    private Instant createdAt;
}
