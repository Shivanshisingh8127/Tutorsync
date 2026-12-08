package com.tutorsync.user.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class UpdateTutorSubjectsRequest {
    @NotEmpty(message = "At least one subject ID is required")
    private Set<Long> subjectIds;
}
