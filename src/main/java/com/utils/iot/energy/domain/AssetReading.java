package com.utils.iot.energy.domain;

/**
 * Instantaneous power produced by a single asset at one simulated instant.
 * Power is expressed in kW. An asset is either a pure load or pure generator,
 * but the record carries both fields so readings can be summed uniformly.
 *
 * @param consumptionKw power drawn from the grid (>= 0)
 * @param generationKw  power fed by local generation (>= 0)
 */
public record AssetReading(double consumptionKw, double generationKw) {

    public static final AssetReading ZERO = new AssetReading(0, 0);

    public static AssetReading consuming(double kw) {
        return new AssetReading(kw, 0);
    }

    public static AssetReading generating(double kw) {
        return new AssetReading(0, kw);
    }

    /** Net grid power: positive means import, negative means export. */
    public double netKw() {
        return consumptionKw - generationKw;
    }

    /** Total power magnitude flowing through the asset's meter. */
    public double throughputKw() {
        return consumptionKw + generationKw;
    }

    public AssetReading plus(AssetReading other) {
        return new AssetReading(
                consumptionKw + other.consumptionKw,
                generationKw + other.generationKw);
    }
}
