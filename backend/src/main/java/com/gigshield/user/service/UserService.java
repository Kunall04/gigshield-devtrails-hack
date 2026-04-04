// com/gigshield/user/service/UserService.java
package com.gigshield.user.service;

import com.gigshield.auth.dto.RegisterRequest;
import com.gigshield.config.AppConstants;
import com.gigshield.user.dto.UpdateProfileRequest;
import com.gigshield.user.dto.UserResponse;
import com.gigshield.user.entity.User;
import com.gigshield.user.enums.UserStatus;
import com.gigshield.user.mapper.UserMapper;
import com.gigshield.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final StringRedisTemplate redisTemplate;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper      userMapper;

    @Override
    public UserDetails loadUserByUsername(String phone) throws UsernameNotFoundException {
        return userRepository.findByPhone(phone)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + phone));
    }

    @Transactional
    public User createUser(RegisterRequest request) {
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new IllegalArgumentException("Phone number already registered: " + request.getPhone());
        }
        User user = userMapper.toEntity(request, passwordEncoder.encode(request.getPassword()));
        return userRepository.save(user);
    }

    public User findByPhone(String phone) {
        return userRepository.findByPhone(phone)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + phone));
    }

    public UserResponse getProfile(String phone) {
        return userMapper.toResponse(findByPhone(phone));
    }

    @Transactional
    public UserResponse updateProfile(String phone, UpdateProfileRequest request) {
        User user = findByPhone(phone);
        user.setFullName(request.getFullName());
        if (request.getWeeklyIncomeEstimate() != null) {
            user.setWeeklyIncomeEstimate(request.getWeeklyIncomeEstimate());
        }
        if (request.getLatitude()  != null) user.setLatitude(request.getLatitude());
        if (request.getLongitude() != null) user.setLongitude(request.getLongitude());
        return userMapper.toResponse(userRepository.save(user));
    }

    /**
     * Called by FraudService after a confirmed fraudulent claim.
     * Increments strike count; auto-bans after AppConstants.FRAUD_STRIKE_BAN_COUNT strikes.
     */
    @Transactional
    public void recordFraudStrike(Long userId) {
        userRepository.incrementFraudStrike(userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        if (user.getFraudStrikeCount() >= AppConstants.FRAUD_STRIKE_BAN_COUNT) {
            userRepository.updateStatus(userId, UserStatus.BANNED);

            // Write ban marker to Redis immediately — invalidates all live JWTs
            String banKey = "ban:" + user.getPhone();
            redisTemplate.opsForValue().set(
                    banKey,
                    "1",
                    AppConstants.JWT_EXPIRY_MS,   // auto-expire after max JWT lifetime
                    TimeUnit.MILLISECONDS);

            log.warn("User {} BANNED — Redis ban key set: {}", userId, banKey);
        }
    }

    // Add to UserService.java
    public long countAll() {
        return userRepository.count();
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found: " + id));
    }


}