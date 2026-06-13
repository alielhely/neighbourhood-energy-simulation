package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.BaseHousehold;
import com.utils.iot.energy.domain.EnergyAsset;
import com.utils.iot.energy.domain.HeatPump;
import com.utils.iot.energy.domain.HomeEvCharger;
import com.utils.iot.energy.domain.House;
import com.utils.iot.energy.domain.Neighbourhood;
import com.utils.iot.energy.domain.PublicEvCharger;
import com.utils.iot.energy.domain.PvPanel;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the neighbourhood with a fixed, deterministic configuration — no
 * randomness, so every run produces an identical estate.
 *
 * <p>Standard configuration (30 houses, indices 0..29):
 * <ul>
 *   <li>all 30 houses have a base household load;</li>
 *   <li>PV panel  when {@code index % 3 != 0}  → 20 houses;</li>
 *   <li>heat pump when {@code index % 2 == 0}  → 15 houses;</li>
 *   <li>home EV   when {@code index % 5 < 2}   → 12 houses;</li>
 *   <li>plus exactly 6 shared public EV chargers.</li>
 * </ul>
 */
public class NeighbourhoodFactory {

    public static final int HOUSE_COUNT = 30;
    public static final int PUBLIC_CHARGER_COUNT = 6;

    public Neighbourhood create() {
        List<House> houses = new ArrayList<>(HOUSE_COUNT);
        for (int i = 0; i < HOUSE_COUNT; i++) {
            houses.add(buildHouse(i));
        }

        List<PublicEvCharger> chargers = new ArrayList<>(PUBLIC_CHARGER_COUNT);
        for (int i = 1; i <= PUBLIC_CHARGER_COUNT; i++) {
            chargers.add(new PublicEvCharger(i));
        }

        return new Neighbourhood(houses, chargers);
    }

    private House buildHouse(int index) {
        String id = String.format("HOUSE-%02d", index);
        List<EnergyAsset> assets = new ArrayList<>();

        // Small deterministic per-house variation in baseline demand.
        double baseScale = 0.85 + (index % 7) * 0.05;
        assets.add(new BaseHousehold(id, baseScale));

        if (hasPv(index)) {
            // Rated PV between 3.0 and 4.4 kWp, deterministic by index.
            double ratedKwp = 3.0 + (index % 8) * 0.2;
            assets.add(new PvPanel(id, ratedKwp));
        }
        if (hasHeatPump(index)) {
            assets.add(new HeatPump(id));
        }
        if (hasHomeEvCharger(index)) {
            assets.add(new HomeEvCharger(id, index));
        }

        return new House(id, index, assets);
    }

    public static boolean hasPv(int index) {
        return index % 3 != 0;
    }

    public static boolean hasHeatPump(int index) {
        return index % 2 == 0;
    }

    public static boolean hasHomeEvCharger(int index) {
        return index % 5 < 2;
    }
}
