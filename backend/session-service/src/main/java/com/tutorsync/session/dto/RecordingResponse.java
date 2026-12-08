package com.tutorsync.session.dto;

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
public class RecordingResponse {
    private UUID id;
    private UUID sessionId;
    private String fileName;
    private String contentType;
    private Long fileSizeBytes;
    private String storageProvider;
    private String accessUrl;
    private Instant createdAt;
}
