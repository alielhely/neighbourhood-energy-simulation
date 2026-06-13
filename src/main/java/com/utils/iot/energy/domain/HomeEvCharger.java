package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * A private home wall-box EV charger. Cars are charged overnight: charging
 * happens in an evening window and only on the subset of days the resident
 * plugs in. Both the schedule and the day pattern are a deterministic function
 * of the owning house's index, so behaviour is reproducible but varied.
 */
public final class HomeEvCharger implements EnergyAsset {

    private static final double CHARGE_KW = 7.4;
    private static final int WINDOW_START_HOUR = 18;
    private static final int WINDOW_END_HOUR = 23;

    private final String id;
    private final int houseIndex;

    public HomeEvCharger(String houseId, int houseIndex) {
        this.id = houseId + "/home-ev";
        this.houseIndex = houseIndex;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public AssetType type() {
        return AssetType.HOME_EV_CHARGER;
    }

    @Override
    public AssetReading read(WeatherSnapshot weather, LocalDateTime time) {
        int hour = time.getHour();
        boolean inWindow = hour >= WINDOW_START_HOUR && hour < WINDOW_END_HOUR;
        boolean pluggedInToday = (time.getDayOfYear() + houseIndex) % 2 == 0;
        if (inWindow && pluggedInToday) {
            return AssetReading.consuming(CHARGE_KW);
        }
        return AssetReading.ZERO;
    }
}
