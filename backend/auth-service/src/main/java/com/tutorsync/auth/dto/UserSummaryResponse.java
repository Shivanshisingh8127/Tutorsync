package com.tutorsync.auth.dto;

import com.tutorsync.auth.entity.AccountStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryResponse {
    private UUID id;
    private String email;
    private String fullName;
    private AccountStatus status;
    private Set<String> roles;
    private Instant createdAt;
}
