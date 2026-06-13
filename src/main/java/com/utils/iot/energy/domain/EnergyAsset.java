package com.utils.iot.energy.domain;

import java.time.LocalDateTime;

/**
 * A device that consumes or generates electricity. Implementations are
 * stateless and deterministic: a reading depends only on the asset's fixed
 * configuration, the current weather, and the simulated time.
 */
public interface EnergyAsset {

    String id();

    AssetType type();

    AssetReading read(WeatherSnapshot weather, LocalDateTime time);
}
