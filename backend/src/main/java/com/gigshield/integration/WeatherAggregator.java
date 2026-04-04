// com/gigshield/integration/WeatherAggregator.java
package com.gigshield.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherAggregator {

    private final WeatherClient    weatherClient;    // OpenWeatherMap
    private final OpenMeteoClient  openMeteoClient;  // Open-Meteo (free, no key)

    /**
     * Returns MAX across all sources.
     * For parametric insurance false negatives are worse than false positives —
     * a worker who couldn't deliver deserves the payout.
     * Fraud detection handles abuse.
     */
    public double getAggregatedRainfallMmPerHour(String city,
                                                 double latitude,
                                                 double longitude) {
        List<Double> readings = List.of(
                safeGetDouble(() -> weatherClient.getRainfallMmPerHour(city)),
                safeGetDouble(() -> openMeteoClient.getRainfallMmPerHour(latitude, longitude))
        );

        double max = readings.stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0.0);

        log.info("Aggregated rainfall city={} sources={} max={}mm/hr",
                city, readings, max);
        return max;
    }

    private double safeGetDouble(java.util.function.Supplier<Double> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.warn("Weather source failed during aggregation: {}", e.getMessage());
            return 0.0;
        }
    }
}