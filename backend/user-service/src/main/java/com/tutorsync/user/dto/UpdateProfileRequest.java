package com.tutorsync.user.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateProfileRequest {

    @Size(min = 2, max = 150)
    private String fullName;

    private String profileImageUrl;

    // Student fields
    @Size(max = 80)
    private String gradeLevel;
    private String learningGoals;

    // Tutor fields
    private String bio;
    @Size(max = 500)
    private String qualifications;
    @Min(0)
    private Integer yearsOfExperience;
    @DecimalMin("1.00")
    private BigDecimal hourlyRate;
}
