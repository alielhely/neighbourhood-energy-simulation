package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.Battery;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BatteryTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);
    private static final double STEP = SimulationClock.STEP_HOURS; // 0.25 h
    private static final double DELTA = 1e-9;

    @Test
    void neverExceedsCapacity() {
        Battery battery = new Battery(10, 100, 100, 1.0, 50, 40, 5);

        // Drive a large surplus repeatedly so it always wants to charge.
        for (int i = 0; i < 100; i++) {
            battery.applyStep(-1000, STEP);
            assertTrue(battery.socKwh() <= 10 + DELTA, "SoC must never exceed capacity");
        }
        assertEquals(10, battery.socKwh(), DELTA);
    }

    @Test
    void neverGoesBelowZero() {
        Battery battery = new Battery(10, 100, 100, 1.0, 50, 40, 5);

        // Drive a large net load repeatedly so it always wants to discharge.
        for (int i = 0; i < 100; i++) {
            battery.applyStep(1000, STEP);
            assertTrue(battery.socKwh() >= -DELTA, "SoC must never go below zero");
        }
        assertEquals(0, battery.socKwh(), DELTA);
    }

    @Test
    void respectsMaxChargeAndDischargePower() {
        Battery battery = new Battery(1000, 7, 9, 1.0, 50, 40, 500);

        double discharge = battery.applyStep(1000, STEP); // wants far more than 9 kW
        assertEquals(9, discharge, DELTA, "discharge capped at max discharge power");

        double charge = battery.applyStep(-1000, STEP); // wants far more than 7 kW
        assertEquals(-7, charge, DELTA, "charge capped at max charge power");
    }

    @Test
    void dischargesToShavePeakLoad() {
        Battery battery = new Battery(1000, 50, 50, 1.0, 40, 30, 500);

        double netBefore = 80;
        double power = battery.applyStep(netBefore, STEP);
        double netAfter = netBefore - power;

        assertTrue(power > 0, "battery should discharge during a peak");
        assertTrue(netAfter < netBefore, "net load after battery must be lower");
        assertEquals(40, netAfter, DELTA, "shaved down toward the peak threshold");
    }

    @Test
    void chargesOnPvSurplus() {
        Battery battery = new Battery(1000, 50, 50, 1.0, 55, 45, 500);

        double power = battery.applyStep(-20, STEP); // generation surplus
        assertEquals(-50, power, DELTA, "battery should charge (negative power) on surplus");
    }

    @Test
    void resetRestoresState() {
        Battery battery = new Battery(100, 50, 50, 1.0, 55, 45, 60);

        battery.applyStep(1000, STEP); // discharge, SoC drops
        assertNotEquals(60, battery.socKwh());

        battery.reset();
        assertEquals(60, battery.socKwh(), DELTA);
    }

    @Test
    void batteryReducesNeighbourhoodPeakLoad() {
        // A large battery with a low peak threshold so it shaves every peak.
        Battery battery = new Battery(100_000, 100, 100, 1.0, 30, 25, 50_000);
        SimulationEngine engine = new SimulationEngine(
                START, new WeatherModel(), new NeighbourhoodFactory().create(), battery);

        for (int i = 0; i < SimulationEngine.HISTORY_LIMIT; i++) {
            engine.step();
        }

        assertTrue(engine.maxNetLoadAfterBatteryKw() < engine.maxNetLoadBeforeBatteryKw(),
                "peak after battery must be lower than peak before");
        assertTrue(engine.maxNetLoadBeforeBatteryKw() - engine.maxNetLoadAfterBatteryKw() > 0,
                "there should be a positive peak-shaving effect");
    }
}
