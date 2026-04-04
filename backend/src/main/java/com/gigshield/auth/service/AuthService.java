// com/gigshield/auth/service/AuthService.java
package com.gigshield.auth.service;

import com.gigshield.auth.dto.*;
import com.gigshield.auth.entity.RefreshToken;
import com.gigshield.auth.repository.RefreshTokenRepository;
import com.gigshield.auth.util.JwtUtil;
import com.gigshield.user.entity.User;
import com.gigshield.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager    authManager;
    private final JwtUtil                  jwtUtil;
    private final UserService              userService;
    private final RefreshTokenRepository   refreshTokenRepo;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        User user = userService.createUser(request);
        return buildTokenPair(user.getPhone(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getPhone(), request.getPassword()));

        User user = (User) auth.getPrincipal();
        return buildTokenPair(user.getPhone(), user.getRole().name());
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepo
                .findByTokenAndRevokedFalse(request.getRefreshToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired refresh token"));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            refreshTokenRepo.save(stored);
            throw new IllegalStateException("Refresh token expired");
        }

        User user = userService.findByPhone(stored.getUsername());
        return buildTokenPair(user.getPhone(), user.getRole().name());
    }

    @Transactional
    public void logout(String phone) {
        refreshTokenRepo.revokeAllByUsername(phone);
        log.info("All refresh tokens revoked for user: {}", phone);
    }

    // -------------------------------------------------------------------------

    private AuthResponse buildTokenPair(String phone, String role) {
        String accessToken = jwtUtil.generateAccessToken(phone, Map.of("role", role));

        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .username(phone)
                .expiresAt(Instant.now().plusSeconds(7 * 24 * 3600)) // 7 days
                .revoked(false)
                .build();
        refreshTokenRepo.save(refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .tokenType("Bearer")
                .expiresIn(86400)
                .build();
    }
}