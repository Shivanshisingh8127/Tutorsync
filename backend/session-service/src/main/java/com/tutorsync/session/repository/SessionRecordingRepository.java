package com.tutorsync.session.repository;

import com.tutorsync.session.entity.SessionRecordingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SessionRecordingRepository extends JpaRepository<SessionRecordingEntity, UUID> {
    List<SessionRecordingEntity> findBySessionIdOrderByCreatedAtDesc(UUID sessionId);
}
