package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.CumulativeMeter;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationResetTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);

    @Test
    void resetClearsClockHistoryAndMeters() {
        SimulationEngine engine = new SimulationEngine(
                START, new WeatherModel(), new NeighbourhoodFactory().create());

        double initialSoc = engine.battery().socKwh();

        for (int i = 0; i < 20; i++) {
            engine.step();
        }

        // Sanity: state actually accumulated before reset.
        assertTrue(engine.history().size() > 0);
        assertTrue(engine.totalConsumptionKwh() > 0);
        assertTrue(engine.clock().elapsedSteps() > 0);

        engine.reset();

        assertEquals(START, engine.clock().now());
        assertEquals(0, engine.clock().elapsedSteps());
        assertEquals(0, engine.history().size());
        assertEquals(0.0, engine.totalConsumptionKwh());
        assertEquals(0.0, engine.totalGenerationKwh());
        for (CumulativeMeter meter : engine.meters()) {
            assertEquals(0.0, meter.cumulativeKwh(), "meter cleared: " + meter.label());
        }

        // Battery state and peak-shaving metrics are restored too.
        assertEquals(initialSoc, engine.battery().socKwh(), 1e-9, "battery SoC restored");
        assertEquals(0.0, engine.maxNetLoadBeforeBatteryKw());
        assertEquals(0.0, engine.maxNetLoadAfterBatteryKw());
        assertEquals(0.0, engine.lastBatteryPowerKw());
    }

    @Test
    void historyIsCappedAtTwentyFourHours() {
        SimulationEngine engine = new SimulationEngine(
                START, new WeatherModel(), new NeighbourhoodFactory().create());

        // Run more than a day of steps; history must not exceed 96 samples.
        for (int i = 0; i < 150; i++) {
            engine.step();
        }

        assertEquals(SimulationEngine.HISTORY_LIMIT, engine.history().size());
        assertEquals(96, engine.history().size());
    }
}
