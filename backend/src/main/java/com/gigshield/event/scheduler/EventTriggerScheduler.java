// com/gigshield/event/scheduler/EventTriggerScheduler.java
package com.gigshield.event.scheduler;

import com.gigshield.config.AppConstants;
import com.gigshield.event.dto.CreateEventRequest;
import com.gigshield.event.enums.EventStatus;
import com.gigshield.event.enums.EventType;
import com.gigshield.event.repository.DisruptionEventRepository;
import com.gigshield.event.service.EventService;
import com.gigshield.integration.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.gigshield.config.AppConstants.AQI_THRESHOLD;
import static com.gigshield.config.AppConstants.RAIN_THRESHOLD_MM;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventTriggerScheduler {

    private static final Map<String, double[]> CITY_COORDS = Map.of(
            "Delhi",     new double[]{28.6139, 77.2090},
            "Mumbai",    new double[]{19.0760, 72.8777},
            "Bengaluru", new double[]{12.9716, 77.5946},
            "Bangalore", new double[]{12.9716, 77.5946},
            "Chennai",   new double[]{13.0827, 80.2707},
            "Hyderabad", new double[]{17.3850, 78.4867},
            "Kolkata",   new double[]{22.5726, 88.3639}
    );

    private final WeatherClient weatherClient;
    private final AqiClient     aqiClient;

    // With
    private final WeatherAggregator weatherAggregator;
    private final AqiAggregator aqiAggregator;

    private final CurfewClient              curfewClient;
    private final EventService              eventService;
    private final DisruptionEventRepository eventRepo;

    /**
     * Spring cannot auto-split a comma-separated String into List<String>
     * from @Value without a custom converter. Inject as String and split manually.
     */
    @Value("${gigshield.monitored-cities:Delhi,Mumbai,Bengaluru,Chennai,Hyderabad,Kolkata}")
    private String monitoredCitiesRaw;

    @Scheduled(fixedRateString = "${gigshield.scheduler.poll-interval-ms:900000}")
    public void pollAndFireTriggers() {
        List<String> cities = Arrays.stream(monitoredCitiesRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();

        for (String city : cities) {
            checkRain(city);
            checkAqi(city);
            checkCurfew(city);
        }
    }

    private void checkRain(String city) {
        try {
            double[] coords = CITY_COORDS.getOrDefault(city, new double[]{0.0, 0.0});
            double mm = weatherAggregator.getAggregatedRainfallMmPerHour(
                    city, coords[0], coords[1]);

            if (mm >= RAIN_THRESHOLD_MM && !isEventActive(city, EventType.RAIN)) {
                createEvent(city, EventType.RAIN, mm, "AGGREGATED");
            }
        } catch (Exception e) {
            log.error("Rain check failed for city={}: {}", city, e.getMessage());
        }
    }

    private void checkAqi(String city) {
        try {
            int aqi = aqiAggregator.getAggregatedAqi(city);
            if (aqi >= AQI_THRESHOLD && !isEventActive(city, EventType.AQI)) {
                createEvent(city, EventType.AQI, (double) aqi, "AGGREGATED");
            }
        } catch (Exception e) {
            log.error("AQI check failed for city={}: {}", city, e.getMessage());
        }
    }

    private void checkCurfew(String city) {
        try {
            if (curfewClient.isCurfewActive(city)
                    && !isEventActive(city, EventType.CURFEW)) {
                createEvent(city, EventType.CURFEW, null, "CurfewFeed");
            }
        } catch (Exception e) {
            log.error("Curfew check failed for city={}: {}", city, e.getMessage());
        }
    }

    private boolean isEventActive(String city, EventType type) {
        return eventRepo.existsByCityAndEventTypeAndStatus(
                city, type, EventStatus.ACTIVE);
    }

    private void createEvent(String city, EventType type,
                             Double metric, String source) {
        CreateEventRequest req = new CreateEventRequest();
        req.setEventType(type);
        req.setCity(city);
        req.setMetricValue(metric);
        req.setSourceSystem(source);
        eventService.createEvent(req);
        log.info("Auto-trigger fired: city={} type={} metric={}", city, type, metric);
    }
}