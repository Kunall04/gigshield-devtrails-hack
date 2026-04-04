// com/gigshield/integration/AqiClient.java
package com.gigshield.integration;

import com.gigshield.config.AppConstants;
import com.gigshield.integration.dto.AqiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class AqiClient {

    private final RestTemplate        restTemplate;
    private final StringRedisTemplate redis;

    @Value("${gigshield.aqi.api-url:https://api.waqi.info/feed}")
    private String aqiApiUrl;

    @Value("${gigshield.aqi.api-key:}")
    private String apiKey;

    public int getCurrentAqi(String city) {
        String cacheKey = "aqi:" + city.toLowerCase();

        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("AQI cache hit for city={}", city);
            return Integer.parseInt(cached);
        }

        try {
            String url = UriComponentsBuilder
                    .fromHttpUrl(aqiApiUrl + "/" + city + "/")
                    .queryParam("token", apiKey)
                    .toUriString();

            AqiResponse response = restTemplate.getForObject(url, AqiResponse.class);

            if (response == null || !response.isOk() || response.getData() == null) {
                log.warn("AQI response invalid or status not ok for city={}", city);
                return 0;
            }

            // getAqiSafe() handles "-" string and null gracefully
            int aqi = response.getData().getAqiSafe();

            redis.opsForValue().set(
                    cacheKey,
                    String.valueOf(aqi),
                    AppConstants.AQI_CACHE_TTL_SEC, TimeUnit.SECONDS);

            log.info("AQI fetched for city={}: aqi={}", city, aqi);
            return aqi;

        } catch (RestClientException e) {
            log.error("AQI API call failed for city={}: {}", city, e.getMessage());
            return 0;
        }
    }
}