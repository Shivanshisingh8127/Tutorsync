package com.tutorsync.auth.service;

import com.tutorsync.auth.client.UserProfileClient;
import com.tutorsync.auth.dto.AuthResponse;
import com.tutorsync.auth.dto.LoginRequest;
import com.tutorsync.auth.dto.RegisterRequest;
import com.tutorsync.auth.entity.AccountStatus;
import com.tutorsync.auth.entity.RoleEntity;
import com.tutorsync.auth.entity.UserEntity;
import com.tutorsync.auth.repository.RefreshTokenRepository;
import com.tutorsync.auth.repository.RoleRepository;
import com.tutorsync.auth.repository.UserRepository;
import com.tutorsync.auth.security.JwtTokenProvider;
import com.tutorsync.common.exception.ConflictException;
import com.tutorsync.common.exception.ForbiddenException;
import com.tutorsync.common.exception.UnauthorizedException;
import com.tutorsync.common.security.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private UserProfileClient userProfileClient;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMs", 604800000L);
    }

    @Test
    void register_studentSuccess_issuesTokensAndProvisionsProfile() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Alice Student");
        req.setEmail("alice@example.com");
        req.setPassword("Password123!");
        req.setRole(UserRole.STUDENT);

        RoleEntity studentRole = RoleEntity.builder().id(1L).name(UserRole.STUDENT).build();
        UUID userId = UUID.randomUUID();

        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(roleRepository.findByName(UserRole.STUDENT)).thenReturn(Optional.of(studentRole));
        when(passwordEncoder.encode("Password123!")).thenReturn("hashed-pw");
        when(userRepository.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            u.setId(userId);
            return u;
        });
        when(jwtTokenProvider.generateAccessToken(any(UserEntity.class))).thenReturn("jwt-token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getUser().getEmail()).isEqualTo("alice@example.com");
        verify(userProfileClient).provisionProfile(any());
        verify(refreshTokenRepository).save(any());
    }

    @Test
    void register_adminRole_throwsForbidden() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Hacker");
        req.setEmail("hacker@example.com");
        req.setPassword("Password123!");
        req.setRole(UserRole.ADMIN);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Alice");
        req.setEmail("alice@example.com");
        req.setPassword("Password123!");
        req.setRole(UserRole.STUDENT);

        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void login_suspendedAccount_throwsForbidden() {
        LoginRequest req = new LoginRequest();
        req.setEmail("suspended@example.com");
        req.setPassword("Password123!");

        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("suspended@example.com")
                .passwordHash("hashed")
                .fullName("Suspended User")
                .status(AccountStatus.SUSPENDED)
                .roles(Set.of(RoleEntity.builder().name(UserRole.STUDENT).build()))
                .build();

        when(userRepository.findByEmailIgnoreCase("suspended@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123!", "hashed")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        LoginRequest req = new LoginRequest();
        req.setEmail("alice@example.com");
        req.setPassword("wrong");

        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("alice@example.com")
                .passwordHash("hashed")
                .status(AccountStatus.ACTIVE)
                .build();

        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(UnauthorizedException.class);
    }
}
