// src/test/java/com/gigshield/auth/service/AuthServiceTest.java
package com.gigshield.auth.service;

import com.gigshield.auth.dto.LoginRequest;
import com.gigshield.auth.dto.RegisterRequest;
import com.gigshield.auth.dto.AuthResponse;
import com.gigshield.auth.entity.RefreshToken;
import com.gigshield.auth.repository.RefreshTokenRepository;
import com.gigshield.auth.util.JwtUtil;
import com.gigshield.user.entity.User;
import com.gigshield.user.enums.UserRole;
import com.gigshield.user.enums.UserStatus;
import com.gigshield.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock AuthenticationManager  authManager;
    @Mock JwtUtil                jwtUtil;
    @Mock UserService            userService;
    @Mock RefreshTokenRepository refreshTokenRepo;

    @InjectMocks AuthService authService;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .id(1L)
                .phone("9876543210")
                .fullName("Test Worker")
                .role(UserRole.ROLE_WORKER)
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    void register_shouldReturnTokens_whenPhoneIsNew() {
        RegisterRequest req = new RegisterRequest();
        req.setPhone("9876543210");
        req.setPassword("Password1!");
        req.setFullName("Test Worker");
        req.setCity("Delhi");
        req.setLatitude(28.6);
        req.setLongitude(77.2);

        when(userService.createUser(req)).thenReturn(mockUser);
        when(jwtUtil.generateAccessToken(anyString(), anyMap()))
                .thenReturn("access-token");
        when(refreshTokenRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        verify(refreshTokenRepo).save(any(RefreshToken.class));
    }

    @Test
    void login_shouldReturnTokens_whenCredentialsValid() {
        LoginRequest req = new LoginRequest();
        req.setPhone("9876543210");
        req.setPassword("Password1!");

        when(authManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken(mockUser, null));
        when(jwtUtil.generateAccessToken(anyString(), anyMap()))
                .thenReturn("access-token");
        when(refreshTokenRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        AuthResponse response = authService.login(req);

        assertThat(response.getAccessToken()).isNotBlank();
        verify(authManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }
}