package com.tutorsync.user.repository;

import com.tutorsync.user.entity.TutorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface TutorProfileRepository
        extends JpaRepository<TutorProfile, UUID>, JpaSpecificationExecutor<TutorProfile> {
    Optional<TutorProfile> findByUserId(UUID userId);
}
