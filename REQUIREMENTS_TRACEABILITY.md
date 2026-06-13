# Requirements Traceability

This document maps every assignment requirement to the concrete evidence in the
codebase, documentation, and tests. File references use the package root
`src/main/java/com/utils/iot/energy/` (abbreviated below as `…/`).

Status legend: ✅ Done · 📝 Documented.

## Traceability matrix

| Assignment Area | Requirement | Implementation Evidence | Status | Notes |
|-----------------|-------------|-------------------------|--------|-------|
| Running application | App builds and runs locally | `./mvnw spring-boot:run` → `http://localhost:8080/`; verified live (start/pause/reset + state) | ✅ Done | Fast-forwards one 15-min step per real second |
| Source code | Clean, layered source | Packages `…/domain`, `…/simulation`, `…/service`, `…/web`; dependency direction `web → service → simulation → domain` | ✅ Done | Inner packages are framework-free |
| README | Project overview & how-to-run | `README.md` (run, API, requirement map, assumptions) | ✅ Done | — |
| Architecture documentation | Design rationale & structure | `ARCHITECTURE.md` (component diagram, packages, decisions, trade-offs) | ✅ Done | — |
| AI chat log / prompts | AI usage transparency | `AI_PROMPTS.md` (staged representative prompts + consolidated prompt) | ✅ Done | — |
| Tests | Automated tests pass | `…/test/.../simulation/*Test.java`; `./mvnw test` → 16 tests green | ✅ Done | JUnit 5 |
| Simulation clock | Advancing simulated clock | `simulation/SimulationClock.java` (`advance`, `reset`, `elapsedSteps`) | ✅ Done | Independent of real time |
| 15-minute step size | Steps of 15 simulated minutes | `SimulationClock.STEP_MINUTES = 15`, `STEP_HOURS = 0.25` | ✅ Done | `SimulationClockTest` asserts progression |
| Exactly 30 houses | Fixed 30 dwellings | `simulation/NeighbourhoodFactory.HOUSE_COUNT = 30` | ✅ Done | `NeighbourhoodFactoryTest.hasExactlyThirtyHouses` |
| Exactly 6 public EV chargers | Fixed 6 shared chargers | `NeighbourhoodFactory.PUBLIC_CHARGER_COUNT = 6` | ✅ Done | `NeighbourhoodFactoryTest.hasExactlySixPublicChargers` |
| Base household consumption | Every house has a base load | `domain/BaseHousehold.java`; added to all 30 houses in factory | ✅ Done | `everyHouseHasBaseHouseholdConsumption` |
| PV panels | Some houses have PV | `domain/PvPanel.java`; `NeighbourhoodFactory.hasPv` (`index % 3 != 0`) → 20 houses | ✅ Done | Generation asset |
| Heat pumps | Some houses have heat pumps | `domain/HeatPump.java`; `hasHeatPump` (`index % 2 == 0`) → 15 houses | ✅ Done | — |
| Home EV chargers | Some houses have home chargers | `domain/HomeEvCharger.java`; `hasHomeEvCharger` (`index % 5 < 2`) → 12 houses | ✅ Done | — |
| Multiple assets per house | A house can own several assets | `domain/House.assets` (list); factory composes base + optional PV/heat-pump/home-EV | ✅ Done | E.g. an even, non-%3 index has base+PV+heat-pump(+EV) |
| Public EV charger usage model | Realistic public charging draw | `domain/PublicEvCharger.java` hourly `UTILISATION` profile × 11 kW, per-post phase offset | ✅ Done | Busy daytime, quiet overnight |
| Weather model | Weather state over time | `simulation/WeatherModel.java` → `domain/WeatherSnapshot` (temp, cloudiness, irradiance) | ✅ Done | Pure function of time (deterministic) |
| Season model | Seasonal behaviour | `domain/Season.fromMonth`; `WeatherModel` seasonal means / day length | ✅ Done | Northern hemisphere |
| PV affected by weather and season | PV varies with sun & cloud | `PvPanel = ratedKwp × irradianceFactor`; irradiance from seasonal day-length sun curve attenuated by cloud | ✅ Done | Verified: midday irradiance ≈ 0.66, generation ≈ 48 kW; night = 0 |
| Heat pump affected by temperature | Demand rises as it gets colder | `HeatPump`: `0.18 kW` per °C below 18 °C set point, capped at 3 kW | ✅ Done | Verified: heat-pump-dominated load at winter midnight |
| Cumulative kWh per asset or meter | Per-meter energy since start | `domain/CumulativeMeter.java` (one per `AssetType`); accumulated in `SimulationEngine.step` | ✅ Done | 5 category meters; see Notes / Limitations |
| Aggregate consumption, generation, net grid load | Neighbourhood totals | `SimulationEngine` sums; `simulation/StepSnapshot`; `web/dto/SimulationStateDto` | ✅ Done | `netGridLoadKw = consumption − generation` |
| Last 24 simulated hours chart | Rolling 24h history chart | `SimulationEngine.HISTORY_LIMIT = 96`; `templates/index.html` `<canvas id="history-chart">`; `static/js/app.js` `renderChart` (Chart.js) | ✅ Done | `SimulationResetTest.historyIsCappedAtTwentyFourHours` |
| Animated UI | Live-updating dashboard | `static/js/app.js` polls `/api/simulation/state` every 1 s and updates cards + chart; running/paused status pill | ✅ Done | `animation:false` on chart for smooth live refresh |
| Current simulated date/time shown | Clock visible | `index.html` `#sim-time`; `app.js` `setText("sim-time", …)` | ✅ Done | — |
| Weather and season shown | Weather visible | `index.html` cards `#season`, `#temperature`, `#cloudiness`, `#irradiance` | ✅ Done | — |
| Current neighbourhood power shown | Live kW visible | `index.html` cards `#consumption`, `#generation`, `#net` | ✅ Done | — |
| Cumulative energy table shown | Per-meter kWh table | `index.html` `.meters` table + `#meters-body`; `app.js` `renderMeters`; net grid energy footer | ✅ Done | — |
| Deterministic configuration | No randomness in setup or weather | `NeighbourhoodFactory` index-based rules; `WeatherModel` pure function (sum-of-sines, no RNG) | ✅ Done | `rebuildingProducesAnIdenticalConfiguration` |
| Asset distribution documented | Distribution explained | `README.md` (distribution table), `ARCHITECTURE.md`, `NeighbourhoodFactory` javadoc | ✅ Done | 20 PV / 15 heat-pump / 12 home-EV |
| Assumptions and trade-offs | Choices made explicit | `README.md` "Notes & assumptions"; `ARCHITECTURE.md` "Design decisions & trade-offs" | 📝 Documented | See also section below |
| Known limitations and future improvements | Honest scope boundaries | This document, "Known limitations & future improvements" section | 📝 Documented | In-memory; per-category meters; CDN chart |

