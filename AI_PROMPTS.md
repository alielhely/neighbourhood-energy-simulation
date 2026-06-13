# AI Prompts

This document records how AI assistance (Claude, via Claude Code) was used while
building this project, in the interest of transparency.

## How AI was used

AI was used as a pair-programming assistant across the full lifecycle, in
**stages** rather than a single shot:

1. **Requirement analysis** — restating the brief and pinning down exact numbers
   and ambiguities.
2. **Architecture planning** — package boundaries, layering, and the core
   abstraction.
3. **Implementation support** — domain model, simulation engine, service, web.
4. **Testing** — choosing the behaviours to pin and writing JUnit tests.
5. **Documentation** — README, architecture, traceability, and this log.
6. **Final review** — re-reading every file for correctness and consistency.

All generated code was reviewed by the author, compiled, unit-tested
(`./mvnw test`), and exercised against a running instance before being accepted.

> **On the prompts below:** the staged prompts in the next section are
> **representative** of the AI-assisted workflow — they document the intent of
> each stage and are **not** claimed to be exact, verbatim chat logs. The single
> exception is the **consolidated Claude Code implementation prompt** at the end,
> which **was used directly** to drive the build and is reproduced as given.

## Staged prompts (representative)

### 1. Requirement analysis prompt
> Read this neighbourhood energy simulation brief and restate it as a precise
> checklist. Call out the fixed numbers (how many houses, how many public
> chargers, the step size, the history window) and flag anything ambiguous —
> e.g. whether "cumulative per asset or meter" means per device or per category.

### 2. Architecture design prompt
> Propose a clean Spring Boot structure for this simulation using packages
> `com.utils.iot.energy.{domain,simulation,service,web}`. Keep the domain and
> simulation framework-free so they can be unit-tested without a Spring context.
> Decide where the scheduling, locking, and DTO assembly belong, and keep the
> dependency direction one-way.

### 3. Domain modeling prompt
> Design the domain model. Introduce a single `EnergyAsset` abstraction with a
> deterministic `read(weather, time)` returning consumption and generation.
> Model base household load, PV, heat pump, home EV charger, and public EV
> charger as stateless implementations, plus `House`, `Neighbourhood`, and a
> mutable per-category `CumulativeMeter`.

### 4. Simulation rules and energy accounting prompt
> Implement the 15-minute clock and a deterministic weather/season model where
> season sets day length and temperature, cloudiness attenuates irradiance, PV
> scales with irradiance, and heat-pump demand rises as temperature drops.
> In the engine, convert power to energy with `kWh = kW × stepHours`, keep a
> rolling 24-hour (96-sample) history, and track aggregate consumption,
> generation, and net grid load. Make the configuration fully deterministic.

### 5. UI and visualization prompt
> Build a lightweight Thymeleaf + vanilla-JS dashboard that polls
> `/api/simulation/state` once per second. Show simulated date/time, season,
> temperature, cloudiness, irradiance, current consumption/generation/net grid
> load, a Chart.js line chart of the last 24 simulated hours, and a cumulative
> kWh-per-meter table. Add start/pause/reset controls and a running indicator.

### 6. Testing prompt
> Write JUnit 5 tests that pin the important behaviours: clock progression and
> 15-minute steps, exactly 30 houses and 6 public chargers with the fixed
> distribution, energy accounting (kW→kWh by step duration), reset clearing
> clock/history/meters, and the 24-hour history cap. Prefer plain unit tests over
> Spring-context tests where possible.

### 7. Documentation prompt
> Write a README (overview, how to run, requirement map, API, assumptions), an
> ARCHITECTURE document (component diagram, package responsibilities, design
> decisions and trade-offs), and a requirements traceability matrix mapping each
> requirement to concrete evidence and test coverage.

### 8. Final review prompt
> Re-read every file. Check package boundaries, naming, the single
> energy-accounting rule, determinism of the configuration and weather, the
> history cap, and that the UI shows every requested field. Run the tests and
> confirm they pass.

### 9. Consolidated Claude Code implementation prompt (used directly)

This is the actual consolidated prompt given to Claude Code to drive the build:

