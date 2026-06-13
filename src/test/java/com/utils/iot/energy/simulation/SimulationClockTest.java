package com.utils.iot.energy.simulation;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimulationClockTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);

    @Test
    void advancesInFifteenMinuteSteps() {
        SimulationClock clock = new SimulationClock(START);

        clock.advance();
        assertEquals(START.plusMinutes(15), clock.now());

        clock.advance();
        assertEquals(START.plusMinutes(30), clock.now());
    }

    @Test
    void fourStepsEqualOneHour() {
        SimulationClock clock = new SimulationClock(START);

        for (int i = 0; i < 4; i++) {
            clock.advance();
        }

        assertEquals(START.plusHours(1), clock.now());
        assertEquals(4, clock.elapsedSteps());
    }

    @Test
    void aFullDayIsNinetySixSteps() {
        SimulationClock clock = new SimulationClock(START);

        for (int i = 0; i < 96; i++) {
            clock.advance();
        }

        assertEquals(START.plusDays(1), clock.now());
        assertEquals(96, clock.elapsedSteps());
    }

    @Test
    void resetReturnsToStart() {
        SimulationClock clock = new SimulationClock(START);
        clock.advance();
        clock.advance();

        clock.reset();

        assertEquals(START, clock.now());
        assertEquals(0, clock.elapsedSteps());
    }
}
