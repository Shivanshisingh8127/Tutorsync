package com.tutorsync.assignment.dto;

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
public class SubmissionResponse {
    private UUID id;
    private UUID assignmentId;
    private UUID studentId;
    private String submissionText;
    private String attachmentUrl;
    private Instant submittedAt;
    private Integer score;
    private String feedback;
    private Instant evaluatedAt;
    private String status;
}
