const API_BASE = "http://localhost:8080/api";
const AI_HEALTH_URL = "http://127.0.0.1:8001/health";

let latestMeasurements = [];

function setText(id, value) {
  const el = document.getElementById(id);
  if (el) el.textContent = value;
}

function escapeHtml(text) {
  const div = document.createElement("div");
  div.textContent = text == null ? "" : String(text);
  return div.innerHTML;
}

function formatDate(value) {
  if (!value) return "--";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString("fr-FR", {
    day: "2-digit",
    month: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  });
}

function formatTimeShort(value) {
  if (!value) return "";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit", second: "2-digit" });
}

function updateBannerAndIndicators(m) {
  const banner = document.getElementById("statusBanner");
  const doorBadge = document.getElementById("doorBadge");
  const tempWrap = document.getElementById("tempValue").parentElement;
  const smokeWrap = document.getElementById("smokeValue").parentElement;

  if (!m) {
    banner.className = "status-banner status-normal";
    setText("statusIcon", "✓");
    setText("statusTitle", "SYSTÈME NORMAL");
    setText("statusDetail", "Aucune mesure reçue pour le moment.");
    setText("lastUpdate", "--");
    return;
  }

  const temp = Number(m.temperature);
  const humidity = Number(m.humidity);
  const smoke = Number(m.smoke);
  const danger = Boolean(m.danger) || temp >= 20.0 || smoke >= 400;
  const doorOpen = Boolean(m.doorOpen);
  const alarmMuted = Boolean(m.alarmMuted);

  setText("tempValue", temp.toFixed(1));
  setText("humidityValue", humidity.toFixed(0));
  setText("smokeValue", smoke);
  setText("lastUpdate", "Mis à jour : " + formatDate(m.createdAt));

  tempWrap.classList.toggle("hot", temp >= 20.0);
  smokeWrap.classList.toggle("hot", smoke >= 400);

  if (doorOpen) {
    doorBadge.textContent = "OUVERTE 90°";
    doorBadge.className = alarmMuted ? "door-state open-muted" : "door-state open";
    setText("doorHint", "Évacuation & ventilation actives");
  } else {
    doorBadge.textContent = "FERMÉE 0°";
    doorBadge.className = "door-state";
    setText("doorHint", "Position normale");
  }

  if (danger && !alarmMuted) {
    banner.className = "status-banner status-alert";
    setText("statusIcon", "!");
    setText("statusTitle", "ALERTE EN COURS — PORTE OUVERTE");
    setText("statusDetail", "Seuil critique dépassé : alarme locale active et porte ouverte à 90°.");
  } else if ((danger || doorOpen) && alarmMuted) {
    banner.className = "status-banner status-muted";
    setText("statusIcon", "●");
    setText("statusTitle", "ALERTE ACQUITTÉE — PORTE OUVERTE");
    setText("statusDetail", "Buzzer et LED coupés (bouton D4) — Porte maintenue ouverte à 90° par sécurité.");
  } else if (doorOpen) {
    banner.className = "status-banner status-muted";
    setText("statusIcon", "●");
    setText("statusTitle", "PORTE OUVERTE — VENTILATION");
    setText("statusDetail", "La porte reste ouverte à 90° jusqu'à stabilisation complète.");
  } else {
    banner.className = "status-banner status-normal";
    setText("statusIcon", "✓");
    setText("statusTitle", "SYSTÈME NORMAL");
    setText("statusDetail", "Température et niveau de gaz conformes — Porte fermée (0°).");
  }

  const aiBadge = document.getElementById("aiBadge");
  if (m.anomaly === true) {
    aiBadge.textContent = "IA : Anomalie détectée";
    aiBadge.className = "badge warn";
  } else if (m.anomaly === false) {
    aiBadge.textContent = "IA : Normal";
    aiBadge.className = "badge ok";
  }
}

function renderAlerts(alerts) {
  const body = document.getElementById("alertsBody");
  setText("alertTotal", `${alerts.length} alerte${alerts.length > 1 ? "s" : ""}`);
  const recent = alerts.slice(0, 5);
  if (!recent.length) {
    body.innerHTML = '<tr><td colspan="4" class="empty">Aucune alerte enregistrée.</td></tr>';
    return;
  }

  body.innerHTML = recent.map((a) => {
    const isCritical = a.severity === "CRITICAL";
    const pillClass = isCritical ? "pill-critical" : "pill-warning";
    const sevLabel = escapeHtml(a.severity || "WARNING");
    return `<tr>
      <td>${escapeHtml(formatDate(a.createdAt))}</td>
      <td><strong>${escapeHtml(a.type || "EVENT")}</strong></td>
      <td>${escapeHtml(a.message || "")}</td>
      <td><span class="pill ${pillClass}">${sevLabel}</span></td>
    </tr>`;
  }).join("");
}

