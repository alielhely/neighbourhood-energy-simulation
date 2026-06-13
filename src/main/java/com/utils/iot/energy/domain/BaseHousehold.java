package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * The always-present background consumption of a household (lighting, fridge,
 * appliances, standby loads). Follows a typical residential daily profile with
 * a morning and a larger evening peak, plus a small fixed per-house scaling so
 * that not every house is identical.
 */
public final class BaseHousehold implements EnergyAsset {

    /** Relative load multiplier for each hour of the day (index 0..23). */
    private static final double[] HOURLY_PROFILE = {
            0.30, 0.28, 0.26, 0.25, 0.25, 0.30, // 00-05 night
            0.55, 0.95, 1.00, 0.80, 0.65, 0.60, // 06-11 morning peak
            0.65, 0.60, 0.55, 0.60, 0.75, 1.05, // 12-17 afternoon
            1.30, 1.40, 1.30, 1.05, 0.70, 0.45  // 18-23 evening peak
    };

    /** Average household baseline the profile is applied to, in kW. */
    private static final double BASELINE_KW = 0.45;

    private final String id;
    private final double scale;

    public BaseHousehold(String houseId, double scale) {
        this.id = houseId + "/base";
        this.scale = scale;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public AssetType type() {
        return AssetType.BASE_HOUSEHOLD;
    }

    @Override
    public AssetReading read(WeatherSnapshot weather, LocalDateTime time) {
        double kw = BASELINE_KW * HOURLY_PROFILE[time.getHour()] * scale;
        return AssetReading.consuming(kw);
    }
}
