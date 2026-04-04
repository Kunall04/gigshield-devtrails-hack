// com/gigshield/integration/dto/WeatherResponse.java
package com.gigshield.integration.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)   // ignore the 50+ fields we don't need
public class WeatherResponse {

    @JsonProperty("rain")
    private Rain rain;

    @JsonProperty("main")
    private MainData main;

    @JsonProperty("name")
    private String cityName;

    @JsonProperty("cod")
    private int cod;

    // rain object is absent entirely when it isn't raining
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Rain {
        @JsonProperty("1h")
        private Double oneHour;   // Double (nullable) — absent when < 1h data

        @JsonProperty("3h")
        private Double threeHour;

        public double getOneHourSafe() {
            return oneHour != null ? oneHour : 0.0;
        }
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MainData {
        @JsonProperty("temp")
        private double temp;

        @JsonProperty("humidity")
        private int humidity;
    }

    /** Safe accessor — returns 0.0 when rain object is absent */
    public double getRainfallMmPerHour() {
        if (rain == null) return 0.0;
        return rain.getOneHourSafe();
    }
}