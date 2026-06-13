package com.utils.iot.energy.domain;

import java.time.Month;

/**
 * Meteorological seasons for the northern hemisphere.
 * Derived deterministically from the simulated month.
 */
public enum Season {
    WINTER,
    SPRING,
    SUMMER,
    AUTUMN;

    public static Season fromMonth(Month month) {
        return switch (month) {
            case DECEMBER, JANUARY, FEBRUARY -> WINTER;
            case MARCH, APRIL, MAY -> SPRING;
            case JUNE, JULY, AUGUST -> SUMMER;
            case SEPTEMBER, OCTOBER, NOVEMBER -> AUTUMN;
        };
    }
}
