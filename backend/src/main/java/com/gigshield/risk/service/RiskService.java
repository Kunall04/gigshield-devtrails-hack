// com/gigshield/risk/service/RiskService.java
package com.gigshield.risk.service;

import com.gigshield.config.AppConstants;
import com.gigshield.integration.MlServiceClient;
import com.gigshield.risk.dto.RiskScoreRequest;
import com.gigshield.risk.dto.RiskScoreResponse;
import com.gigshield.risk.entity.RiskProfile;
import com.gigshield.risk.repository.RiskRepository;
import com.gigshield.user.entity.User;
import com.gigshield.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class RiskService {

    private final MlServiceClient    mlClient;
    private final UserService        userService;
    private final RiskRepository     riskRepository;
    private final StringRedisTemplate redisTemplate;

    @Transactional
    public RiskScoreResponse getRiskScoreForUser(String phone) {
        User   user     = userService.findByPhone(phone);
        String cacheKey = "risk:score:" + phone;

        // Redis cache check
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Risk score cache hit for user: {}", phone);
            return buildResponseFromCache(cached);
        }

        RiskScoreRequest request = RiskScoreRequest.builder()
                .city(user.getCity())
                .latitude(user.getLatitude())
                .longitude(user.getLongitude())
                .platform(user.getPlatform().name())
                .build();

        RiskScoreResponse response = mlClient.getRiskScore(request);

        // Clamp premium within product bounds
        int clampedPremium = Math.max(AppConstants.PREMIUM_MIN_INR,
                Math.min(AppConstants.PREMIUM_MAX_INR,
                        response.getRecommendedPremium()));
        response.setRecommendedPremium(clampedPremium);

        // Persist / update risk profile
        upsertRiskProfile(user, response);

        // Cache: "score|premium|band"
        String cacheValue = response.getRiskScore() + "|"
                + response.getRecommendedPremium() + "|"
                + response.getRiskBand();
        redisTemplate.opsForValue().set(
                cacheKey, cacheValue,
                AppConstants.RISK_SCORE_CACHE_TTL_SEC, TimeUnit.SECONDS);

        return response;
    }

    private void upsertRiskProfile(User user, RiskScoreResponse response) {
        RiskProfile profile = riskRepository.findByUserId(user.getId())
                .orElse(RiskProfile.builder()
                        .userId(user.getId())
                        .city(user.getCity())
                        .build());

        profile.setLastRiskScore(response.getRiskScore());
        profile.setRecommendedPremium(response.getRecommendedPremium());
        profile.setRiskBand(response.getRiskBand());
        profile.setLastEvaluatedAt(LocalDateTime.now());
        riskRepository.save(profile);
    }

    private RiskScoreResponse buildResponseFromCache(String cached) {
        String[] parts = cached.split("\\|");
        RiskScoreResponse r = new RiskScoreResponse();
        r.setRiskScore(Double.parseDouble(parts[0]));
        r.setRecommendedPremium(Integer.parseInt(parts[1]));
        r.setRiskBand(parts[2]);
        return r;
    }
}