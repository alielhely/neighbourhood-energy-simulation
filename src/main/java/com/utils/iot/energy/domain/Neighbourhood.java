package com.utils.iot.energy.domain;

import java.util.List;
import java.util.stream.Stream;

/**
 * The full simulated estate: a fixed set of houses plus the shared public EV
 * chargers. The collections are immutable; the deterministic make-up is decided
 * once by the {@code NeighbourhoodFactory}.
 *
 * @param houses         the dwellings (exactly 30 in the standard configuration)
 * @param publicChargers the shared chargers (exactly 6 in the standard configuration)
 */
public record Neighbourhood(List<House> houses, List<PublicEvCharger> publicChargers) {

    public Neighbourhood {
        houses = List.copyOf(houses);
        publicChargers = List.copyOf(publicChargers);
    }

    /** Every individual asset across all houses and public chargers. */
    public Stream<EnergyAsset> allAssets() {
        Stream<EnergyAsset> houseAssets = houses.stream().flatMap(h -> h.assets().stream());
        Stream<EnergyAsset> chargers = publicChargers.stream().map(c -> (EnergyAsset) c);
        return Stream.concat(houseAssets, chargers);
    }

    public int houseCount() {
        return houses.size();
    }

    public int publicChargerCount() {
        return publicChargers.size();
    }
}
