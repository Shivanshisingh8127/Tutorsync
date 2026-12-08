package com.tutorsync.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TutorResponse {
    private UUID id;
    private UUID userId;
    private String fullName;
    private String bio;
    private String qualifications;
    private Integer yearsOfExperience;
    private BigDecimal hourlyRate;
    private boolean approved;
    private BigDecimal avgRating;
    private Integer totalReviews;
    private String profileImageUrl;
    private List<SubjectResponse> subjects;
}
