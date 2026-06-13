package com.utils.iot.energy.web.dto;

import java.util.List;

/**
 * The complete simulation state returned by {@code GET /api/simulation/state}
 * and consumed by the dashboard. All power values are kW, all energy values kWh.
 * {@code netGridLoadKw} is the instantaneous net load before the battery;
 * {@code maxNetBeforeKw} / {@code maxNetAfterKw} expose the peak-shaving effect.
 */
public record SimulationStateDto(
        boolean running,
        String simTime,
        String season,
        double temperatureC,
        double cloudiness,
        double irradianceFactor,
        double consumptionKw,
        double generationKw,
        double netGridLoadKw,
        int stepMinutes,
        int houseCount,
        int publicChargerCount,
        double totalConsumptionKwh,
        double totalGenerationKwh,
        double netGridKwh,
        BatteryDto battery,
        double maxNetBeforeKw,
        double maxNetAfterKw,
        double peakShavedKw,
        List<MeterDto> meters,
        List<HistoryPointDto> history
) {
}
