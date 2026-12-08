package com.tutorsync.assignment.service;

import com.tutorsync.assignment.dto.EvaluateSubmissionRequest;
import com.tutorsync.assignment.dto.SubmitAssignmentRequest;
import com.tutorsync.assignment.entity.AssignmentEntity;
import com.tutorsync.assignment.entity.AssignmentStatus;
import com.tutorsync.assignment.entity.AssignmentSubmissionEntity;
import com.tutorsync.assignment.repository.AssignmentRepository;
import com.tutorsync.assignment.repository.AssignmentSubmissionRepository;
import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssignmentServiceTest {

    @Mock
    private AssignmentRepository assignmentRepository;
    @Mock
    private AssignmentSubmissionRepository submissionRepository;

    @InjectMocks
    private AssignmentService assignmentService;

    @Test
    void submitAssignment_afterDeadline_throwsBusinessException() {
        UUID studentId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        AssignmentEntity assignment = AssignmentEntity.builder()
                .id(assignmentId)
                .studentId(studentId)
                .tutorId(UUID.randomUUID())
                .dueAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .status(AssignmentStatus.OPEN)
                .build();

        SubmitAssignmentRequest req = new SubmitAssignmentRequest();
        req.setSubmissionText("Late answer");

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));

        assertThatThrownBy(() -> assignmentService.submitAssignment(assignmentId, studentId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    void evaluateSubmission_byDifferentTutor_throwsForbidden() {
        UUID ownerTutorId = UUID.randomUUID();
        UUID otherTutorId = UUID.randomUUID();
        UUID submissionId = UUID.randomUUID();

        AssignmentEntity assignment = AssignmentEntity.builder()
                .id(UUID.randomUUID())
                .tutorId(ownerTutorId)
                .maxScore(100)
                .build();
        AssignmentSubmissionEntity submission = AssignmentSubmissionEntity.builder()
                .id(submissionId)
                .assignment(assignment)
                .build();

        EvaluateSubmissionRequest req = new EvaluateSubmissionRequest();
        req.setScore(90);
        req.setFeedback("Good");

        when(submissionRepository.findById(submissionId)).thenReturn(Optional.of(submission));

        assertThatThrownBy(() -> assignmentService.evaluateSubmission(submissionId, otherTutorId, req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void submitAssignment_beforeDeadline_succeeds() {
        UUID studentId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        AssignmentEntity assignment = AssignmentEntity.builder()
                .id(assignmentId)
                .studentId(studentId)
                .tutorId(UUID.randomUUID())
                .dueAt(Instant.now().plus(2, ChronoUnit.DAYS))
                .status(AssignmentStatus.OPEN)
                .build();

        SubmitAssignmentRequest req = new SubmitAssignmentRequest();
        req.setSubmissionText("My solution");

        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(submissionRepository.findByAssignmentIdAndStudentId(assignmentId, studentId)).thenReturn(Optional.empty());
        when(submissionRepository.save(any())).thenAnswer(inv -> {
            AssignmentSubmissionEntity s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        var response = assignmentService.submitAssignment(assignmentId, studentId, req);
        assertThat(response.getStatus()).isEqualTo("SUBMITTED");
    }
}
