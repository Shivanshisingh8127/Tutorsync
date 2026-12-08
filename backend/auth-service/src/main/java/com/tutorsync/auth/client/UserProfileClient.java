package com.tutorsync.auth.client;

import com.tutorsync.common.security.UserRole;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.UUID;

@FeignClient(name = "user-service")
public interface UserProfileClient {

    @PostMapping("/api/users/internal/provision")
    void provisionProfile(@RequestBody ProvisionProfileRequest request);

    record ProvisionProfileRequest(UUID userId, String email, String fullName, UserRole role) {
    }
}
