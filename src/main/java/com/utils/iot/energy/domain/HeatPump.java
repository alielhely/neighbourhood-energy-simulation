package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * An air-source heat pump for space heating. Electrical consumption rises as
 * the outdoor temperature falls below the comfort set point: colder air means
 * more heat demand and a lower coefficient of performance. Above the heating
 * threshold the pump idles.
 */
public final class HeatPump implements EnergyAsset {

    /** Indoor comfort set point; heating is needed below this. */
    private static final double SET_POINT_C = 18.0;

    /** Electrical kW required per degree of temperature deficit. */
    private static final double KW_PER_DEGREE = 0.18;

    /** Electrical power ceiling of the unit, in kW. */
    private static final double RATED_KW = 3.0;

    private final String id;

    public HeatPump(String houseId) {
        this.id = houseId + "/heatpump";
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public AssetType type() {
        return AssetType.HEAT_PUMP;
    }

    @Override
    public AssetReading read(WeatherSnapshot weather, LocalDateTime time) {
        double deficit = SET_POINT_C - weather.temperatureC();
        if (deficit <= 0) {
            return AssetReading.ZERO;
        }
        double kw = Math.min(RATED_KW, deficit * KW_PER_DEGREE);
        return AssetReading.consuming(kw);
    }
}
