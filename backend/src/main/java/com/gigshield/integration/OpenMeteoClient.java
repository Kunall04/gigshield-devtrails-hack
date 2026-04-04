// com/gigshield/integration/OpenMeteoClient.java
package com.gigshield.integration;

import com.gigshield.config.AppConstants;
import com.gigshield.integration.dto.OpenMeteoResponse;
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
public class OpenMeteoClient {

    private final RestTemplate        restTemplate;
    private final StringRedisTemplate redis;

    @Value("${gigshield.openmeteo.api-url:}")
    private String apiUrl;

    /**
     * Open-Meteo is coordinate-based — no city name ambiguity,
     * no API key required, free and unlimited.
     * Returns current hour's rainfall in mm.
     */
    public double getRainfallMmPerHour(double latitude, double longitude) {
        String cacheKey = String.format("openmeteo:rain:%.4f:%.4f", latitude, longitude);

        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Open-Meteo cache hit lat={} lon={}", latitude, longitude);
            return Double.parseDouble(cached);
        }

        try {
            String url = UriComponentsBuilder.fromHttpUrl(apiUrl)
                    .queryParam("latitude",           latitude)
                    .queryParam("longitude",          longitude)
                    .queryParam("current",            "rain,precipitation")
                    .queryParam("timezone",           "Asia/Kolkata")
                    .queryParam("forecast_days",      1)
                    .toUriString();

            OpenMeteoResponse response =
                    restTemplate.getForObject(url, OpenMeteoResponse.class);

            double rainfall = 0.0;
            if (response != null && response.getCurrent() != null) {
                // Open-Meteo "rain" = rain only, "precipitation" = rain+snow+showers
                // Use precipitation for broadest coverage
                Double precip = response.getCurrent().getPrecipitation();
                Double rain   = response.getCurrent().getRain();
                rainfall = precip != null ? precip : (rain != null ? rain : 0.0);
            }

            redis.opsForValue().set(
                    cacheKey,
                    String.valueOf(rainfall),
                    AppConstants.WEATHER_CACHE_TTL_SEC, TimeUnit.SECONDS);

            log.info("Open-Meteo rainfall lat={} lon={}: {}mm/hr", latitude, longitude, rainfall);
            return rainfall;

        } catch (RestClientException e) {
            log.error("Open-Meteo call failed lat={} lon={}: {}", latitude, longitude, e.getMessage());
            return 0.0;
        }
    }
}