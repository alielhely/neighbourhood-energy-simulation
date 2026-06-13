package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.Season;
import com.utils.iot.energy.domain.WeatherSnapshot;

import java.time.LocalDateTime;

/**
 * Deterministic weather generator. Given a simulated instant it returns a fully
 * reproducible {@link WeatherSnapshot} — there is no randomness, so the same
 * time always yields the same weather. It models:
 *
 * <ul>
 *   <li>season from the month;</li>
 *   <li>temperature as a seasonal baseline plus a diurnal swing (coldest before
 *       dawn, warmest mid-afternoon);</li>
 *   <li>cloudiness as a smooth pseudo-pattern biased by season;</li>
 *   <li>solar irradiance from a seasonal day-length / sun-elevation curve,
 *       attenuated by cloud cover.</li>
 * </ul>
 */
public class WeatherModel {

    public WeatherSnapshot at(LocalDateTime time) {
        Season season = Season.fromMonth(time.getMonth());
        double hour = time.getHour() + time.getMinute() / 60.0;

        double temperature = temperature(season, hour);
        double cloudiness = cloudiness(season, time);
        double irradiance = irradianceFactor(season, hour, cloudiness);

        return new WeatherSnapshot(season, round(temperature), round(cloudiness), round(irradiance));
    }

    private double temperature(Season season, double hour) {
        double seasonalMean = switch (season) {
            case WINTER -> 3.0;
            case SPRING -> 12.0;
            case SUMMER -> 22.0;
            case AUTUMN -> 11.0;
        };
        // Diurnal swing: minimum ~03:00, maximum ~15:00.
        double diurnal = 5.0 * Math.cos((hour - 15.0) / 24.0 * 2 * Math.PI);
        return seasonalMean + diurnal;
    }

    private double cloudiness(Season season, LocalDateTime time) {
        double seasonalBase = switch (season) {
            case WINTER -> 0.60;
            case SPRING -> 0.45;
            case SUMMER -> 0.30;
            case AUTUMN -> 0.55;
        };
        // Smooth, reproducible variation that changes a few times per day.
        long block = time.getDayOfYear() * 8L + time.getHour() / 3;
        double noise = (Math.sin(block * 1.3) + Math.sin(block * 0.37)) / 2.0; // [-1, 1]
        double cloud = seasonalBase + noise * 0.30;
        return clamp(cloud);
    }

    private double irradianceFactor(Season season, double hour, double cloudiness) {
        double dayLength = switch (season) {
            case WINTER -> 8.5;
            case SPRING -> 12.5;
            case SUMMER -> 16.0;
            case AUTUMN -> 11.0;
        };
        double sunrise = 12.0 - dayLength / 2.0;
        double sunset = 12.0 + dayLength / 2.0;
        if (hour <= sunrise || hour >= sunset) {
            return 0.0;
        }
        // Sun elevation approximated by a half-sine across the daylight hours.
        double elevation = Math.sin(Math.PI * (hour - sunrise) / dayLength);
        double clear = elevation; // peak 1.0 at solar noon
        double attenuated = clear * (1.0 - 0.7 * cloudiness);
        return clamp(attenuated);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
