# Neighbourhood Energy Simulation

A Spring Boot application that models electricity **demand and generation over
time** for a small residential neighbourhood. A deterministic simulation clock
advances in 15-minute steps; a weather and season model drives PV generation and
heat-pump demand; the engine tracks cumulative energy per meter and the rolling
last-24-hour history, all surfaced through a small REST API and a live
Thymeleaf + Chart.js dashboard.

- **Java:** 17 (language level) · **Spring Boot:** 3.5.15 · **Build:** Maven

---

## Running

```bash
./mvnw spring-boot:run
```

Then open <http://localhost:8080/>.

Press **Start** to run the clock, **Pause** to freeze it, **Reset** to return to
the start instant and clear all history and meters.

> Time mapping: the scheduler fires once per real second and advances the
> simulation by one 15-minute step while running. The 24-hour history window
> therefore fills in about 96 real seconds.

### Tests

```bash
./mvnw test
```

---

## What is modelled

| # | Requirement | Where |
|---|-------------|-------|
| 1 | Exactly 30 houses | `NeighbourhoodFactory.HOUSE_COUNT` |
| 2 | Every house has base household consumption | `BaseHousehold` (added to every house) |
| 3 | Some houses have PV panels | `PvPanel`, `hasPv()` → 20 houses |
| 4 | Some houses have heat pumps | `HeatPump`, `hasHeatPump()` → 15 houses |
| 5 | Some houses have home EV chargers | `HomeEvCharger`, `hasHomeEvCharger()` → 12 houses |
| 6 | Exactly 6 public EV chargers | `NeighbourhoodFactory.PUBLIC_CHARGER_COUNT` |
| 7 | Deterministic configuration, fixed distribution | `NeighbourhoodFactory` (index-based, no randomness) |
| 8 | 15-minute simulation steps | `SimulationClock.STEP_MINUTES` |
| 9 | Weather and season model | `WeatherModel`, `Season` |
| 10 | Weather/season influence PV | `PvPanel` × `irradianceFactor` (day length + cloud) |
| 11 | Temperature influences heat pumps | `HeatPump` (consumption rises as temperature falls) |
| 12 | Cumulative kWh per meter since start | `CumulativeMeter` (one per asset type) |
| 13 | Aggregate consumption / generation / net | `SimulationEngine`, `StepSnapshot` |
| 14 | Keep last 24 simulated hours | `SimulationEngine.HISTORY_LIMIT` = 96 samples |

### The deterministic configuration

Houses are indexed `0..29`. The make-up is a pure function of the index, so every
run produces an identical estate:

- **Base load:** all 30 houses.
- **PV panel:** `index % 3 != 0` → **20** houses.
- **Heat pump:** `index % 2 == 0` → **15** houses.
- **Home EV charger:** `index % 5 < 2` → **12** houses.
- **Public EV chargers:** **6** shared posts.

### Weather model (deterministic, no randomness)

- **Season** from the simulated month (northern hemisphere).
- **Temperature** = seasonal mean + diurnal swing (coldest ~03:00, warmest ~15:00).
- **Cloudiness** = season-biased smooth pseudo-pattern in `[0, 1]`.
- **Irradiance factor** in `[0, 1]` from a seasonal day-length / sun-elevation
  curve, attenuated by cloud cover. Zero before sunrise and after sunset.

PV generation = `ratedKwp × irradianceFactor`. Heat-pump electrical demand rises
`0.18 kW` per °C below an 18 °C set point, capped at 3 kW.

---

## REST API

| Method | Path | Description |
|--------|------|-------------|
| `GET`  | `/api/simulation/state` | Current state: clock, weather, instantaneous power, meters, 24h history |
| `POST` | `/api/simulation/start` | Begin/resume advancing the clock |
| `POST` | `/api/simulation/pause` | Freeze the clock |
| `POST` | `/api/simulation/reset` | Reset clock, history and meters to the start instant |

All four return the full `SimulationStateDto`. Example (truncated):

```json
{
  "running": true,
  "simTime": "2026-01-01T12:30",
  "season": "WINTER",
  "temperatureC": 1.43,
  "cloudiness": 0.5,
  "irradianceFactor": 0.658,
  "consumptionKw": 76.44,
  "generationKw": 48.43,
  "netGridLoadKw": 28.01,
  "stepMinutes": 15,
  "houseCount": 30,
  "publicChargerCount": 6,
  "totalConsumptionKwh": 612.3,
  "totalGenerationKwh": 121.7,
  "netGridKwh": 490.6,
  "meters": [ { "label": "Heat pumps", "cumulativeKwh": 318.0, "generation": false } ],
  "history": [ { "time": "2026-01-01T12:15", "consumptionKw": 75.1, "generationKw": 46.0, "netGridLoadKw": 29.1 } ]
}
```

## UI

The dashboard at `/` shows the simulated date/time, season, temperature,
cloudiness, irradiance factor, current consumption / generation / net grid load
(kW), a Chart.js line chart of the last 24 simulated hours, and the cumulative
kWh per meter. It polls `GET /api/simulation/state` once per second.

---

## Notes & assumptions

- **In-memory only.** No database, messaging, or external services — state lives
  in a single `SimulationEngine` and is reset on restart.
- **Chart.js** is loaded from a CDN in `index.html`; an internet connection is
  needed for the chart to render (the API and data work offline regardless).
- **Cumulative energy is tracked per asset *category* (meter).** Five meters —
  base load, PV, heat pumps, home EV, public EV — satisfy "per asset or meter"
  while keeping the UI legible. Per-asset accumulation would be a drop-in change
  to `SimulationEngine`.
- Built and tested with a JDK newer than 17 compiling to Java 17 bytecode; the
  Maven toolchain pins the language level via `<java.version>17</java.version>`.

See [ARCHITECTURE.md](ARCHITECTURE.md) for design detail,
[REQUIREMENTS_TRACEABILITY.md](REQUIREMENTS_TRACEABILITY.md) for the
requirement-to-evidence mapping, and [AI_PROMPTS.md](AI_PROMPTS.md) for how AI
assistance was used.
