// com/gigshield/integration/MlServiceClient.java
package com.gigshield.integration;

import com.gigshield.fraud.dto.FraudCheckRequest;
import com.gigshield.fraud.dto.FraudCheckResponse;
import com.gigshield.risk.dto.RiskScoreRequest;
import com.gigshield.risk.dto.RiskScoreResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Component
@RequiredArgsConstructor
public class MlServiceClient {

    private final RestTemplate restTemplate;

    @Value("${gigshield.ml.base-url}")
    private String mlBaseUrl;

    public RiskScoreResponse getRiskScore(RiskScoreRequest request) {
        String url = UriComponentsBuilder.fromHttpUrl(mlBaseUrl + "/risk-score")
                .queryParam("city",      request.getCity())
                .queryParam("latitude",  request.getLatitude())
                .queryParam("longitude", request.getLongitude())
                .queryParam("platform",  request.getPlatform())
                .toUriString();
        try {
            return restTemplate.getForObject(url, RiskScoreResponse.class);
        } catch (RestClientException e) {
            log.error("ML risk-score call failed, using fallback: {}", e.getMessage());
            return buildFallbackRiskScore();
        }
    }

    public FraudCheckResponse checkFraud(FraudCheckRequest request) {
        String url = mlBaseUrl + "/fraud-check";
        try {
            return restTemplate.postForObject(url, request, FraudCheckResponse.class);
        } catch (RestClientException e) {
            log.error("ML fraud-check call failed, flagging for review: {}", e.getMessage());
            return buildConservativeFraudResponse();
        }
    }

    private RiskScoreResponse buildFallbackRiskScore() {
        RiskScoreResponse fallback = new RiskScoreResponse();
        fallback.setRiskScore(50.0);
        fallback.setRecommendedPremium(22);
        fallback.setRiskBand("MEDIUM");
        return fallback;
    }

    private FraudCheckResponse buildConservativeFraudResponse() {
        FraudCheckResponse fallback = new FraudCheckResponse();
        fallback.setFraudScore(50);           // force admin review on ML failure
        fallback.setRecommendation("REVIEW");
        return fallback;
    }
}