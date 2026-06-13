package com.utils.iot.energy.domain;

import java.util.List;

/**
 * A single dwelling. Every house owns a base household load and may, depending
 * on the fixed neighbourhood configuration, additionally own a PV array, a heat
 * pump and a home EV charger.
 *
 * @param id     stable identifier, e.g. {@code HOUSE-07}
 * @param index  zero-based position used by the deterministic configuration
 * @param assets all energy assets belonging to this house
 */
public record House(String id, int index, List<EnergyAsset> assets) {

    public House {
        assets = List.copyOf(assets);
    }
}
