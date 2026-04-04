// com/gigshield/integration/AqiAggregator.java
package com.gigshield.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.OptionalDouble;

@Slf4j
@Component
@RequiredArgsConstructor
public class AqiAggregator {

    private final AqiClient aqiClient;   // WAQI

    /**
     * Currently single source — structured for easy addition of
     * CPCB or IQAir as second source later.
     * Uses MAX for same reason as rainfall — protect the worker.
     */
    public int getAggregatedAqi(String city) {
        List<Integer> readings = List.of(
                safeGet(() -> aqiClient.getCurrentAqi(city))
        );

        int max = readings.stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);

        log.info("Aggregated AQI for city={}: readings={} max={}",
                city, readings, max);
        return max;
    }

    private int safeGet(java.util.function.Supplier<Integer> supplier) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.warn("AQI source failed during aggregation: {}", e.getMessage());
            return 0;
        }
    }
}