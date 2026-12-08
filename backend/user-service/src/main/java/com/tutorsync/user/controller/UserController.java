package com.tutorsync.user.controller;

import com.tutorsync.common.dto.ApiResponse;
import com.tutorsync.common.security.SecurityConstants;
import com.tutorsync.common.security.UserRole;
import com.tutorsync.user.dto.ProvisionProfileRequest;
import com.tutorsync.user.dto.UpdateProfileRequest;
import com.tutorsync.user.dto.UserProfileResponse;
import com.tutorsync.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Current user profile management")
public class UserController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    @Operation(summary = "Get current user's profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMyProfile(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role) {
        return ResponseEntity.ok(ApiResponse.ok(userProfileService.getMyProfile(userId, role)));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current user's profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMyProfile(
            @RequestHeader(SecurityConstants.HEADER_USER_ID) UUID userId,
            @RequestHeader(SecurityConstants.HEADER_USER_ROLE) UserRole role,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Profile updated", userProfileService.updateMyProfile(userId, role, request)));
    }

    @PostMapping("/internal/provision")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Internal endpoint called by auth-service to provision profile")
    public void provisionProfile(@Valid @RequestBody ProvisionProfileRequest request) {
        userProfileService.provisionProfile(request);
    }
}
