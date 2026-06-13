package com.utils.iot.energy.domain;

/**
 * The kinds of energy assets present in the neighbourhood. Each type maps to a
 * cumulative {@link CumulativeMeter} so energy can be reported per category.
 */
public enum AssetType {
    BASE_HOUSEHOLD("Base household load", true),
    PV("PV generation", false),
    HEAT_PUMP("Heat pumps", true),
    HOME_EV_CHARGER("Home EV chargers", true),
    PUBLIC_EV_CHARGER("Public EV chargers", true);

    private final String label;
    private final boolean load;

    AssetType(String label, boolean load) {
        this.label = label;
        this.load = load;
    }

    public String label() {
        return label;
    }

    /** True for consuming assets, false for generating assets (PV). */
    public boolean isLoad() {
        return load;
    }
}
