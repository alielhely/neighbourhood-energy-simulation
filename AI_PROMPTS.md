# AI Prompts

This document records how AI assistance (Claude) was used while building this
project, in the interest of transparency.

## How AI was used

AI was used as a pair-programming assistant to scaffold the domain model, the
simulation engine, the web layer, the UI, the tests, and this documentation,
under a single detailed specification. All generated code was reviewed, compiled,
unit-tested, and exercised against a running instance before being accepted.

## The primary prompt

The build was driven by one specification (paraphrased):

> Build a Spring Boot 3.5.15, Java 17, Maven application for a Neighbourhood
> Energy Simulation. Backend-focused with a clean domain model and a lightweight
> Thymeleaf + JavaScript UI. Requirements: exactly 30 houses; base household
> consumption for every house; some houses with PV, heat pumps and home EV
> chargers; exactly 6 public EV chargers; deterministic fixed distribution; a
> 15-minute simulation clock; a weather and season model that influences PV;
> temperature that influences heat-pump consumption; cumulative kWh per
> asset/meter; neighbourhood aggregate consumption, generation and net grid load;
> last 24 simulated hours of history. Packages `com.utils.iot.energy.{domain,
> simulation,service,web}`. APIs `GET /state`, `POST /start|/pause|/reset`. A
> Chart.js UI showing time, season, temperature, cloudiness, irradiance,
> consumption, generation, net load, a 24h chart, and cumulative energy. Plus
> README, ARCHITECTURE, AI_PROMPTS docs and JUnit tests for clock progression,
> neighbourhood size, energy accounting, and reset.

## Follow-up prompts / decisions

Notable design choices made (and confirmed) during the build:

- **Deterministic distribution** expressed as index modulo rules
  (`%3`, `%2`, `%5`) yielding 20 PV / 15 heat-pump / 12 home-EV houses — chosen so
  the exact counts are easy to assert in tests.
- **Weather as a pure function of time** (no RNG) so the simulation is fully
  reproducible; season → day length and cloudiness → irradiance attenuation.
- **Cumulative energy per category meter (5)** rather than per individual asset,
  to keep the UI legible while still satisfying "per asset or meter".
- **Fast-forward clock** (one 15-minute step per real second via `@Scheduled`)
  so the 24-hour chart fills quickly in a demo.
- **Single-lock concurrency** in `SimulationService` between the scheduler tick
  and request threads.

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
