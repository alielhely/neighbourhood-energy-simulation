package com.utils.iot.energy.web.dto;

/**
 * One point of the 24-hour history series, ready for charting.
 *
 * @param time                 ISO-8601 local time label (e.g. {@code 2026-01-01T06:15})
 * @param consumptionKw        total consumption at that instant
 * @param generationKw         total generation at that instant
 * @param netBeforeBatteryKw   net grid load before the battery
 * @param netAfterBatteryKw    net grid load after the battery (peak-shaved)
 * @param batteryPowerKw       signed battery power (+ discharge, − charge)
 * @param batterySocKwh        battery state of charge at that instant
 */
public record HistoryPointDto(
        String time,
        double consumptionKw,
        double generationKw,
        double netBeforeBatteryKw,
        double netAfterBatteryKw,
        double batteryPowerKw,
        double batterySocKwh
) {
}
