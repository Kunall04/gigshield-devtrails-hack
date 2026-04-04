// com/gigshield/integration/CurfewClient.java
package com.gigshield.integration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * In dev: mocked via application-dev.yml property gigshield.mock.curfew-cities.
 * In prod: integrate a government notification feed or admin-driven flag.
 */
@Slf4j
@Component
public class CurfewClient {

    @Value("${gigshield.mock.curfew-active:false}")
    private boolean mockCurfewActive;

    @Value("${gigshield.mock.curfew-cities:}")
    private Set<String> mockCurfewCities;

    /**
     * Returns true if a curfew/lockdown is active in the given city.
     */
    public boolean isCurfewActive(String city) {
        if (mockCurfewActive && mockCurfewCities.contains(city.toLowerCase())) {
            log.info("[MOCK] Curfew is active for city={}", city);
            return true;
        }
        // Production: call real government REST feed here
        return false;
    }
}