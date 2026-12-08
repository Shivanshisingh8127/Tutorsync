package com.tutorsync.assignment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EvaluateSubmissionRequest {
    @NotNull(message = "Score is required")
    @Min(0)
    private Integer score;

    private String feedback;
}
