# Architecture

## Overview

The application is a single in-memory simulation with a thin web layer. A
scheduled tick advances a deterministic clock; on each step the engine samples
every asset against the current weather, aggregates power, converts power to
energy, and records history. The web layer only reads the resulting state and
relays control commands.

```
┌──────────────┐   poll /state (1s)   ┌─────────────────────┐
│  Browser UI  │ ───────────────────▶ │  SimulationController│  REST
│ Thymeleaf +  │ ◀─────────────────── │  HomeController       │
│  Chart.js    │   SimulationStateDto └──────────┬──────────┘
└──────────────┘                                  │
                                                  ▼
                                       ┌─────────────────────┐
                          @Scheduled   │  SimulationService   │  start/pause/
                          tick (1s) ──▶│  (lock, running flag)│  reset/getState
                                       └──────────┬──────────┘
                                                  ▼
                                       ┌─────────────────────┐
                                       │  SimulationEngine    │  clock, meters,
                                       │                      │  history, totals
                                       └──────────┬──────────┘
                                  ┌───────────────┼────────────────┐
                                  ▼               ▼                ▼
                          SimulationClock   WeatherModel      Neighbourhood
                                                              (30 houses + 6
                                                               public chargers)
```

## Packages

| Package | Responsibility |
|---------|----------------|
| `domain` | Pure model: assets, readings, weather, meters, neighbourhood. No Spring. |
| `simulation` | Mechanics: clock, weather generator, factory, engine, history record. No Spring. |
| `service` | `SimulationService` — Spring bean, scheduling, locking, DTO assembly. |
| `web` | Controllers and DTOs — the HTTP boundary. |

The dependency direction is strictly `web → service → simulation → domain`. The
two inner packages are framework-free and unit-testable without a Spring context
(see the four `simulation` test classes).

## Domain model

`EnergyAsset` is the central abstraction:

```java
interface EnergyAsset {
    String id();
    AssetType type();
    AssetReading read(WeatherSnapshot weather, LocalDateTime time);
}
```

Every implementation is **stateless and deterministic** — a reading depends only
on fixed configuration, the weather, and the time. This is what makes the whole
simulation reproducible and the assets trivially testable.

- `BaseHousehold` — residential daily load profile (morning + evening peaks).
- `PvPanel` — `ratedKwp × irradianceFactor` (generation).
- `HeatPump` — demand rises as temperature falls below the set point (capped).
- `HomeEvCharger` — intermittent evening charging, schedule keyed to house index.
- `PublicEvCharger` — hourly utilisation profile with a per-post phase offset.

`AssetReading(consumptionKw, generationKw)` carries both directions so heterogeneous
assets can be summed uniformly; each asset is purely one or the other.

`House` and `Neighbourhood` are immutable records. `Neighbourhood.allAssets()`
flattens houses + public chargers into one stream the engine iterates.

`CumulativeMeter` is one deliberately **mutable** domain object — a long-lived
register accumulating `kWh = kW × stepHours` for one asset category.

`Battery` is the other mutable domain object — a single neighbourhood-scale
battery for peak shaving. Its state of charge evolves over the run, but its
control law (`applyStep`) is a pure, deterministic function of the net load and
the step duration. Power is signed (+ discharge, − charge); it discharges above a
peak threshold, charges in the trough / on PV surplus, and clamps to capacity,
zero, and the max charge/discharge power. See "Battery control" below.

## Simulation mechanics

**`SimulationClock`** — fixed 15-minute steps from a fixed start instant
(`2026-01-01T00:00`). Independent of real time: one `advance()` is one step.

**`WeatherModel`** — a pure function `LocalDateTime → WeatherSnapshot`. Season
from month; temperature as seasonal mean + diurnal cosine; cloudiness as a
season-biased smooth pseudo-pattern (sum of two sines, no RNG); irradiance from a
seasonal day-length sun-elevation half-sine, attenuated by cloud. Determinism is
intentional — replaying a time replays the weather.

