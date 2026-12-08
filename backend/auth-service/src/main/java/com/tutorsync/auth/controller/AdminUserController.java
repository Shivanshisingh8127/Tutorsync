package com.tutorsync.auth.controller;

import com.tutorsync.auth.dto.UpdateUserStatusRequest;
import com.tutorsync.auth.dto.UserSummaryResponse;
import com.tutorsync.auth.service.AuthService;
import com.tutorsync.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Users", description = "Admin user management and account status controls")
public class AdminUserController {

    private final AuthService authService;

    @GetMapping
    @Operation(summary = "List all users with optional search filter")
    public ResponseEntity<ApiResponse<Page<UserSummaryResponse>>> listUsers(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(authService.listUsers(search, pageable)));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Activate or suspend a user account")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "User status updated to " + request.getStatus(),
                authService.updateUserStatus(id, request.getStatus())));
    }
}
