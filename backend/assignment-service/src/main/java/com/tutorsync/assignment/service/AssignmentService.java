package com.tutorsync.assignment.service;

import com.tutorsync.assignment.dto.*;
import com.tutorsync.assignment.entity.AssignmentEntity;
import com.tutorsync.assignment.entity.AssignmentStatus;
import com.tutorsync.assignment.entity.AssignmentSubmissionEntity;
import com.tutorsync.assignment.repository.AssignmentRepository;
import com.tutorsync.assignment.repository.AssignmentSubmissionRepository;
import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.security.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;

    @Transactional
    public AssignmentResponse createAssignment(UUID tutorUserId, CreateAssignmentRequest request) {
        AssignmentEntity entity = assignmentRepository.save(AssignmentEntity.builder()
                .tutorId(tutorUserId)
                .studentId(request.getStudentId())
                .subjectName(request.getSubjectName().trim())
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .attachmentUrl(request.getAttachmentUrl())
                .dueAt(request.getDueAt())
                .maxScore(request.getMaxScore() != null ? request.getMaxScore() : 100)
                .status(AssignmentStatus.OPEN)
                .build());

        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public Page<AssignmentResponse> listAssignments(UUID userId, UserRole role, Pageable pageable) {
        if (role == UserRole.ADMIN) {
            return assignmentRepository.findAll(pageable).map(this::toResponse);
        }
        Page<AssignmentEntity> page = (role == UserRole.TUTOR)
                ? assignmentRepository.findByTutorIdOrderByCreatedAtDesc(userId, pageable)
                : assignmentRepository.findByStudentIdOrderByDueAtAsc(userId, pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public SubmissionResponse submitAssignment(UUID assignmentId, UUID studentUserId, SubmitAssignmentRequest request) {
        AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", assignmentId));

        if (!assignment.getStudentId().equals(studentUserId)) {
            throw new ForbiddenException("This assignment is not assigned to you");
        }
        if (Instant.now().isAfter(assignment.getDueAt())) {
            throw new BusinessException("Assignment deadline has passed");
        }
        if (submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentUserId).isPresent()) {
            throw new ConflictException("You have already submitted this assignment");
        }

        AssignmentSubmissionEntity submission = submissionRepository.save(AssignmentSubmissionEntity.builder()
                .assignment(assignment)
                .studentId(studentUserId)
                .submissionText(request.getSubmissionText())
                .attachmentUrl(request.getAttachmentUrl())
                .submittedAt(Instant.now())
                .status("SUBMITTED")
                .build());

        assignment.setStatus(AssignmentStatus.SUBMITTED);
        assignmentRepository.save(assignment);

        return toSubmissionResponse(submission);
    }

    @Transactional
    public SubmissionResponse evaluateSubmission(
            UUID submissionId, UUID tutorUserId, EvaluateSubmissionRequest request) {
        AssignmentSubmissionEntity submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission", submissionId));

        AssignmentEntity assignment = submission.getAssignment();
        if (!assignment.getTutorId().equals(tutorUserId)) {
            throw new ForbiddenException("You can only evaluate submissions for your own assignments");
        }
        if (request.getScore() > assignment.getMaxScore()) {
            throw new BusinessException("Score cannot exceed maximum score of " + assignment.getMaxScore());
        }

        submission.setScore(request.getScore());
        submission.setFeedback(request.getFeedback());
        submission.setEvaluatedAt(Instant.now());
        submission.setStatus("GRADED");

        assignment.setStatus(AssignmentStatus.GRADED);
        assignmentRepository.save(assignment);

        return toSubmissionResponse(submissionRepository.save(submission));
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> getSubmissions(UUID assignmentId, UUID requesterId, UserRole role) {
        AssignmentEntity assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment", assignmentId));

        if (role != UserRole.ADMIN
                && !assignment.getTutorId().equals(requesterId)
                && !assignment.getStudentId().equals(requesterId)) {
            throw new ForbiddenException("You do not have access to submissions for this assignment");
        }

        return submissionRepository.findByAssignmentIdOrderBySubmittedAtDesc(assignmentId).stream()
                .map(this::toSubmissionResponse)
                .toList();
    }

    private AssignmentResponse toResponse(AssignmentEntity a) {
        return AssignmentResponse.builder()
                .id(a.getId())
                .tutorId(a.getTutorId())
                .studentId(a.getStudentId())
                .subjectName(a.getSubjectName())
                .title(a.getTitle())
                .description(a.getDescription())
                .attachmentUrl(a.getAttachmentUrl())
                .dueAt(a.getDueAt())
                .maxScore(a.getMaxScore())
                .status(a.getStatus())
                .createdAt(a.getCreatedAt())
                .build();
    }

    private SubmissionResponse toSubmissionResponse(AssignmentSubmissionEntity s) {
        return SubmissionResponse.builder()
                .id(s.getId())
                .assignmentId(s.getAssignment().getId())
                .studentId(s.getStudentId())
                .submissionText(s.getSubmissionText())
                .attachmentUrl(s.getAttachmentUrl())
                .submittedAt(s.getSubmittedAt())
                .score(s.getScore())
                .feedback(s.getFeedback())
                .evaluatedAt(s.getEvaluatedAt())
                .status(s.getStatus())
                .build();
    }
}