function drawChart(measurements) {
  const canvas = document.getElementById("trendChart");
  if (!canvas) return;
  const wrap = canvas.parentElement;
  const width = wrap.clientWidth;
  const height = wrap.clientHeight;
  if (!width || !height) return;

  const dpr = window.devicePixelRatio || 1;
  canvas.width = Math.floor(width * dpr);
  canvas.height = Math.floor(height * dpr);

  const ctx = canvas.getContext("2d");
  ctx.scale(dpr, dpr);
  ctx.clearRect(0, 0, width, height);

  const points = [...measurements].slice(0, 20).reverse();
  if (!points.length) {
    ctx.fillStyle = "#64748b";
    ctx.font = "13px system-ui, sans-serif";
    ctx.textAlign = "center";
    ctx.fillText("En attente de mesures pour tracer le graphique...", width / 2, height / 2);
    return;
  }

  const pad = { top: 14, right: 44, bottom: 26, left: 38 };
  const plotW = Math.max(40, width - pad.left - pad.right);
  const plotH = Math.max(40, height - pad.top - pad.bottom);

  const temps = points.map((p) => Number(p.temperature));
  const smokes = points.map((p) => Number(p.smoke));

  const minTemp = Math.min(15, Math.floor(Math.min(...temps) - 2));
  const maxTemp = Math.max(40, Math.ceil(Math.max(...temps) + 2));
  const maxSmoke = Math.max(500, Math.ceil(Math.max(...smokes) / 100) * 100);

  // Horizontal grid lines
  ctx.strokeStyle = "#f1f5f9";
  ctx.lineWidth = 1;
  ctx.font = "11px system-ui, sans-serif";
  const steps = 4;
  for (let i = 0; i <= steps; i++) {
    const y = pad.top + (plotH * i) / steps;
    ctx.beginPath();
    ctx.moveTo(pad.left, y);
    ctx.lineTo(pad.left + plotW, y);
    ctx.stroke();

    const tVal = (maxTemp - ((maxTemp - minTemp) * i) / steps).toFixed(0);
    ctx.fillStyle = "#94a3b8";
    ctx.textAlign = "right";
    ctx.fillText(`${tVal}°`, pad.left - 6, y + 4);

    const sVal = Math.round(maxSmoke - (maxSmoke * i) / steps);
    ctx.textAlign = "left";
    ctx.fillText(`${sVal}`, pad.left + plotW + 6, y + 4);
  }

  const xAt = (idx) =>
    points.length === 1
      ? pad.left + plotW / 2
      : pad.left + (idx / (points.length - 1)) * plotW;

  const yTemp = (v) =>
    pad.top + plotH - ((v - minTemp) / (maxTemp - minTemp || 1)) * plotH;

  const ySmoke = (v) =>
    pad.top + plotH - (v / (maxSmoke || 1)) * plotH;

  // Draw Smoke line (indigo)
  ctx.strokeStyle = "#4f46e5";
  ctx.lineWidth = 2;
  ctx.beginPath();
  points.forEach((p, idx) => {
    const x = xAt(idx);
    const y = ySmoke(Number(p.smoke));
    if (idx === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  });
  ctx.stroke();

  // Draw Temperature line (orange)
  ctx.strokeStyle = "#ea580c";
  ctx.lineWidth = 2.2;
  ctx.beginPath();
  points.forEach((p, idx) => {
    const x = xAt(idx);
    const y = yTemp(Number(p.temperature));
    if (idx === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  });
  ctx.stroke();

  // Points
  points.forEach((p, idx) => {
    const x = xAt(idx);
    ctx.fillStyle = "#ea580c";
    ctx.beginPath();
    ctx.arc(x, yTemp(Number(p.temperature)), 2.5, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = "#4f46e5";
    ctx.beginPath();
    ctx.arc(x, ySmoke(Number(p.smoke)), 2.5, 0, Math.PI * 2);
    ctx.fill();
  });

  // X labels (first, middle, last)
  ctx.fillStyle = "#94a3b8";
  ctx.textAlign = "center";
  const labelIndices = points.length <= 2
    ? points.map((_, i) => i)
    : [0, Math.floor((points.length - 1) / 2), points.length - 1];
  labelIndices.forEach((idx) => {
    ctx.fillText(formatTimeShort(points[idx].createdAt), xAt(idx), height - 6);
  });
}

async function refresh() {
  const connBadge = document.getElementById("connBadge");
  try {
    const [mRes, aRes] = await Promise.all([
      fetch(`${API_BASE}/measurements`),
      fetch(`${API_BASE}/alerts`),
    ]);
    if (!mRes.ok || !aRes.ok) throw new Error("Erreur API");

    const measurements = await mRes.json();
    const alerts = await aRes.json();

    latestMeasurements = measurements;
    connBadge.innerHTML = '<span class="dot"></span>En ligne · 3s';
    connBadge.className = "badge ok";

    updateBannerAndIndicators(measurements[0] || null);
    renderAlerts(alerts);
    drawChart(measurements);
  } catch (err) {
    connBadge.innerHTML = '<span class="dot"></span>Backend hors ligne';
    connBadge.className = "badge err";
  }

  try {
    const aiRes = await fetch(AI_HEALTH_URL);
    const aiData = await aiRes.json();
    const aiBadge = document.getElementById("aiBadge");
    if (!aiData.model_loaded) {
      aiBadge.textContent = "IA : Modèle absent";
      aiBadge.className = "badge warn";
    } else if (!latestMeasurements.length) {
      aiBadge.textContent = "IA : Prête";
      aiBadge.className = "badge ok";
    }
  } catch {
    const aiBadge = document.getElementById("aiBadge");
    aiBadge.textContent = "IA : Hors ligne";
    aiBadge.className = "badge err";
  }
}

document.addEventListener("DOMContentLoaded", () => {
  refresh();
  setInterval(refresh, 3000);
  window.addEventListener("resize", () => drawChart(latestMeasurements));
});
