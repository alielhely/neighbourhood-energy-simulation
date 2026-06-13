package com.utils.iot.energy.simulation;

import java.time.LocalDateTime;

/**
 * One recorded point of neighbourhood-level history. The engine keeps a rolling
 * window of these covering the last 24 simulated hours.
 *
 * @param time                     simulated instant the sample was taken
 * @param consumptionKw            total neighbourhood consumption at that instant
 * @param generationKw             total neighbourhood generation at that instant
 * @param netLoadBeforeBatteryKw   consumption − generation (grid load without the battery)
 * @param netLoadAfterBatteryKw    grid load after the battery's charge/discharge
 * @param batteryPowerKw           signed battery power (+ discharge, − charge)
 * @param batterySocKwh            battery state of charge after this step
 */
public record StepSnapshot(
        LocalDateTime time,
        double consumptionKw,
        double generationKw,
        double netLoadBeforeBatteryKw,
        double netLoadAfterBatteryKw,
        double batteryPowerKw,
        double batterySocKwh
) {
}
