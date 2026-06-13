package com.utils.iot.energy.domain;

/**
 * Immutable weather state for a single simulated instant.
 *
 * @param season           the meteorological season
 * @param temperatureC     outdoor air temperature in degrees Celsius
 * @param cloudiness       cloud cover fraction in [0, 1] (0 = clear sky)
 * @param irradianceFactor effective solar irradiance in [0, 1] (0 = no sun)
 */
public record WeatherSnapshot(
        Season season,
        double temperatureC,
        double cloudiness,
        double irradianceFactor
) {
}