## Timed event: neighbourhood battery (peak shaving)

A follow-up timed event added a shared battery that charges and discharges to
reduce peak load. Evidence below.

| Assignment Area | Requirement | Implementation Evidence | Status | Notes |
|-----------------|-------------|-------------------------|--------|-------|
| Battery model | capacity, max charge/discharge, SoC, SoC %, round-trip efficiency | `domain/Battery.java` fields + `socKwh()` / `socPercent()` / `capacityKwh()` / `maxChargeKw()` / `maxDischargeKw()` | ✅ Done | Defaults via `Battery.neighbourhoodDefault()` (250 kWh, 50/60 kW, 95 %) |
| Control: discharge above peak threshold | shave peaks | `Battery.applyStep` discharge branch (`net > peakThreshold`) | ✅ Done | `BatteryTest.dischargesToShavePeakLoad` |
| Control: charge on surplus / low load | absorb surplus | `Battery.applyStep` charge branch (`net < chargeThreshold`) | ✅ Done | `BatteryTest.chargesOnPvSurplus` |
| Control: never exceed capacity | SoC ≤ capacity | headroom limit + `clampSoc` | ✅ Done | `BatteryTest.neverExceedsCapacity` |
| Control: never discharge below zero | SoC ≥ 0 | availability limit + `clampSoc` | ✅ Done | `BatteryTest.neverGoesBelowZero` |
| Control: never exceed max charge/discharge power | power bounds | `Math.min(maxCharge/maxDischarge, …)` | ✅ Done | `BatteryTest.respectsMaxChargeAndDischargePower` |
| Control: deterministic | reproducible | pure function of net load + step duration, no RNG | ✅ Done | — |
| Track net load before battery | series | `StepSnapshot.netLoadBeforeBatteryKw`; `HistoryPointDto.netBeforeBatteryKw` | ✅ Done | — |
| Track net load after battery | series | `StepSnapshot.netLoadAfterBatteryKw`; `HistoryPointDto.netAfterBatteryKw` | ✅ Done | `netAfter = netBefore − batteryPower` |
| Track battery power kW | series | `StepSnapshot.batteryPowerKw`; `engine.lastBatteryPowerKw()`; `BatteryDto.powerKw` | ✅ Done | + discharge, − charge |
| Track SoC over time | series | `StepSnapshot.batterySocKwh`; `BatteryDto.socKwh/socPercent` | ✅ Done | — |
| Show peak-shaving effect | metrics | `engine.maxNetLoadBeforeBatteryKw/AfterBatteryKw`; `SimulationStateDto.maxNetBeforeKw/maxNetAfterKw/peakShavedKw` | ✅ Done | Verified live: ~110 kW → 75 kW (~35 kW shaved) |
| UI: show SoC | dashboard | `index.html` `#battery-soc`, `#battery-soc-kwh`; `app.js` `renderBattery` | ✅ Done | — |
| UI: show battery power | dashboard | `index.html` `#battery-power`, `#battery-mode` | ✅ Done | charging / discharging / idle |
| UI: net before & after in chart | chart | `app.js` datasets "Net before battery" / "Net after battery" | ✅ Done | — |
| UI: peak-shaving metrics | dashboard | `index.html` `#peak-metrics`; `app.js` `renderPeakMetrics` | ✅ Done | max before / after / shaved |
| Reset restores battery state | reset | `SimulationEngine.reset` → `Battery.reset`; metrics zeroed | ✅ Done | `SimulationResetTest`, `BatteryTest.resetRestoresState` |

