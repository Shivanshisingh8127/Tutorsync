package com.tutorsync.user.service;

import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.user.dto.ProvisionProfileRequest;
import com.tutorsync.user.dto.SubjectResponse;
import com.tutorsync.user.dto.UpdateProfileRequest;
import com.tutorsync.user.dto.UserProfileResponse;
import com.tutorsync.user.entity.StudentProfile;
import com.tutorsync.user.entity.TutorProfile;
import com.tutorsync.user.repository.StudentProfileRepository;
import com.tutorsync.user.repository.TutorProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final StudentProfileRepository studentRepository;
    private final TutorProfileRepository tutorRepository;

    @Transactional
    public void provisionProfile(ProvisionProfileRequest request) {
        if (request.getRole() == UserRole.TUTOR) {
            tutorRepository.findByUserId(request.getUserId()).orElseGet(() ->
                    tutorRepository.save(TutorProfile.builder()
                            .userId(request.getUserId())
                            .fullName(request.getFullName())
                            .email(request.getEmail())
                            .build()));
        } else if (request.getRole() == UserRole.STUDENT) {
            studentRepository.findByUserId(request.getUserId()).orElseGet(() ->
                    studentRepository.save(StudentProfile.builder()
                            .userId(request.getUserId())
                            .fullName(request.getFullName())
                            .email(request.getEmail())
                            .build()));
        }
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UUID userId, UserRole role) {
        if (role == UserRole.TUTOR) {
            TutorProfile tutor = tutorRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("TutorProfile", userId));
            return toTutorUserResponse(tutor);
        }
        StudentProfile student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", userId));
        return toStudentUserResponse(student);
    }

    @Transactional
    public UserProfileResponse updateMyProfile(UUID userId, UserRole role, UpdateProfileRequest request) {
        if (role == UserRole.TUTOR) {
            TutorProfile tutor = tutorRepository.findByUserId(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("TutorProfile", userId));
            if (request.getFullName() != null) tutor.setFullName(request.getFullName().trim());
            if (request.getProfileImageUrl() != null) tutor.setProfileImageUrl(request.getProfileImageUrl());
            if (request.getBio() != null) tutor.setBio(request.getBio());
            if (request.getQualifications() != null) tutor.setQualifications(request.getQualifications());
            if (request.getYearsOfExperience() != null) tutor.setYearsOfExperience(request.getYearsOfExperience());
            if (request.getHourlyRate() != null) tutor.setHourlyRate(request.getHourlyRate());
            return toTutorUserResponse(tutorRepository.save(tutor));
        }

        StudentProfile student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", userId));
        if (request.getFullName() != null) student.setFullName(request.getFullName().trim());
        if (request.getProfileImageUrl() != null) student.setProfileImageUrl(request.getProfileImageUrl());
        if (request.getGradeLevel() != null) student.setGradeLevel(request.getGradeLevel());
        if (request.getLearningGoals() != null) student.setLearningGoals(request.getLearningGoals());
        return toStudentUserResponse(studentRepository.save(student));
    }

    private UserProfileResponse toStudentUserResponse(StudentProfile s) {
        return UserProfileResponse.builder()
                .id(s.getId())
                .userId(s.getUserId())
                .role(UserRole.STUDENT.name())
                .fullName(s.getFullName())
                .email(s.getEmail())
                .profileImageUrl(s.getProfileImageUrl())
                .gradeLevel(s.getGradeLevel())
                .learningGoals(s.getLearningGoals())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private UserProfileResponse toTutorUserResponse(TutorProfile t) {
        return UserProfileResponse.builder()
                .id(t.getId())
                .userId(t.getUserId())
                .role(UserRole.TUTOR.name())
                .fullName(t.getFullName())
                .email(t.getEmail())
                .profileImageUrl(t.getProfileImageUrl())
                .bio(t.getBio())
                .qualifications(t.getQualifications())
                .yearsOfExperience(t.getYearsOfExperience())
                .hourlyRate(t.getHourlyRate())
                .approved(t.isApproved())
                .avgRating(t.getAvgRating())
                .totalReviews(t.getTotalReviews())
                .subjects(t.getSubjects().stream()
                        .map(sub -> SubjectResponse.builder()
                                .id(sub.getId())
                                .name(sub.getName())
                                .category(sub.getCategory())
                                .description(sub.getDescription())
                                .build())
                        .toList())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
