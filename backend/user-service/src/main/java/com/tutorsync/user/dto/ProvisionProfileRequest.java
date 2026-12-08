package com.tutorsync.user.dto;

import com.tutorsync.common.security.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class ProvisionProfileRequest {
    @NotNull
    private UUID userId;
    @NotBlank
    @Email
    private String email;
    @NotBlank
    private String fullName;
    @NotNull
    private UserRole role;
}
