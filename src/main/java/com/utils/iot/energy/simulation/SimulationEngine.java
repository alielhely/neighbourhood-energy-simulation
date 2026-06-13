package com.utils.iot.energy.simulation;

import com.utils.iot.energy.domain.AssetReading;
import com.utils.iot.energy.domain.AssetType;
import com.utils.iot.energy.domain.Battery;
import com.utils.iot.energy.domain.CumulativeMeter;
import com.utils.iot.energy.domain.EnergyAsset;
import com.utils.iot.energy.domain.Neighbourhood;
import com.utils.iot.energy.domain.WeatherSnapshot;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The heart of the simulation. Owns the clock, the (immutable) neighbourhood,
 * the per-type cumulative meters, the shared {@link Battery} and the rolling
 * history window. It is not thread-safe on its own; callers (the service)
 * serialise access.
 *
 * <p>On each {@link #step()} the engine reads every asset at the current
 * simulated instant, aggregates power, converts that power to energy over the
 * step duration (kWh = kW × hours), lets the battery shave the peak, records a
 * history sample, and advances the clock.
 */
public class SimulationEngine {

    /** 24 hours of 15-minute samples. */
    public static final int HISTORY_LIMIT = 24 * 60 / SimulationClock.STEP_MINUTES; // 96

    private final WeatherModel weatherModel;
    private final Neighbourhood neighbourhood;
    private final Battery battery;
    private final SimulationClock clock;
    private final Map<AssetType, CumulativeMeter> meters = new EnumMap<>(AssetType.class);
    private final Deque<StepSnapshot> history = new ArrayDeque<>();

    private double totalConsumptionKwh;
    private double totalGenerationKwh;
    private double maxNetLoadBeforeBatteryKw;
    private double maxNetLoadAfterBatteryKw;
    private double lastBatteryPowerKw;

    public SimulationEngine(LocalDateTime start, WeatherModel weatherModel, Neighbourhood neighbourhood) {
        this(start, weatherModel, neighbourhood, Battery.neighbourhoodDefault());
    }

    public SimulationEngine(LocalDateTime start, WeatherModel weatherModel,
                            Neighbourhood neighbourhood, Battery battery) {
        this.weatherModel = weatherModel;
        this.neighbourhood = neighbourhood;
        this.battery = battery;
        this.clock = new SimulationClock(start);
        for (AssetType type : AssetType.values()) {
            meters.put(type, new CumulativeMeter(type));
        }
    }

    /**
     * Advance the simulation by one step: sample all assets at the current
     * instant, accumulate energy, apply the battery, record history, then move
     * the clock forward.
     */
    public void step() {
        LocalDateTime time = clock.now();
        WeatherSnapshot weather = weatherModel.at(time);

        Map<AssetType, Double> powerByType = new EnumMap<>(AssetType.class);
        double consumptionKw = 0;
        double generationKw = 0;

        for (EnergyAsset asset : (Iterable<EnergyAsset>) neighbourhood.allAssets()::iterator) {
            AssetReading reading = asset.read(weather, time);
            consumptionKw += reading.consumptionKw();
            generationKw += reading.generationKw();
            powerByType.merge(asset.type(), reading.throughputKw(), Double::sum);
        }

        // kWh = kW × step duration in hours.
        powerByType.forEach((type, powerKw) ->
                meters.get(type).accumulate(powerKw, SimulationClock.STEP_HOURS));
        totalConsumptionKwh += consumptionKw * SimulationClock.STEP_HOURS;
        totalGenerationKwh += generationKw * SimulationClock.STEP_HOURS;

        // Battery peak shaving: net after = net before − battery power (+ discharge, − charge).
        double netBeforeKw = consumptionKw - generationKw;
        double batteryPowerKw = battery.applyStep(netBeforeKw, SimulationClock.STEP_HOURS);
        double netAfterKw = netBeforeKw - batteryPowerKw;

        lastBatteryPowerKw = batteryPowerKw;
        maxNetLoadBeforeBatteryKw = Math.max(maxNetLoadBeforeBatteryKw, netBeforeKw);
        maxNetLoadAfterBatteryKw = Math.max(maxNetLoadAfterBatteryKw, netAfterKw);

        history.addLast(new StepSnapshot(
                time, consumptionKw, generationKw,
                netBeforeKw, netAfterKw, batteryPowerKw, battery.socKwh()));
        while (history.size() > HISTORY_LIMIT) {
            history.removeFirst();
        }

        clock.advance();
    }

    /**
     * Read the instantaneous neighbourhood state at the current clock time
     * without mutating anything. Used to render "now" in the UI.
     */
    public CurrentSample sampleNow() {
        LocalDateTime time = clock.now();
        WeatherSnapshot weather = weatherModel.at(time);
        double consumptionKw = 0;
        double generationKw = 0;
        for (EnergyAsset asset : (Iterable<EnergyAsset>) neighbourhood.allAssets()::iterator) {
            AssetReading reading = asset.read(weather, time);
            consumptionKw += reading.consumptionKw();
            generationKw += reading.generationKw();
        }
        return new CurrentSample(time, weather, consumptionKw, generationKw);
    }

    /** Clear all accumulated state and return the clock and battery to their start. */
    public void reset() {
        clock.reset();
        history.clear();
        meters.values().forEach(CumulativeMeter::reset);
        battery.reset();
        totalConsumptionKwh = 0;
        totalGenerationKwh = 0;
        maxNetLoadBeforeBatteryKw = 0;
        maxNetLoadAfterBatteryKw = 0;
        lastBatteryPowerKw = 0;
    }

    public SimulationClock clock() {
        return clock;
    }

    public Neighbourhood neighbourhood() {
        return neighbourhood;
    }

    public Battery battery() {
        return battery;
    }

    public List<CumulativeMeter> meters() {
        return new ArrayList<>(meters.values());
    }

    public List<StepSnapshot> history() {
        return new ArrayList<>(history);
    }

    public double totalConsumptionKwh() {
        return totalConsumptionKwh;
    }

    public double totalGenerationKwh() {
        return totalGenerationKwh;
    }

    public double maxNetLoadBeforeBatteryKw() {
        return maxNetLoadBeforeBatteryKw;
    }

    public double maxNetLoadAfterBatteryKw() {
        return maxNetLoadAfterBatteryKw;
    }

    public double lastBatteryPowerKw() {
        return lastBatteryPowerKw;
    }

    /** Immutable snapshot of the instantaneous state used for display. */
    public record CurrentSample(
            LocalDateTime time,
            WeatherSnapshot weather,
            double consumptionKw,
            double generationKw
    ) {
        public double netGridLoadKw() {
            return consumptionKw - generationKw;
        }
    }
}
