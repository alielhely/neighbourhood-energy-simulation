package com.utils.iot.energy.service;

import com.utils.iot.energy.domain.Battery;
import com.utils.iot.energy.domain.CumulativeMeter;
import com.utils.iot.energy.simulation.NeighbourhoodFactory;
import com.utils.iot.energy.simulation.SimulationClock;
import com.utils.iot.energy.simulation.SimulationEngine;
import com.utils.iot.energy.simulation.StepSnapshot;
import com.utils.iot.energy.simulation.WeatherModel;
import com.utils.iot.energy.web.dto.BatteryDto;
import com.utils.iot.energy.web.dto.HistoryPointDto;
import com.utils.iot.energy.web.dto.MeterDto;
import com.utils.iot.energy.web.dto.SimulationStateDto;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Application-facing simulation orchestrator. Holds a single {@link
 * SimulationEngine}, drives it from a scheduled tick while running, and exposes
 * start / pause / reset / state operations. All engine access is serialised
 * through one lock so the scheduler thread and request threads cannot interleave.
 *
 * <p>Time mapping: the scheduler fires once per real second and, while running,
 * advances the simulation by one 15-minute step. The 24-hour history window
 * therefore fills in about 96 real seconds.
 */
@Service
public class SimulationService {

    /** Deterministic, reproducible start instant (winter midnight). */
    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 1, 0, 0);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final Object lock = new Object();
    private final SimulationEngine engine;
    private volatile boolean running = false;

    public SimulationService() {
        this.engine = new SimulationEngine(START, new WeatherModel(), new NeighbourhoodFactory().create());
    }

    /** Advance the simulation once per real second while running. */
    @Scheduled(fixedRate = 1000)
    public void tick() {
        synchronized (lock) {
            if (running) {
                engine.step();
            }
        }
    }

    public void start() {
        running = true;
    }

    public void pause() {
        running = false;
    }

    public void reset() {
        synchronized (lock) {
            running = false;
            engine.reset();
        }
    }

    public SimulationStateDto getState() {
        synchronized (lock) {
            SimulationEngine.CurrentSample now = engine.sampleNow();

            List<MeterDto> meters = engine.meters().stream()
                    .map(this::toMeterDto)
                    .toList();

            List<HistoryPointDto> history = engine.history().stream()
                    .map(this::toHistoryDto)
                    .toList();

            double netGridKwh = engine.totalConsumptionKwh() - engine.totalGenerationKwh();
            double maxBefore = round(engine.maxNetLoadBeforeBatteryKw());
            double maxAfter = round(engine.maxNetLoadAfterBatteryKw());

            return new SimulationStateDto(
                    running,
                    now.time().format(TIME_FORMAT),
                    now.weather().season().name(),
                    now.weather().temperatureC(),
                    now.weather().cloudiness(),
                    now.weather().irradianceFactor(),
                    round(now.consumptionKw()),
                    round(now.generationKw()),
                    round(now.netGridLoadKw()),
                    SimulationClock.STEP_MINUTES,
                    engine.neighbourhood().houseCount(),
                    engine.neighbourhood().publicChargerCount(),
                    round(engine.totalConsumptionKwh()),
                    round(engine.totalGenerationKwh()),
                    round(netGridKwh),
                    toBatteryDto(),
                    maxBefore,
                    maxAfter,
                    round(maxBefore - maxAfter),
                    meters,
                    history);
        }
    }

    private BatteryDto toBatteryDto() {
        Battery b = engine.battery();
        return new BatteryDto(
                round(b.capacityKwh()),
                round(b.socKwh()),
                round(b.socPercent()),
                round(engine.lastBatteryPowerKw()),
                round(b.maxChargeKw()),
                round(b.maxDischargeKw()));
    }

    private MeterDto toMeterDto(CumulativeMeter meter) {
        return new MeterDto(meter.label(), round(meter.cumulativeKwh()), !meter.type().isLoad());
    }

    private HistoryPointDto toHistoryDto(StepSnapshot s) {
        return new HistoryPointDto(
                s.time().format(TIME_FORMAT),
                round(s.consumptionKw()),
                round(s.generationKw()),
                round(s.netLoadBeforeBatteryKw()),
                round(s.netLoadAfterBatteryKw()),
                round(s.batteryPowerKw()),
                round(s.batterySocKwh()));
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
