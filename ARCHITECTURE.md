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

`CumulativeMeter` is the one deliberately **mutable** domain object — a long-lived
register accumulating `kWh = kW × stepHours` for one asset category.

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
4. append a `StepSnapshot`, trimming the deque to `HISTORY_LIMIT = 96`;
5. `clock.advance()`.

`sampleNow()` computes the instantaneous "now" for display **without** mutating
state, so the dashboard's current readings always match the clock.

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
- **No persistence.** Scope-appropriate for the exercise; the engine is the
  single source of truth and the natural seam for adding a repository later.

## Testing

| Test | Covers requirement |
|------|--------------------|
| `SimulationClockTest` | 15-minute progression, 96-step day, reset |
| `NeighbourhoodFactoryTest` | exactly 30 houses, 6 public chargers, fixed distribution |
| `EnergyAccountingTest` | kW→kWh by step duration; engine totals vs meters |
| `SimulationResetTest` | reset clears clock/history/meters; 24h history cap |
