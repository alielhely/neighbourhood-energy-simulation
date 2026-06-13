package com.utils.iot.energy.web.dto;

/**
 * Battery state as exposed to the UI. Power is signed: positive = discharging,
 * negative = charging.
 *
 * @param capacityKwh    usable capacity
 * @param socKwh         current state of charge in kWh
 * @param socPercent     current state of charge as a percentage of capacity
 * @param powerKw        latest battery power (+ discharge, − charge)
 * @param maxChargeKw    maximum charge power
 * @param maxDischargeKw maximum discharge power
 */
public record BatteryDto(
        double capacityKwh,
        double socKwh,
        double socPercent,
        double powerKw,
        double maxChargeKw,
        double maxDischargeKw
) {
}