**`SimulationEngine`** — owns the clock, neighbourhood, per-type meters, the
rolling history deque, and grand totals. `step()`:

1. read every asset at `clock.now()` against the current weather;
2. sum consumption and generation, and accumulate power per asset type;
3. convert to energy (`× STEP_HOURS = 0.25`) into meters and totals;
4. compute net load before the battery, apply the battery, and derive net load
   after the battery (`netAfter = netBefore − batteryPower`), updating the peak
   maxima;
5. append a `StepSnapshot` (before/after net, battery power, SoC), trimming the
   deque to `HISTORY_LIMIT = 96`;
6. `clock.advance()`.

`sampleNow()` computes the instantaneous "now" for display **without** mutating
state, so the dashboard's current readings always match the clock.

## Battery control

The `Battery` shaves peak grid load with a deterministic threshold strategy,
applied once per step against the net load (`consumption − generation`):

- **net > peak threshold** → discharge `min(maxDischarge, net − threshold)`,
  limited by the energy available (`soc / stepHours`); shave toward the threshold.
- **net < charge threshold** (low load or PV surplus) → charge
  `min(maxCharge, threshold − net)`, limited by remaining capacity headroom.
- **otherwise** → idle, reserving charge for the genuine morning/evening peaks.

State of charge is updated by `soc ± power × stepHours` (round-trip losses applied
on charging) and clamped to `[0, capacity]`. The peak threshold is set above the
sustained overnight load so the battery is not drained before the daily peak.
The engine records net-before, net-after, battery power and SoC each step, and
keeps running maxima of net-before and net-after to expose the peak-shaving
effect. With the neighbourhood defaults a winter day's peak drops from ~110 kW to
the 75 kW threshold.

## Energy accounting

The single accounting rule is `energy(kWh) = power(kW) × duration(h)` with
`duration = 15 / 60 = 0.25 h`. It lives in exactly one place — `CumulativeMeter.accumulate`
— and the engine totals mirror it. `EnergyAccountingTest` pins both the meter
arithmetic and the engine-level invariant (sum of load meters == consumption total).

## Concurrency

Two threads touch the engine: the Spring scheduler (`tick`) and request threads
(`getState`, `reset`). `SimulationService` serialises all of them on a single
private lock, so a step never interleaves with a read or a reset. `running` is a
`volatile` flag flipped by `start`/`pause`. The engine itself is intentionally
not thread-safe — keeping synchronisation in one class is simpler to reason about.

## Design decisions & trade-offs

- **Determinism over realism.** Weather and asset behaviour are reproducible
  functions rather than stochastic processes. This makes the system testable and
  demonstrable; richer stochastic weather would slot in behind `WeatherModel`.
- **Per-category meters (5), not per-asset (~126).** Satisfies "per asset or
  meter", keeps the UI readable, and keeps the DTO small. Per-asset metering is a
  localised change to the engine's accumulation map.
- **Fast-forward clock (1 step / real second).** Lets the 24-hour chart fill in
  ~96 seconds for a live demo. The mapping is one line in `SimulationService`.
- **Stateless assets, mutable meters.** Pushes all accumulation to the edges
  (meters/engine) and keeps the physics pure.
- **Deterministic threshold battery.** A simple, explainable peak-shaving control
  (no optimisation or forecasting) keeps behaviour reproducible and testable; a
  smarter scheduler could replace `Battery.applyStep` behind the same method.
- **No persistence.** Scope-appropriate for the exercise; the engine is the
  single source of truth and the natural seam for adding a repository later.

## Testing

| Test | Covers requirement |
|------|--------------------|
| `SimulationClockTest` | 15-minute progression, 96-step day, reset |
| `NeighbourhoodFactoryTest` | exactly 30 houses, 6 public chargers, fixed distribution |
| `EnergyAccountingTest` | kW→kWh by step duration; engine totals vs meters |
| `SimulationResetTest` | reset clears clock/history/meters and restores the battery; 24h history cap |
| `BatteryTest` | battery never exceeds capacity / goes below zero; respects max power; shaves peak load; reset restores state |
