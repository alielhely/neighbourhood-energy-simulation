package com.utils.iot.energy.domain;

/**
 * A single neighbourhood-scale battery used for peak shaving. Unlike the
 * {@link EnergyAsset} implementations it is deliberately <b>stateful</b> — its
 * state of charge evolves over the simulation — but its control law is a pure,
 * deterministic function of the net load and the step duration.
 *
 * <p>Sign convention for power (kW): <b>positive = discharging</b> (the battery
 * supplies the grid, reducing net load); <b>negative = charging</b> (the battery
 * draws power, increasing net load). Net load after the battery is therefore
 * {@code netAfter = netBefore - batteryPowerKw}.
 *
 * <p>Control strategy:
 * <ul>
 *   <li>discharge when net load is above the peak threshold (shave the peak);</li>
 *   <li>charge when there is PV surplus (negative net load) or net load is low;</li>
 *   <li>never charge past capacity, never discharge below zero;</li>
 *   <li>never exceed the max charge / discharge power.</li>
 * </ul>
 * Round-trip losses are applied on charging (energy stored = energy in ×
 * efficiency).
 */
public final class Battery {

    private final double capacityKwh;
    private final double maxChargeKw;
    private final double maxDischargeKw;
    private final double roundTripEfficiency;
    private final double peakThresholdKw;
    private final double chargeThresholdKw;
    private final double initialSocKwh;

    private double socKwh;

    public Battery(double capacityKwh,
                   double maxChargeKw,
                   double maxDischargeKw,
                   double roundTripEfficiency,
                   double peakThresholdKw,
                   double chargeThresholdKw,
                   double initialSocKwh) {
        this.capacityKwh = capacityKwh;
        this.maxChargeKw = maxChargeKw;
        this.maxDischargeKw = maxDischargeKw;
        this.roundTripEfficiency = roundTripEfficiency;
        this.peakThresholdKw = peakThresholdKw;
        this.chargeThresholdKw = chargeThresholdKw;
        this.initialSocKwh = clampSoc(initialSocKwh, capacityKwh);
        this.socKwh = this.initialSocKwh;
    }

    /**
     * A sensible neighbourhood default: 250 kWh usable, 50 kW charge / 60 kW
     * discharge, 95 % round-trip, starting half full. Discharges above 75 kW net
     * (the genuine daily peaks), charges below 55 kW (midday PV trough and any
     * surplus). The threshold sits above the sustained overnight load so charge
     * is reserved for the morning and evening peaks rather than drained at night.
     */
    public static Battery neighbourhoodDefault() {
        return new Battery(250.0, 50.0, 60.0, 0.95, 75.0, 55.0, 125.0);
    }

    /**
     * Decide and apply the battery's action for one step.
     *
     * @param netLoadKw the neighbourhood net load before the battery (kW)
     * @param stepHours the step duration in hours
     * @return the signed battery power in kW (+ discharge, - charge)
     */
    public double applyStep(double netLoadKw, double stepHours) {
        double powerKw;

        if (netLoadKw > peakThresholdKw) {
            // Discharge just enough to shave down toward the threshold.
            double want = Math.min(maxDischargeKw, netLoadKw - peakThresholdKw);
            double availableKw = socKwh / stepHours; // deliverable from stored energy
            double dischargeKw = Math.max(0.0, Math.min(want, availableKw));
            socKwh -= dischargeKw * stepHours;
            powerKw = dischargeKw;
        } else if (netLoadKw < chargeThresholdKw) {
            // Charge in the trough / on surplus, leaving headroom in capacity.
            double want = Math.min(maxChargeKw, chargeThresholdKw - netLoadKw);
            double headroomKw = (capacityKwh - socKwh) / (stepHours * roundTripEfficiency);
            double chargeKw = Math.max(0.0, Math.min(want, headroomKw));
            socKwh += chargeKw * stepHours * roundTripEfficiency;
            powerKw = -chargeKw;
        } else {
            powerKw = 0.0;
        }

        // Defensive clamp against floating-point drift.
        socKwh = clampSoc(socKwh, capacityKwh);
        return powerKw;
    }

    /** Restore the battery to its initial state of charge. */
    public void reset() {
        socKwh = initialSocKwh;
    }

    public double capacityKwh() {
        return capacityKwh;
    }

    public double maxChargeKw() {
        return maxChargeKw;
    }

    public double maxDischargeKw() {
        return maxDischargeKw;
    }

    public double roundTripEfficiency() {
        return roundTripEfficiency;
    }

    public double socKwh() {
        return socKwh;
    }

    public double socPercent() {
        return capacityKwh == 0 ? 0 : socKwh / capacityKwh * 100.0;
    }

    private static double clampSoc(double value, double capacity) {
        return Math.max(0.0, Math.min(capacity, value));
    }
}
