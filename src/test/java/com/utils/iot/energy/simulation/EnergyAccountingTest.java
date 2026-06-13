package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.AssetType;
import com.utils.iot.energy.domain.CumulativeMeter;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnergyAccountingTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final double DELTA = 1e-9;

    @Test
    void meterConvertsPowerToEnergyOverStepDuration() {
        CumulativeMeter meter = new CumulativeMeter(AssetType.BASE_HOUSEHOLD);

        // 4 kW held for one 15-minute step => 4 * 0.25 = 1 kWh.
        meter.accumulate(4.0, SimulationClock.STEP_HOURS);
        assertEquals(1.0, meter.cumulativeKwh(), DELTA);

        // Another 8 kW step => + 8 * 0.25 = 2 kWh, total 3 kWh.
        meter.accumulate(8.0, SimulationClock.STEP_HOURS);
        assertEquals(3.0, meter.cumulativeKwh(), DELTA);
    }

    @Test
    void fourStepsAtConstantPowerEqualOneHourOfEnergy() {
        CumulativeMeter meter = new CumulativeMeter(AssetType.HEAT_PUMP);

        for (int i = 0; i < 4; i++) {
            meter.accumulate(10.0, SimulationClock.STEP_HOURS);
        }

        // 10 kW for one hour = 10 kWh.
        assertEquals(10.0, meter.cumulativeKwh(), DELTA);
    }

    @Test
    void engineTotalsMatchInstantaneousPowerTimesStepHours() {
        SimulationEngine engine = newEngine();

        // Power at the (still current) start instant, captured before stepping.
        SimulationEngine.CurrentSample sample = engine.sampleNow();
        engine.step();

        assertEquals(sample.consumptionKw() * SimulationClock.STEP_HOURS,
                engine.totalConsumptionKwh(), DELTA);
        assertEquals(sample.generationKw() * SimulationClock.STEP_HOURS,
                engine.totalGenerationKwh(), DELTA);
    }

    @Test
    void perTypeMetersSumToTheConsumptionTotal() {
        SimulationEngine engine = newEngine();

        for (int i = 0; i < 8; i++) {
            engine.step();
        }

        double loadMeters = engine.meters().stream()
                .filter(m -> m.type().isLoad())
                .mapToDouble(CumulativeMeter::cumulativeKwh)
                .sum();

        assertEquals(engine.totalConsumptionKwh(), loadMeters, 1e-6);
    }

    private static SimulationEngine newEngine() {
        return new SimulationEngine(START, new WeatherModel(), new NeighbourhoodFactory().create());
    }
}
