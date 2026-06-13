package com.utils.iot.energy.domain;

/**
 * A running energy total (kWh) for one category of asset, accumulated since the
 * simulation started. Mutable on purpose: a meter is a long-lived register that
 * the engine adds to on every step.
 */
public final class CumulativeMeter {

    private final AssetType type;
    private double cumulativeKwh;

    public CumulativeMeter(AssetType type) {
        this.type = type;
    }

    /**
     * Add the energy delivered over one step.
     *
     * @param powerKw    average power over the step, in kW
     * @param stepHours  step duration in hours (0.25 for a 15-minute step)
     */
    public void accumulate(double powerKw, double stepHours) {
        cumulativeKwh += powerKw * stepHours;
    }

    public AssetType type() {
        return type;
    }

    public String label() {
        return type.label();
    }

    public double cumulativeKwh() {
        return cumulativeKwh;
    }

    public void reset() {
        cumulativeKwh = 0;
    }
}