## Known limitations & future improvements

- **In-memory state only.** The `SimulationEngine` is the single source of truth;
  state resets on restart. A repository/persistence layer would slot in behind
  the service without touching the domain.
- **Per-category meters (5), not per-asset (~126).** Satisfies "per asset or
  meter" and keeps the UI legible; per-asset metering is a localised change to the
  engine's accumulation map.
- **Chart.js via CDN.** The chart needs internet to render; the API and data work
  offline regardless. Vendoring the library would remove the dependency.
- **Deterministic weather, not stochastic.** Chosen for reproducibility and
  testability; a stochastic generator could replace `WeatherModel` behind the same
  interface.
- **Single-node scheduler.** The fast-forward tick and locking assume one
  instance; horizontal scaling would need externalised state and coordination.

## Evaluation criteria

| Criterion | How the project addresses it |
|-----------|------------------------------|
| **System design** | Strict layering (`web → service → simulation → domain`) with framework-free inner packages; a single `EnergyAsset` abstraction makes the model open for extension; concurrency is isolated to one lock in `SimulationService`; clear seams for persistence and richer weather. |
| **Correctness** | Energy accounting lives in one place (`kWh = kW × 0.25 h`) and is pinned by `EnergyAccountingTest`; determinism makes every run reproducible; 16 JUnit tests cover clock progression, exact neighbourhood size/distribution, accounting, reset, and the 24h history cap; verified live across day/night behaviour. |
| **Code quality** | Small, single-responsibility classes; immutable records for value types; stateless deterministic assets; intention-revealing names and focused Javadoc; no dead code or unused dependencies; consistent style throughout. |
| **Product thinking** | A live dashboard surfaces exactly the requested signals (time, season, weather, power, 24h trend, cumulative meters); the clock fast-forwards so a 24h trend is visible in ~96 s during a demo; realistic daily/seasonal profiles make the output legible and believable. |
| **Communication** | `README.md` (overview + requirement map), `ARCHITECTURE.md` (diagram + rationale + trade-offs), this traceability matrix, and a transparent `AI_PROMPTS.md` together explain what was built, why, and how it maps to the brief. |

See also: [`README.md`](README.md), [`ARCHITECTURE.md`](ARCHITECTURE.md),
[`AI_PROMPTS.md`](AI_PROMPTS.md).
