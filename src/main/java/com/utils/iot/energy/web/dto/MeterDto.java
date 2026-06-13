package com.utils.iot.energy.web.dto;

/**
 * A cumulative energy meter as exposed to the UI.
 *
 * @param label         human-readable asset category
 * @param cumulativeKwh energy accumulated since simulation start
 * @param generation    true if this meter measures generation (PV) rather than load
 */
public record MeterDto(String label, double cumulativeKwh, boolean generation) {
}
