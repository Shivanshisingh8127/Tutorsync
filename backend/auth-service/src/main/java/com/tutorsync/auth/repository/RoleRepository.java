package com.tutorsync.auth.repository;

import com.tutorsync.auth.entity.RoleEntity;
import com.tutorsync.common.security.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {
    Optional<RoleEntity> findByName(UserRole name);
}
