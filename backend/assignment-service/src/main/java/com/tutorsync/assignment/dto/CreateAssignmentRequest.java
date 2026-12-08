package com.tutorsync.assignment.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class CreateAssignmentRequest {
    @NotNull(message = "Student ID is required")
    private UUID studentId;

    @NotBlank(message = "Subject name is required")
    private String subjectName;

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    private String attachmentUrl;

    @NotNull(message = "Due date is required")
    @Future(message = "Due date must be in the future")
    private Instant dueAt;

    @Min(1)
    private Integer maxScore = 100;
}
