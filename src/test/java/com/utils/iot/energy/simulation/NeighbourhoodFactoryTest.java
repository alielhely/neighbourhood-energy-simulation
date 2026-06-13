package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.AssetType;
import com.utils.iot.energy.domain.House;
import com.utils.iot.energy.domain.Neighbourhood;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeighbourhoodFactoryTest {

    private final Neighbourhood neighbourhood = new NeighbourhoodFactory().create();

    @Test
    void hasExactlyThirtyHouses() {
        assertEquals(30, neighbourhood.houseCount());
    }

    @Test
    void hasExactlySixPublicChargers() {
        assertEquals(6, neighbourhood.publicChargerCount());
    }

    @Test
    void everyHouseHasBaseHouseholdConsumption() {
        for (House house : neighbourhood.houses()) {
            long baseAssets = house.assets().stream()
                    .filter(a -> a.type() == AssetType.BASE_HOUSEHOLD)
                    .count();
            assertEquals(1, baseAssets, "each house has exactly one base load: " + house.id());
        }
    }

    @Test
    void distributionIsDeterministicAndFixed() {
        assertEquals(20, countOf(AssetType.PV), "PV panels");
        assertEquals(15, countOf(AssetType.HEAT_PUMP), "heat pumps");
        assertEquals(12, countOf(AssetType.HOME_EV_CHARGER), "home EV chargers");
        assertEquals(6, countOf(AssetType.PUBLIC_EV_CHARGER), "public EV chargers");
    }

    @Test
    void rebuildingProducesAnIdenticalConfiguration() {
        Neighbourhood other = new NeighbourhoodFactory().create();
        assertEquals(neighbourhood.houseCount(), other.houseCount());
        assertEquals(countOf(AssetType.PV), countByType(other, AssetType.PV));
        assertTrue(neighbourhood.houses().get(0).id().equals(other.houses().get(0).id()));
    }

    private long countOf(AssetType type) {
        return countByType(neighbourhood, type);
    }

    private static long countByType(Neighbourhood n, AssetType type) {
        return n.allAssets().filter(a -> a.type() == type).count();
    }
}
