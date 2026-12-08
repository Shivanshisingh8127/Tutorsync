package com.tutorsync.auth.service;

import com.tutorsync.auth.client.UserProfileClient;
import com.tutorsync.auth.dto.*;
import com.tutorsync.auth.entity.*;
import com.tutorsync.auth.repository.RefreshTokenRepository;
import com.tutorsync.auth.repository.RoleRepository;
import com.tutorsync.auth.repository.UserRepository;
import com.tutorsync.auth.security.JwtTokenProvider;
import com.tutorsync.common.exception.BusinessException;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.ResourceNotFoundException;
import com.tutorsync.common.exception.UnauthorizedException;
import com.tutorsync.common.security.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserProfileClient userProfileClient;

    @Value("${jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.getRole() == UserRole.ADMIN) {
            throw new ForbiddenException("Self-registration as ADMIN is not permitted");
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new ConflictException("An account with this email already exists");
        }

        RoleEntity role = roleRepository.findByName(request.getRole())
                .orElseThrow(() -> new BusinessException("Configured role not found: " + request.getRole()));

        UserEntity user = UserEntity.builder()
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .status(AccountStatus.ACTIVE)
                .roles(Set.of(role))
                .build();

        user = userRepository.save(user);
        provisionRemoteProfile(user, request.getRole());

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Your account has been suspended. Please contact support.");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshTokenEntity existing = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token is expired or revoked");
        }

        UserEntity user = existing.getUser();
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Account is suspended");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        refreshTokenRepository.revokeAllByUser(user);
    }

    @Transactional
    public UserSummaryResponse syncSupabaseUser(SupabaseSyncRequest request) {
        if (request.getRole() == UserRole.ADMIN) {
            throw new ForbiddenException("Cannot assign ADMIN role via sync");
        }

        UserEntity user = userRepository.findBySupabaseUserId(request.getSupabaseUserId())
                .or(() -> userRepository.findByEmailIgnoreCase(request.getEmail()))
                .orElseGet(() -> {
                    RoleEntity role = roleRepository.findByName(request.getRole())
                            .orElseThrow(() -> new BusinessException("Role not found: " + request.getRole()));
                    UserEntity created = UserEntity.builder()
                            .email(request.getEmail().trim().toLowerCase())
                            .fullName(request.getFullName().trim())
                            .supabaseUserId(request.getSupabaseUserId())
                            .status(AccountStatus.ACTIVE)
                            .roles(Set.of(role))
                            .build();
                    UserEntity saved = userRepository.save(created);
                    provisionRemoteProfile(saved, request.getRole());
                    return saved;
                });

        if (user.getSupabaseUserId() == null) {
            user.setSupabaseUserId(request.getSupabaseUserId());
            user = userRepository.save(user);
        }

        return toSummary(user);
    }

    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> listUsers(String search, Pageable pageable) {
        Page<UserEntity> page = (search == null || search.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(search, search, pageable);
        return page.map(this::toSummary);
    }

    @Transactional
    public UserSummaryResponse updateUserStatus(UUID userId, AccountStatus status) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setStatus(status);
        if (status == AccountStatus.SUSPENDED) {
            refreshTokenRepository.revokeAllByUser(user);
        }
        return toSummary(userRepository.save(user));
    }

    private AuthResponse buildAuthResponse(UserEntity user) {
        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String refreshTokenValue = UUID.randomUUID() + "-" + UUID.randomUUID();

        RefreshTokenEntity refreshToken = RefreshTokenEntity.builder()
                .user(user)
                .token(refreshTokenValue)
                .expiresAt(Instant.now().plusMillis(refreshExpirationMs))
                .build();
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType("Bearer")
                .expiresInMs(jwtTokenProvider.getExpirationMs())
                .user(toSummary(user))
                .build();
    }

    private void provisionRemoteProfile(UserEntity user, UserRole role) {
        try {
            userProfileClient.provisionProfile(
                    new UserProfileClient.ProvisionProfileRequest(user.getId(), user.getEmail(), user.getFullName(), role));
        } catch (Exception ex) {
            log.warn("Could not immediately provision user profile in user-service for user {}: {}",
                    user.getId(), ex.getMessage());
        }
    }

    private UserSummaryResponse toSummary(UserEntity user) {
        return UserSummaryResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .status(user.getStatus())
                .roles(user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toSet()))
                .createdAt(user.getCreatedAt())
                .build();
    }
}
