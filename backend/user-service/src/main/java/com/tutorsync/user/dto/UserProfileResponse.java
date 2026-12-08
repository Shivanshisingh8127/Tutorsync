package com.tutorsync.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private UUID id;
    private UUID userId;
    private String role;
    private String fullName;
    private String email;
    private String profileImageUrl;

    // Student specific
    private String gradeLevel;
    private String learningGoals;

    // Tutor specific
    private String bio;
    private String qualifications;
    private Integer yearsOfExperience;
    private BigDecimal hourlyRate;
    private Boolean approved;
    private BigDecimal avgRating;
    private Integer totalReviews;
    private List<SubjectResponse> subjects;

    private Instant createdAt;
}
