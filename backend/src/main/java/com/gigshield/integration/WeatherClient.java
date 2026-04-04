// com/gigshield/integration/WeatherClient.java
package com.gigshield.integration;

import com.gigshield.config.AppConstants;
import com.gigshield.integration.dto.WeatherResponse;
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
public class WeatherClient {

    private final RestTemplate        restTemplate;
    private final StringRedisTemplate redis;

    @Value("${gigshield.weather.api-url:https://api.openweathermap.org/data/2.5/weather}")
    private String weatherApiUrl;

    @Value("${gigshield.weather.api-key:}")
    private String apiKey;

    public double getRainfallMmPerHour(String city) {
        String cacheKey = "weather:rain:" + city.toLowerCase();

        String cached = redis.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Weather cache hit for city={}", city);
            return Double.parseDouble(cached);
        }

        try {
            String url = UriComponentsBuilder.fromHttpUrl(weatherApiUrl)
                    .queryParam("q",     city)
                    .queryParam("appid", apiKey)
                    .queryParam("units", "metric")
                    .toUriString();

            WeatherResponse response = restTemplate.getForObject(url, WeatherResponse.class);

            // getRainfallMmPerHour() handles null rain object safely
            double rainfall = (response != null) ? response.getRainfallMmPerHour() : 0.0;

            redis.opsForValue().set(
                    cacheKey,
                    String.valueOf(rainfall),
                    AppConstants.WEATHER_CACHE_TTL_SEC, TimeUnit.SECONDS);

            log.info("Weather fetched for city={}: rainfall={}mm/hr", city, rainfall);
            return rainfall;

        } catch (RestClientException e) {
            log.error("Weather API call failed for city={}: {}", city, e.getMessage());
            return 0.0;
        }
    }
}