package com.tutorsync.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SubmitAssignmentRequest {
    @NotBlank(message = "Submission text is required")
    private String submissionText;

    private String attachmentUrl;
}
