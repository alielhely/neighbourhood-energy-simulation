package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * A shared public EV charge point. Rather than a single car, it represents a
 * post whose draw follows an hourly utilisation profile (busy through the day,
 * quiet overnight). A small per-charger phase keeps the six posts from moving
 * in lockstep.
 */
public final class PublicEvCharger implements EnergyAsset {

    private static final double RATED_KW = 11.0;

    /** Fraction of rated power drawn at each hour of the day (index 0..23). */
    private static final double[] UTILISATION = {
            0.05, 0.05, 0.05, 0.05, 0.05, 0.10, // 00-05
            0.20, 0.45, 0.60, 0.55, 0.50, 0.55, // 06-11
            0.60, 0.55, 0.50, 0.55, 0.60, 0.65, // 12-17
            0.60, 0.45, 0.35, 0.25, 0.15, 0.08  // 18-23
    };

    private final String id;
    private final int index;

    public PublicEvCharger(int index) {
        this.index = index;
        this.id = "PUBLIC-" + index;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public AssetType type() {
        return AssetType.PUBLIC_EV_CHARGER;
    }

    @Override
    public AssetReading read(WeatherSnapshot weather, LocalDateTime time) {
        int hour = (time.getHour() + index) % 24;
        double kw = RATED_KW * UTILISATION[hour];
        return AssetReading.consuming(kw);
    }
}
