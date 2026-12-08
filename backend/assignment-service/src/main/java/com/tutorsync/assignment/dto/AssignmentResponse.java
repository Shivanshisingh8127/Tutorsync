package com.tutorsync.assignment.dto;

import com.tutorsync.assignment.entity.AssignmentStatus;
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
public class AssignmentResponse {
    private UUID id;
    private UUID tutorId;
    private UUID studentId;
    private String subjectName;
    private String title;
    private String description;
    private String attachmentUrl;
    private Instant dueAt;
    private Integer maxScore;
    private AssignmentStatus status;
    private Instant createdAt;
}
