package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * A rooftop photovoltaic array. Generation is the rated peak power scaled by
 * the weather model's irradiance factor, which already folds in season (day
 * length / sun elevation) and cloudiness. No sun means no generation.
 */
public final class PvPanel implements EnergyAsset {

    private final String id;
    private final double ratedKwp;

    public PvPanel(String houseId, double ratedKwp) {
        this.id = houseId + "/pv";
        this.ratedKwp = ratedKwp;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public AssetType type() {
        return AssetType.PV;
    }

    @Override
    public AssetReading read(WeatherSnapshot weather, LocalDateTime time) {
        double kw = ratedKwp * weather.irradianceFactor();
        return AssetReading.generating(Math.max(0, kw));
    }
}
