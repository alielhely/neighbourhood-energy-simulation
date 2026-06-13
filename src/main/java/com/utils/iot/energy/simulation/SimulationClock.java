package com.utils.iot.energy.simulation;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * The simulated wall clock. Advances in fixed 15-minute steps from a fixed
 * start instant. Independent of real time: one call to {@link #advance()} is one
 * simulation step regardless of how often it is invoked.
 */
public class SimulationClock {

    public static final int STEP_MINUTES = 15;
    public static final double STEP_HOURS = STEP_MINUTES / 60.0;

    private final LocalDateTime start;
    private LocalDateTime current;

    public SimulationClock(LocalDateTime start) {
        this.start = start;
        this.current = start;
    }

    public LocalDateTime now() {
        return current;
    }

    public LocalDateTime start() {
        return start;
    }

    /** Move the clock forward by one 15-minute step. */
    public void advance() {
        current = current.plusMinutes(STEP_MINUTES);
    }

    /** Return the clock to its start instant. */
    public void reset() {
        current = start;
    }

    /** Number of completed steps since start. */
    public long elapsedSteps() {
        return Duration.between(start, current).toMinutes() / STEP_MINUTES;
    }
}
