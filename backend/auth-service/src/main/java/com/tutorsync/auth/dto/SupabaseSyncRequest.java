package com.tutorsync.auth.dto;

import com.tutorsync.common.security.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

/**
 * Syncs a Supabase Auth user into TutorSync's auth_schema and user_schema.
 */
@Data
public class SupabaseSyncRequest {

    @NotNull(message = "Supabase user ID is required")
    private UUID supabaseUserId;

    @NotBlank(message = "Email is required")
    @Email
    private String email;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotNull(message = "Role is required")
    private UserRole role;
}
