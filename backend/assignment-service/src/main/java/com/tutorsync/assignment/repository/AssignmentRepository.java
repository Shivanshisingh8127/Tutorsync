package com.tutorsync.assignment.repository;

import com.tutorsync.assignment.entity.AssignmentEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<AssignmentEntity, UUID> {
    Page<AssignmentEntity> findByStudentIdOrderByDueAtAsc(UUID studentId, Pageable pageable);
    Page<AssignmentEntity> findByTutorIdOrderByCreatedAtDesc(UUID tutorId, Pageable pageable);
}
