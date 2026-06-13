package com.utils.iot.energy.simulation;

import java.time.LocalDateTime;

/**
 * One recorded point of neighbourhood-level history. The engine keeps a rolling
 * window of these covering the last 24 simulated hours.
 *
 * @param time            simulated instant the sample was taken
 * @param consumptionKw   total neighbourhood consumption at that instant
 * @param generationKw    total neighbourhood generation at that instant
 * @param netGridLoadKw   consumption minus generation (grid import if positive)
 */
public record StepSnapshot(
        LocalDateTime time,
        double consumptionKw,
        double generationKw,
        double netGridLoadKw
) {
}
