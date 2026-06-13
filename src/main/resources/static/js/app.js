"use strict";

// Polls the simulation API once per second and renders the dashboard.
// Chart.js draws the rolling 24-hour history (net load before vs after the
// battery); everything else is plain DOM.

const POLL_MS = 1000;
const COLORS = { load: "#f97316", gen: "#22c55e", net: "#38bdf8", batt: "#a855f7" };

let chart = null;

function buildChart() {
    const ctx = document.getElementById("history-chart").getContext("2d");
    chart = new Chart(ctx, {
        type: "line",
        data: {
            labels: [],
            datasets: [
                { label: "Consumption kW", data: [], borderColor: COLORS.load, backgroundColor: COLORS.load, tension: 0.25, pointRadius: 0, borderWidth: 1.5 },
                { label: "Generation kW", data: [], borderColor: COLORS.gen, backgroundColor: COLORS.gen, tension: 0.25, pointRadius: 0, borderWidth: 1.5 },
                { label: "Net before battery kW", data: [], borderColor: COLORS.net, backgroundColor: COLORS.net, borderDash: [5, 4], tension: 0.25, pointRadius: 0, borderWidth: 2 },
                { label: "Net after battery kW", data: [], borderColor: COLORS.batt, backgroundColor: COLORS.batt, tension: 0.25, pointRadius: 0, borderWidth: 2.5 }
            ]
        },
        options: {
            responsive: true,
            animation: false,
            interaction: { mode: "index", intersect: false },
            scales: {
                x: { ticks: { color: "#94a3b8", maxTicksLimit: 12 }, grid: { color: "#26334a" } },
                y: { ticks: { color: "#94a3b8" }, grid: { color: "#26334a" }, title: { display: true, text: "kW", color: "#94a3b8" } }
            },
            plugins: { legend: { labels: { color: "#e2e8f0" } } }
        }
    });
}

function fmt(n) {
    return Number(n).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function setText(id, value) {
    document.getElementById(id).textContent = value;
}

function render(state) {
    setText("sim-time", state.simTime.replace("T", "  "));
    setText("season", state.season);
    setText("temperature", fmt(state.temperatureC));
    setText("cloudiness", Math.round(state.cloudiness * 100) + "%");
    setText("irradiance", fmt(state.irradianceFactor));
    setText("consumption", fmt(state.consumptionKw));
    setText("generation", fmt(state.generationKw));
    setText("net", fmt(state.netGridLoadKw));

    renderBattery(state.battery);
    renderPeakMetrics(state);

    setText("topology", `${state.houseCount} houses · ${state.publicChargerCount} public chargers · ` +
        `total consumed ${fmt(state.totalConsumptionKwh)} kWh · total generated ${fmt(state.totalGenerationKwh)} kWh`);

    const status = document.getElementById("status");
    status.textContent = state.running ? "running" : "paused";
    status.className = "status " + (state.running ? "status--running" : "status--paused");

    setText("net-kwh", fmt(state.netGridKwh) + " kWh");
    renderMeters(state.meters);
    renderChart(state.history);
}

function renderBattery(battery) {
    if (!battery) return;
    setText("battery-soc", fmt(battery.socPercent));
    setText("battery-soc-kwh", fmt(battery.socKwh) + " / " + fmt(battery.capacityKwh));
    setText("battery-power", fmt(Math.abs(battery.powerKw)));

    let mode = "idle";
    if (battery.powerKw > 0.01) mode = "discharging (shaving)";
    else if (battery.powerKw < -0.01) mode = "charging";
    setText("battery-mode", mode);
}

function renderPeakMetrics(state) {
    setText("peak-metrics",
        `peak before ${fmt(state.maxNetBeforeKw)} kW · ` +
        `after ${fmt(state.maxNetAfterKw)} kW · ` +
        `shaved ${fmt(state.peakShavedKw)} kW`);
}

function renderMeters(meters) {
    const body = document.getElementById("meters-body");
    body.innerHTML = "";
    for (const m of meters) {
        const tr = document.createElement("tr");
        const color = m.generation ? COLORS.gen : COLORS.load;
        tr.innerHTML = `<td><span class="dot" style="background:${color}"></span>${m.label}</td>` +
            `<td class="num">${fmt(m.cumulativeKwh)}</td>`;
        body.appendChild(tr);
    }
}

function renderChart(history) {
    if (!chart) return;
    chart.data.labels = history.map(p => p.time.substring(5).replace("T", " "));
    chart.data.datasets[0].data = history.map(p => p.consumptionKw);
    chart.data.datasets[1].data = history.map(p => p.generationKw);
    chart.data.datasets[2].data = history.map(p => p.netBeforeBatteryKw);
    chart.data.datasets[3].data = history.map(p => p.netAfterBatteryKw);
    chart.update();
}

async function poll() {
    try {
        const res = await fetch("/api/simulation/state");
        if (res.ok) render(await res.json());
    } catch (e) {
        // Transient fetch error; the next tick will retry.
    }
}

async function command(path) {
    try {
        const res = await fetch(path, { method: "POST" });
        if (res.ok) render(await res.json());
    } catch (e) {
        // Ignore; polling keeps the UI fresh.
    }
}

document.getElementById("btn-start").addEventListener("click", () => command("/api/simulation/start"));
document.getElementById("btn-pause").addEventListener("click", () => command("/api/simulation/pause"));
document.getElementById("btn-reset").addEventListener("click", () => command("/api/simulation/reset"));

buildChart();
poll();
setInterval(poll, POLL_MS);
