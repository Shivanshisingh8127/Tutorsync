package com.tutorsync.assignment.repository;

import com.tutorsync.assignment.entity.AssignmentSubmissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmissionEntity, UUID> {
    Optional<AssignmentSubmissionEntity> findByAssignmentIdAndStudentId(UUID assignmentId, UUID studentId);
    List<AssignmentSubmissionEntity> findByAssignmentIdOrderBySubmittedAtDesc(UUID assignmentId);
}
