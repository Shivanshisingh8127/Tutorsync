package com.tutorsync.auth.controller;

import com.tutorsync.auth.dto.*;
import com.tutorsync.auth.service.AuthService;
import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, token refresh, logout, and Supabase sync")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new student or tutor")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Registration successful", authService.register(request)));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue JWT tokens")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.login(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue new access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.refresh(request)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke all refresh tokens for current user")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId) {
        authService.logout(userId);
        return ResponseEntity.ok(ApiResponse.message("Logged out successfully"));
    }

    @PostMapping("/supabase/sync")
    @Operation(summary = "Sync an authenticated Supabase user into TutorSync roles and profile")
    public ResponseEntity<ApiResponse<UserSummaryResponse>> syncSupabase(
            @Valid @RequestBody SupabaseSyncRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(authService.syncSupabaseUser(request)));
    }
}