> Work only inside this repository. Do not modify files outside this project.
> Do not delete files. Do not run destructive commands. Do not add database,
> Kafka, Spring Security, Docker, cloud setup, or external APIs.
>
> The assignment purpose is to model electricity demand and generation over time.
> Build a Spring Boot 3.5.15, Java 17, Maven application for a Neighbourhood
> Energy Simulation. Backend-focused with a clean domain model and lightweight
> Thymeleaf plus JavaScript UI.
>
> Requirements: exactly 30 houses; every house has base household consumption;
> some houses have PV panels; some have heat pumps; some have home EV chargers;
> exactly 6 public EV chargers; deterministic configuration with fixed
> distribution; a simulation clock with 15-minute steps; a weather and season
> model; weather and season must influence PV production; temperature must
> influence heat-pump consumption; track cumulative kWh per asset or meter since
> start; track neighbourhood aggregate consumption, generation, and net grid
> load; keep the last 24 simulated hours of history.
>
> Packages: `com.utils.iot.energy.{domain,simulation,service,web}`. APIs:
> `GET /api/simulation/state`, `POST /api/simulation/start`,
> `POST /api/simulation/pause`, `POST /api/simulation/reset`. A simple UI at `/`
> using Thymeleaf, JavaScript, and Chart.js showing current simulated date/time,
> season, temperature, cloudiness, irradiance factor, current consumption (kW),
> current generation (kW), net grid load (kW), a chart for the last 24 simulated
> hours, and cumulative energy per asset or meter.
>
> Documentation: README.md, ARCHITECTURE.md, AI_PROMPTS.md. JUnit tests for:
> simulation clock progression; deterministic neighbourhood size (exactly 30
> houses and 6 public chargers); energy accounting (converting kW to kWh using
> step duration); reset behaviour. Keep the implementation simple, readable,
> testable, and realistic for a 4-hour technical assignment. Before coding,
> briefly explain the planned file structure, then implement it.

### 10. Timed event — neighbourhood battery prompt (used directly)

A later timed event extended the finished application with a peak-shaving
battery. This is the actual follow-up prompt given to Claude Code:

> First verify that the repository is clean and up to date with origin/main. Then
> update the existing project for the timed event only. Do not rewrite the whole
> application.
>
> New timed event requirement: add a neighbourhood battery that can charge and
> discharge to reduce peak load. Implement a battery model (capacity kWh, max
> charge power kW, max discharge power kW, current state of charge kWh, state of
> charge percentage, optional round-trip efficiency); a deterministic control
> strategy (discharge when net load is above a peak threshold, charge when PV
> creates surplus or net load is low, never exceed capacity, never discharge
> below zero, never exceed max charge or discharge power); simulation impact
> (track net load before and after the battery, battery power kW, state of charge
> over time, and the peak-shaving effect); UI (show state of charge, battery
> power, net load before and after the battery in the chart, and simple peak
> shaving metrics such as max load before and after); documentation updates
> (README, ARCHITECTURE, REQUIREMENTS_TRACEABILITY, AI_PROMPTS); and tests
> (battery never exceeds capacity, never goes below zero, reduces peak load,
> reset restores battery state). Do not add database, Kafka, Docker, cloud,
> Spring Security, or external APIs. Keep the implementation small and focused.
> Then run `./mvnw test`, commit with "Add neighbourhood battery peak shaving",
> and push to origin/main.

The battery was implemented as a single new `domain/Battery.java` plus targeted
additions to the engine, service, DTOs, UI, and tests — no rewrite of the
existing application. The peak threshold was tuned (above the sustained overnight
load) after observing that a low threshold drained the battery before the daily
peak; this was verified live (peak ~110 kW → 75 kW).

## Verification performed

- `./mvnw test` — 16 tests green (4 clock, 5 factory, 4 accounting, 2 reset, 1
  context-load).
- Ran the app and exercised every endpoint: confirmed winter-midnight behaviour
  (sub-zero temperature, zero irradiance and generation, heat-pump-dominated
  load), midday PV generation (irradiance ≈ 0.66, generation ≈ 48 kW), and that
  `pause`/`reset` behave correctly (clock, history and meters cleared).

## Human review

Every file was read and reviewed for correctness, package boundaries, naming, and
adherence to the specification. The energy-accounting rule, the deterministic
configuration, and the history cap were independently checked against the tests.
See [`REQUIREMENTS_TRACEABILITY.md`](REQUIREMENTS_TRACEABILITY.md) for the full
requirement-to-evidence mapping.
