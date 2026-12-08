(() => {
  'use strict';

  // ---- Real App State & Domain Data (mirrors Ola Companion Kotlin models) ----
  const state = {
    view: 'prototype',        // 'prototype' | 'gallery' | 'spec'
    screen: 'home',           // 'home'|'energy'|'rides'|'tweaks'|'profile'|'garage'|'explorer'|'security'|'login'|'widgets'
    theme: 'dark',            // 'dark' | 'light'
    seed: 'mint',             // 'mint' | 'coral' | 'cobalt' | 'volt'
    mode: 'NORMAL',           // 'ECO' | 'NORMAL' | 'SPORT' | 'HYPER'
    soc: 84,
    chargeLimit: 90,
    locked: true,
    trunkOpen: false,
    charging: true,
    finding: false,
    liveUpdateVisible: false,
    selectedDay: 5,
    alertsOn: true,
    telegramOn: false,
    vinInput: 'P53AW24G9R0048219',
    refCat: 'FAULT',
    refQuery: '',
    explorerQuery: '',
    explorerResults: {},
    secFixed: { '01': false, '02': false, '03': false },
    loginStep: 'phone',       // 'phone' | 'otp'
    loginPhone: '9845120412',
    loginOtp: '482916',
    sheet: null,              // { title, subtitle, html }
    toast: null,
  };

  const MODE_META = {
    ECO: { range: 176, img: '../app/src/main/res/drawable/hero_teal.png', cls: 'mode-eco', topSpeed: '45 km/h', regen: 'Max' },
    NORMAL: { range: 142, img: '../app/src/main/res/drawable/hero_teal.png', cls: 'mode-normal', topSpeed: '85 km/h', regen: 'High' },
    SPORT: { range: 118, img: '../app/src/main/res/drawable/hero_amber.png', cls: 'mode-sport', topSpeed: '105 km/h', regen: 'Medium' },
    HYPER: { range: 96, img: '../app/src/main/res/drawable/hero_amber.png', cls: 'mode-hyper', topSpeed: '120 km/h', regen: 'Low' },
  };

  const WEEK_DAYS = [
    { day: 'Mon', km: 18.4, avg: 34, eff: 27, regen: 14 },
    { day: 'Tue', km: 24.2, avg: 38, eff: 29, regen: 12 },
    { day: 'Wed', km: 12.6, avg: 31, eff: 25, regen: 16 },
    { day: 'Thu', km: 31.8, avg: 41, eff: 30, regen: 11 },
    { day: 'Fri', km: 22.0, avg: 36, eff: 28, regen: 13 },
    { day: 'Sat', km: 48.6, avg: 44, eff: 26, regen: 15 },
    { day: 'Sun', km: 16.5, avg: 33, eff: 27, regen: 14 },
  ];

  const RECENT_RIDES = [
    { id: 'r1', label: 'Today · 08:42 AM', route: 'Indiranagar → MG Road', km: 14.8, avg: 38, eff: 27, regen: '0.24 kWh', mode: 'NORMAL', path: 'M6 34 C14 28, 16 14, 24 18 S34 10, 38 8' },
    { id: 'r2', label: 'Yesterday · 06:15 PM', route: 'Whitefield → Indiranagar', km: 22.4, avg: 42, eff: 29, regen: '0.41 kWh', mode: 'SPORT', path: 'M6 12 C12 24, 20 30, 26 20 S34 26, 38 34' },
    { id: 'r3', label: 'Sat · 07:10 AM', route: 'Nandi Foothills Loop', km: 48.6, avg: 44, eff: 26, regen: '0.92 kWh', mode: 'ECO', path: 'M6 32 C10 10, 24 8, 28 24 S34 32, 38 14' },
  ];

  const HYPERCHARGERS = [
    { name: 'Indiranagar 100ft Rd', dist: '1.2 km', status: '3/4 Free', wait: '0 min' },
    { name: 'Koramangala 80ft Hub', dist: '3.8 km', status: '2/4 Free', wait: '5 min' },
  ];

  const SOLA_REF = {
    FAULT: [
      { title: 'Precharge Circuit Failure', sub: 'BMS · HV precharge relay', sev: 'CRITICAL', cls: 'sev-crit' },
      { title: 'Cell Permanent Fault', sub: 'BMS · Module cell delta', sev: 'CRITICAL', cls: 'sev-crit' },
      { title: 'Overvoltage Charge Fault', sub: 'BMS · Pack limit exceeded', sev: 'CRITICAL', cls: 'sev-crit' },
      { title: 'Motor Phase Overcurrent', sub: 'MCU · Inverter protection', sev: 'HIGH', cls: 'sev-high' },
      { title: 'Throttle Hall Sensor Drift', sub: 'VCU · Dual-channel mismatch', sev: 'MEDIUM', cls: 'sev-info' },
    ],
    DTC: [
      { title: 'D10108', sub: 'BMS · VCU bus signal/message failure', sev: 'BMS', cls: 'sev-high' },
      { title: '110109', sub: 'BMS · Voltage sensor failure - Cell 1', sev: 'BMS', cls: 'sev-crit' },
      { title: '110209', sub: 'BMS · Voltage sensor failure - Cell 2', sev: 'BMS', cls: 'sev-crit' },
      { title: 'P0A1F0', sub: 'VCU · Battery energy control module', sev: 'VCU', cls: 'sev-info' },
    ],
    LIVE: [
      { title: 'Cell voltage minimum', sub: 'BMS0_Cell_Min_Voltage · 0x170 · mV', sev: '3,984 mV', cls: 'sev-ok' },
      { title: 'Cell voltage maximum', sub: 'BMS0_Cell_Max_Voltage · 0x170 · mV', sev: '3,990 mV', cls: 'sev-ok' },
      { title: 'Battery effective temp', sub: 'Effective_Battery_Temp · 0x174 · °C', sev: '31.4 °C', cls: 'sev-info' },
      { title: 'MCU stator phase RMS', sub: 'MCU_Phase_Current_RMS · 0x208 · A', sev: '0.4 A', cls: 'sev-info' },
    ],
    CAN: [
      { title: 'WakeUp_Sleep_Request', sub: 'VCU_NM_Message · 0x003 · 3-bit', sev: '0x003', cls: 'sev-ok' },
      { title: 'Slow_Charger_Wakeup', sub: 'Charger_Wake · 0x00B · 8-bit', sev: '0x00B', cls: 'sev-info' },
      { title: 'BMS_Pack_SoC_Display', sub: 'BMS_Status_01 · 0x168 · 10-bit', sev: '0x168', cls: 'sev-ok' },
      { title: 'VCU_Drive_Mode_Cmd', sub: 'VCU_Control_02 · 0x114 · 4-bit', sev: '0x114', cls: 'sev-high' },
    ],
  };

  const GARAGE_FEATURES = [
    { icon: 'person', title: 'Rider profile', sub: 'Account & tenant', path: 'thor/v1/consumer/2w/user?response_type=all', sample: { name: 'Aarav Sharma', mobile: '+91 9845120412', moveOS: 'MoveOS 5.1', profile: 'Primary' } },
    { icon: 'receipt_long', title: 'Orders & vehicles', sub: 'Scooters & BESS', path: 'v2/users/orders/info', sample: { model: 'Ola S1 Pro Gen 2', colour: 'Stellar Blue', vin: 'P53AW24G9R0048219', status: 'DELIVERED' } },
    { icon: 'group', title: 'Riders & access', sub: 'Primary & guest', path: '/v1/profiles', sample: { primary: 'Aarav Sharma', guestMode: 'Disabled', proximityUnlock: 'Active' } },
    { icon: 'two_wheeler', title: 'Vehicle info', sub: 'VIN, reg, firmware', path: 'thor/v1/vehicle/info', sample: { registration: 'KA 01 EV 9421', variant: 'S1 Pro Gen 2 (4kWh)', dashOS: '5.1.2-prod', bleMac: 'E4:5F:01:9A:2C' } },
    { icon: 'monitoring', title: 'Live statistics', sub: 'SoC, range, lock', path: 'api/config/v2/poll/vehicle/statistics', sample: { battery_soc: 84, range_normal_km: 142, lock_status: 'LOCKED', side_stand: 'DOWN' } },
    { icon: 'tune', title: 'Drive modes', sub: 'Custom DIY profile', path: '/v1/custom-drive-mode', sample: { throttleMap: 'Balanced', regenStrength: 'High (80%)', topSpeedCap: '95 km/h' } },
    { icon: 'emoji_events', title: 'Achievements', sub: 'Riding milestones', path: 'v1/ride-stats/achievements', sample: { badgesUnlocked: 11, ecoStreakDays: 14, greenChampion: 'Gold Tier' } },
    { icon: 'bolt', title: 'Energy insights', sub: 'Wh/km breakdown', path: 'thor-stc/v1/users/vehicles/batteryConsumptionStatistics', sample: { avgEfficiency: '28 Wh/km', ecoKm: 1840, normalKm: 2120, sportKm: 860 } },
    { icon: 'auto_awesome', title: 'Tech packs', sub: 'Active add-ons', path: 'v1/feature-pack/categories', sample: { moveOSPlus: 'Active', carePlus: 'Valid till Dec 2027' } },
    { icon: 'map', title: 'Maps settings', sub: 'Location sharing', path: 'thor-stc/v1/users/profiles/channel/settings/MAPS_SETTINGS_ENABLE', sample: { olaMapsSync: true, liveLocation: 'Trusted riders only' } },
    { icon: 'fence', title: 'Ride restrictions', sub: 'Geo & time fence', path: 'thor-stc/v1/users/profiles/channel/settings/RIDE_RESTRICTIONS', sample: { geofenceRadiusKm: 15, timeFence: 'Off' } },
    { icon: 'my_location', title: 'Vehicle location', sub: 'Last GPS ping', path: '/v1/vehicles/location', sample: { area: 'Indiranagar, Bengaluru', lat: '12.9784° N', lng: '77.6408° E', accuracy: '4m' } },
  ];

  const API_ENDPOINTS = [
    { method: 'GET', path: '/api/config/v2/poll/vehicle/statistics', group: 'Vehicle', resp: '200 OK · {"battery_soc":84,"lock_status":"LOCKED","vehicle_mode":"NORMAL","range":{"rangeAi":"142"}}' },
    { method: 'GET', path: '/thor/v1/vehicle/info', group: 'Vehicle', resp: '200 OK · {"vehicle_name":"Ola S1 Pro Gen 2","registration_number":"KA01EV9421","dash_software_version":"5.1.2"}' },
    { method: 'GET', path: '/v1/custom-drive-mode', group: 'Vehicle', resp: '200 OK · {"regen":"HIGH","throttle":"BALANCED","top_speed_limit":95}' },
    { method: 'GET', path: '/v1/ride-stats/achievements', group: 'Ride stats', resp: '200 OK · [{"title":"Green Streak 14d","isAchieved":true},{"title":"5000 km Club","isAchieved":false}]' },
    { method: 'POST', path: '/v1/commander/issuecommand', group: 'Commands', resp: 'POST is a write — simulated guard active in explorer' },
    { method: 'PUT', path: '/thor/v1/vehicle/name', group: 'Vehicle', resp: 'PUT is a write — simulated guard active in explorer' },
    { method: 'GET', path: '/places/v1/maps/api/place/get_by_layers/json', group: 'Chargers & map', resp: '200 OK · {"meta":{"total_pages":4},"data":[{"name":"Indiranagar 100ft HyperCharger","status":"AVAILABLE"}]}' },
  ];

  const SEC_FINDINGS = [
    {
      num: '01',
      title: 'Login password is reversible',
      sub: 'AES-128-ECB under hardcoded PRODKEYPRODKEY12',
      fix: 'Send password only over TLS; store PBKDF2-HMAC-SHA256 with per-user 16-byte salt.',
      shipped: ['plaintext : Rider@123', 'key       : PRODKEYPRODKEY12 (in APK)', 'cipher    : 9xK3mP2vQ8nL0rT5aW1b…', 'recovered : Rider@123'],
      fixed: ['plaintext : Rider@123 (TLS only)', 'salt      : 4A91F0C38E72B1D5…', 'stored    : 8F12D9E0C4A733B1…', 'recovered : not possible (one-way)'],
    },
    {
      num: '02',
      title: 'BLE unlock key is in the app',
      sub: 'UDS seed-key computed purely from APK constants',
      fix: 'Use per-vehicle provisioned secret + random challenge HMAC + lockout.',
      shipped: ['seed   : 3E8A1104', 'key    : 91C4A7E2 (APK table)', 'RESULT : unlocked + config write'],
      fixed: ['challenge : 7D2A90EF (per session)', 'key       : HMAC(vehicleSecret, ch)', 'RESULT    : 7F 27 35 invalidKey'],
    },
    {
      num: '03',
      title: 'Diagnostics reachable without auth',
      sub: 'ClearDTC (0x14) accepted without unlocked session',
      fix: 'Gate every diagnostic write/clear behind authenticated UDS session + pinned TLS.',
      shipped: ['sent : 14 FF FF FF (no session)', 'VCU -> 54  erased without auth'],
      fixed: ['sent : 14 FF FF FF (no session)', 'VCU -> 7F 14 33  securityAccessDenied'],
    },
  ];

  // Exact VinDecoder ported from app/src/main/java/com/ola/companion/sola/SolaData.kt
  function decodeVin(raw) {
    const vin = (raw || '').trim().toUpperCase();
    if (!/^[A-HJ-NPR-Z0-9]{17}$/.test(vin)) return null;
    const p = vin.slice(0, 5);
    const table = {
      P53AB: ['Ola S1', 'Gen 1', '3.0 kWh'], P53AC: ['Ola S1', 'Gen 1', '3.0 kWh'],
      P53AF: ['Ola S1 Pro', 'Gen 1', '4.0 kWh'], P53AU: ['Ola S1 Air', 'Gen 2', '3.0 kWh'],
      P53AW: ['Ola S1 Pro', 'Gen 2', '4.0 kWh'], P53BA: ['Ola S1 X+', 'Gen 2', '3.0 kWh'],
      P53BH: ['Ola Roadster X', 'Gen 3', '4.5 kWh'], P53BP: ['Ola S1 Pro', 'Gen 3', '3.0 kWh'],
      P53BR: ['Ola S1 Pro', 'Gen 3', '4.0 kWh'], P53BS: ['Ola S1 Pro+', 'Gen 3', '4.0 kWh'],
    };
    const m = table[p] || [`Ola S1 (${p})`, '—', '—'];
    return { model: m[0], gen: m[1], battery: m[2] };
  }

  // ---- Material 3 Expressive SVG Generators ----
  // Generates a genuine 270° circular arc whose radius oscillates as a sine wave when charging!
  function buildWavyArcPath(cx, cy, r, startDeg, sweepDeg, wavy) {
    const steps = 110;
    const amp = wavy ? 2.4 : 0;
    const freq = 14;
    let d = '';
    for (let i = 0; i <= steps; i++) {
      const t = i / steps;
      const deg = startDeg + sweepDeg * t;
      const rad = (deg * Math.PI) / 180;
      const env = Math.sin(Math.min(1, t * 8) * (Math.PI / 2)) * Math.sin(Math.min(1, (1 - t) * 8) * (Math.PI / 2));
      const rr = r + amp * env * Math.sin(t * Math.PI * 2 * freq);
      const x = cx + rr * Math.cos(rad);
      const y = cy + rr * Math.sin(rad);
      d += (i === 0 ? `M ${x.toFixed(2)} ${y.toFixed(2)}` : ` L ${x.toFixed(2)} ${y.toFixed(2)}`);
    }
    return d;
  }

  function renderWavyGauge(soc, charging, accentColor, labelText, size = 122) {
    const cx = 61, cy = 61, r = 47;
    const trackPath = buildWavyArcPath(cx, cy, r, 135, 270, false);
    const activeSweep = Math.max(8, (soc / 100) * 270);
    const activePath = buildWavyArcPath(cx, cy, r, 135, activeSweep, charging);
    const endRad = ((135 + activeSweep) * Math.PI) / 180;
    const dotX = (cx + r * Math.cos(endRad)).toFixed(1);
    const dotY = (cy + r * Math.sin(endRad)).toFixed(1);

    return `
      <div class="wavy-gauge-box" style="width:${size}px;height:${size}px">
        <svg class="wavy-gauge-svg ${charging ? 'charging' : ''}" viewBox="0 0 122 122" style="width:${size}px;height:${size}px">
          <path d="${trackPath}" fill="none" stroke="currentColor" stroke-opacity="0.18" stroke-width="9" stroke-linecap="round"/>
          <path class="wavy-arc-active" d="${activePath}" fill="none" stroke="${accentColor}" stroke-width="9" stroke-linecap="round"/>
          <circle cx="${dotX}" cy="${dotY}" r="5.5" fill="#FFFFFF" stroke="${accentColor}" stroke-width="2"/>
        </svg>
        <div class="gauge-center">
          <div class="gauge-pct tabular">${soc}<small>%</small></div>
          <div class="gauge-sub">${charging ? '<span class="material-symbols-rounded" style="font-size:12px">bolt</span>' : ''}${labelText}</div>
        </div>
      </div>
    `;
  }

  let wavySeq = 0;
  function renderLinearWavy(pct, charging) {
    const id = `wclip_${++wavySeq}`;
    const width = 320;
    const activeW = Math.round((pct / 100) * (width - 10));
    const amp = charging ? 3.2 : 0;
    let d = '';
    for (let x = -26; x <= width + 32; x += 2) {
      const y = 8 + amp * Math.sin((x / 26) * Math.PI * 2);
      d += (x === -26 ? `M ${x} ${y.toFixed(1)}` : ` L ${x} ${y.toFixed(1)}`);
    }
    return `
      <div class="linear-wavy-wrap">
        <svg viewBox="0 0 ${width} 16" preserveAspectRatio="none">
          <defs>
            <clipPath id="${id}"><rect x="0" y="0" width="${activeW}" height="16" rx="4"/></clipPath>
          </defs>
          <line x1="${activeW + 8}" y1="8" x2="${width - 4}" y2="8" stroke="var(--md-surface-highest)" stroke-width="5" stroke-linecap="round"/>
          <g clip-path="url(#${id})">
            <g class="${charging ? 'wavy-scroll-group' : ''}">
              <path d="${d}" fill="none" stroke="var(--md-primary)" stroke-width="4.5" stroke-linecap="round"/>
            </g>
          </g>
          <circle cx="${width - 4}" cy="8" r="2.2" fill="var(--md-primary)"/>
        </svg>
      </div>
    `;
  }

  function renderChargeCurveSvg(soc, limit) {
    const W = 320, H = 116;
    const power = x => (x < 0.55 ? 0.52 + 0.48 * (x / 0.55) : 1 - 0.72 * ((x - 0.55) / 0.45));
    const pts = [];
    for (let i = 0; i <= 64; i++) {
      const fx = i / 64;
      pts.push([fx * W, H - 10 - power(fx) * (H - 22)]);
    }
    const lineD = pts.map((p, i) => `${i === 0 ? 'M' : 'L'} ${p[0].toFixed(1)} ${p[1].toFixed(1)}`).join(' ');
    const areaD = `M 0 ${H} ${lineD.replace('M', 'L')} L ${W} ${H} Z`;
    const fxNow = soc / 100;
    const dotX = (fxNow * W).toFixed(1);
    const dotY = (H - 10 - power(fxNow) * (H - 22)).toFixed(1);
    const limX = ((limit / 100) * W).toFixed(1);

    return `
      <svg viewBox="0 0 ${W} ${H}" width="100%" height="116" style="overflow:visible">
        <defs>
          <linearGradient id="curveGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stop-color="var(--md-primary)" stop-opacity="0.38"/>
            <stop offset="100%" stop-color="var(--md-primary)" stop-opacity="0.02"/>
          </linearGradient>
        </defs>
        <line x1="0" y1="28" x2="${W}" y2="28" stroke="var(--md-outline-variant)" stroke-dasharray="3 4" stroke-opacity="0.45"/>
        <line x1="0" y1="68" x2="${W}" y2="68" stroke="var(--md-outline-variant)" stroke-dasharray="3 4" stroke-opacity="0.45"/>
        <path d="${areaD}" fill="url(#curveGrad)"/>
        <path d="${lineD}" fill="none" stroke="var(--md-primary)" stroke-width="3.5" stroke-linecap="round"/>
        <line x1="${limX}" y1="6" x2="${limX}" y2="${H}" stroke="var(--md-tertiary)" stroke-width="2" stroke-dasharray="4 3"/>
        <rect x="${Math.min(W - 44, Math.max(2, limX - 20))}" y="-2" width="42" height="17" rx="8.5" fill="var(--md-tertiary)"/>
        <text x="${Math.min(W - 23, Math.max(23, Number(limX)))}" y="10" text-anchor="middle" font-size="9.5" font-weight="700" fill="var(--md-on-tertiary)">${limit}%</text>
        <circle cx="${dotX}" cy="${dotY}" r="9" fill="var(--md-primary)" fill-opacity="0.26"/>
        <circle cx="${dotX}" cy="${dotY}" r="5.5" fill="var(--md-primary)"/>
        <circle cx="${dotX}" cy="${dotY}" r="2.5" fill="#FFFFFF"/>
      </svg>
    `;
  }

  // ---- Screen Renderers (used in both Interactive Prototype & Gallery Board) ----
  function renderHomeScreen(interactive) {
    const mm = MODE_META[state.mode];
    const modeAccent = state.mode === 'SPORT' ? '#FFD27D' : state.mode === 'HYPER' ? '#FF9AA8' : 'var(--md-primary)';

    return `
      <div class="${interactive ? 'screen-enter stagger' : ''}">
        <div class="top-header">
          <div>
            <div class="greeting-text">Good afternoon</div>
            <h1 class="screen-h1">Ola S1 Pro Gen 2</h1>
          </div>
          <div class="header-actions">
            <button class="live-chip" data-act="toggle-live-pill" title="Show Android 16 Live Update notification">
              <span class="live-dot"></span> LIVE · 4G
            </button>
            <button class="icon-tonal-btn" data-act="go-widgets" title="Preview Android 16 Glance Widgets">
              <span class="material-symbols-rounded">widgets</span>
            </button>
          </div>
        </div>

        <!-- Expressive Dynamic Drive-Mode Hero Card -->
        <div class="hero-card ${mm.cls}">
          <div class="hero-ambient"></div>
          <div class="hero-top">
            <div class="hero-status-line">
              <span class="material-symbols-rounded" style="font-size:15px">${state.locked ? 'lock' : 'lock_open'}</span>
              <span>${state.locked ? 'Secured' : 'Unlocked'} · BLE + Cloud</span>
            </div>
            <div class="hero-mode-pill">${state.mode}</div>
          </div>

          <div class="hero-metrics-row">
            ${renderWavyGauge(state.soc, state.charging, modeAccent, state.charging ? 'CHARGING' : 'BATTERY')}
            <div class="hero-stats-col">
              <div class="hero-stat-item">
                <span class="hero-stat-lbl">True range</span>
                <span class="hero-stat-val tabular">${mm.range} km</span>
              </div>
              <div class="hero-stat-item">
                <span class="hero-stat-lbl">Charge cap</span>
                <span class="hero-stat-val tabular">to ${state.chargeLimit}%</span>
              </div>
              <div class="hero-stat-item">
                <span class="hero-stat-lbl">Odometer</span>
                <span class="hero-stat-val tabular">4,820 km</span>
              </div>
            </div>
          </div>

          <div class="scooter-stage ${state.finding ? 'pinging' : ''}">
            <div class="hero-float-badges">
              <span class="mini-glass-pill">
                <span class="material-symbols-rounded">thermostat</span> 31°C Pack
              </span>
              ${state.charging ? `<span class="mini-glass-pill"><span class="material-symbols-rounded">bolt</span> 11.2 kW · 18m</span>` : `<span class="mini-glass-pill"><span class="material-symbols-rounded">location_on</span> Indiranagar</span>`}
            </div>
            <img class="scooter-img" src="${mm.img}" alt="Ola S1 Pro" />
          </div>
        </div>

        <!-- M3 Expressive Shape-Morphing Quick Controls Bento -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Quick controls</span>
            <span style="color:var(--md-primary)">${state.trunkOpen ? 'Trunk open' : state.locked ? 'Armed' : 'Ready to ride'}</span>
          </div>
          <div class="control-bento">
            <button class="control-tile ${!state.locked ? 'active-state' : ''}" data-act="toggle-lock">
              <div class="control-tile-top">
                <div class="control-icon-shape"><span class="material-symbols-rounded">${state.locked ? 'lock' : 'lock_open'}</span></div>
                <span class="control-state-dot"></span>
              </div>
              <div>
                <div class="control-title">${state.locked ? 'Unlock' : 'Lock'}</div>
                <div class="control-sub">${state.locked ? 'Tap to wake' : 'Scooter unlocked'}</div>
              </div>
            </button>

            <button class="control-tile ${state.trunkOpen ? 'tertiary-active' : ''}" data-act="toggle-trunk">
              <div class="control-tile-top">
                <div class="control-icon-shape"><span class="material-symbols-rounded">luggage</span></div>
                <span class="control-state-dot"></span>
              </div>
              <div>
                <div class="control-title">Trunk</div>
                <div class="control-sub">${state.trunkOpen ? 'Boot open · 34L' : 'Tap to pop seat'}</div>
              </div>
            </button>

            <button class="control-tile ${state.finding ? 'tertiary-active' : ''}" data-act="trigger-find">
              <div class="control-tile-top">
                <div class="control-icon-shape"><span class="material-symbols-rounded">notifications_active</span></div>
                <span class="control-state-dot"></span>
              </div>
              <div>
                <div class="control-title">Find</div>
                <div class="control-sub">${state.finding ? 'Horn & LEDs pulsing…' : 'Horn + headlamps'}</div>
              </div>
            </button>

            <button class="control-tile ${state.charging ? 'active-state' : ''}" data-act="toggle-charge">
              <div class="control-tile-top">
                <div class="control-icon-shape"><span class="material-symbols-rounded">ev_station</span></div>
                <span class="control-state-dot"></span>
              </div>
              <div>
                <div class="control-title">Charging</div>
                <div class="control-sub">${state.charging ? '11.2 kW active' : 'Idle · Plugged in'}</div>
              </div>
            </button>
          </div>
        </div>

        <!-- M3 Expressive Connected Button Group: Drive Mode -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Ride mode</span>
            <span>Top ${mm.topSpeed} · Regen ${mm.regen}</span>
          </div>
          <div class="connected-group">
            ${['ECO', 'NORMAL', 'SPORT', 'HYPER'].map(m => `
              <button class="conn-btn ${state.mode === m ? 'active ' + MODE_META[m].cls : ''}" data-act="set-mode" data-val="${m}">${m}</button>
            `).join('')}
          </div>
          <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:10px;display:flex;align-items:center;gap:6px">
            <span class="material-symbols-rounded" style="font-size:15px;color:var(--md-primary)">info</span>
            HYPER requires ≥ 20% charge · Mode morphs range &amp; telemetry
          </div>
        </div>

        <!-- Compact Telemetry Pills -->
        <div class="telemetry-strip">
          <span class="tele-pill"><span class="material-symbols-rounded">kick_scooter</span> Stand down</span>
          <span class="tele-pill"><span class="material-symbols-rounded">verified_user</span> Tamper guard ON</span>
          <span class="tele-pill"><span class="material-symbols-rounded">system_update</span> MoveOS 5.1</span>
        </div>
      </div>
    `;
  }

  function renderEnergyScreen(interactive) {
    return `
      <div class="${interactive ? 'screen-enter stagger' : ''}">
        <div class="top-header">
          <div>
            <div class="greeting-text">Battery &amp; HyperCharger</div>
            <h1 class="screen-h1">Energy</h1>
          </div>
          <button class="live-chip" data-act="toggle-charge">
            <span class="material-symbols-rounded" style="font-size:14px">${state.charging ? 'bolt' : 'power_off'}</span>
            ${state.charging ? 'CHARGING' : 'IDLE'}
          </button>
        </div>

        <!-- Live Charge Session Card with Wavy Arc + Linear Wavy + Split Button -->
        <div class="m3-card">
          <div class="energy-hero-row">
            <div>
              <div class="card-eyebrow" style="margin-bottom:6px"><span>Live charge session</span></div>
              <div class="kw-display tabular">${state.charging ? '11.2' : '0.0'}<small>kW</small></div>
              <div style="font-size:12px;color:var(--md-on-surface-variant);margin-top:6px">
                ${state.charging ? `Delivering to ${state.soc}% · cap ${state.chargeLimit}%` : `Plugged in · paused at ${state.soc}%`}
              </div>
              <div class="eta-chips">
                <span class="tonal-chip"><span class="material-symbols-rounded">schedule</span> ${state.charging ? '18m to ' + state.chargeLimit + '%' : 'Ready'}</span>
                <span class="tonal-chip"><span class="material-symbols-rounded">thermostat</span> 31°C</span>
              </div>
            </div>
            ${renderWavyGauge(state.soc, state.charging, 'var(--md-primary)', state.charging ? 'FAST' : 'IDLE', 108)}
          </div>

          ${renderLinearWavy(state.soc, state.charging)}

          <div class="split-btn-row">
            <button class="split-primary ${state.charging ? '' : 'idle-btn'}" data-act="toggle-charge">
              <span class="material-symbols-rounded" style="font-size:20px">${state.charging ? 'stop_circle' : 'bolt'}</span>
              ${state.charging ? 'Stop charging' : 'Resume charging'}
            </button>
            <button class="split-menu ${state.charging ? '' : 'idle-btn'}" data-act="open-charge-schedule" title="Schedule off-peak charging">
              <span class="material-symbols-rounded">expand_more</span>
            </button>
          </div>
        </div>

        <!-- M3 Expressive Thick Charge Limit Slider + Connected Presets -->
        <div class="m3-card">
          <div class="card-eyebrow" style="margin-bottom:2px">
            <span>Charge limit</span>
            <span class="tabular" style="font-family:var(--font-display);font-size:18px;color:var(--md-primary)">${state.chargeLimit}%</span>
          </div>

          <div class="m3-slider-box">
            <div class="slider-bubble tabular" style="left:${((state.chargeLimit - 50) / 50) * 100}%">${state.chargeLimit}%</div>
            <div class="slider-track-shell">
              <div class="slider-active-track" style="width:calc(${((state.chargeLimit - 50) / 50) * 100}% - 10px)"></div>
              <div class="slider-handle"></div>
              <div class="slider-inactive-track"><span class="slider-stop-dot"></span></div>
              <input class="slider-native-input" type="range" min="50" max="100" step="5" value="${state.chargeLimit}" data-act="slide-limit" aria-label="Charge limit percent" />
            </div>
          </div>

          <div class="connected-group" style="margin-top:8px">
            ${[70, 80, 90, 100].map(v => `
              <button class="conn-btn ${state.chargeLimit === v ? 'active' : ''}" data-act="set-limit" data-val="${v}">${v}%</button>
            `).join('')}
          </div>
          <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:10px">
            Capping between 80–90% maximizes NMC cell cycle life. Saved locally on device.
          </div>
        </div>

        <!-- Power vs SoC Taper Curve -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Charge curve · kW vs SoC</span>
            <span style="color:var(--md-tertiary)">Cap ${state.chargeLimit}%</span>
          </div>
          ${renderChargeCurveSvg(state.soc, state.chargeLimit)}
        </div>

        <!-- Mode Energy Split + Nearby HyperChargers -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Consumption by mode</span>
            <span style="color:var(--md-primary)">28 Wh/km avg</span>
          </div>
          <div class="mode-split-bar">
            <div class="mode-seg" style="flex:38;background:var(--md-primary)"></div>
            <div class="mode-seg" style="flex:44;background:var(--md-tertiary)"></div>
            <div class="mode-seg" style="flex:13;background:#F59E0B"></div>
            <div class="mode-seg" style="flex:5;background:#FF5C72"></div>
          </div>
          <div class="mode-legend">
            <span>ECO 38%</span><span>NORMAL 44%</span><span>SPORT 13%</span><span>HYPER 5%</span>
          </div>
        </div>

        <div class="m3-card m3-card-low">
          <div class="card-eyebrow">
            <span>Nearby HyperChargers</span>
            <span>Bengaluru</span>
          </div>
          ${HYPERCHARGERS.map(c => `
            <div style="display:flex;align-items:center;justify-content:space-between;padding:8px 0">
              <div style="display:flex;align-items:center;gap:10px">
                <div class="control-icon-shape" style="width:36px;height:36px"><span class="material-symbols-rounded" style="font-size:18px">ev_station</span></div>
                <div>
                  <div style="font-size:13px;font-weight:700">${c.name}</div>
                  <div style="font-size:11px;color:var(--md-on-surface-variant)">${c.dist} · Wait ${c.wait}</div>
                </div>
              </div>
              <span class="sev-pill sev-ok">${c.status}</span>
            </div>
          `).join('')}
        </div>
      </div>
    `;
  }

  function renderRidesScreen(interactive) {
    const sel = WEEK_DAYS[state.selectedDay];
    const maxKm = Math.max(...WEEK_DAYS.map(d => d.km));
    return `
      <div class="${interactive ? 'screen-enter stagger' : ''}">
        <div class="top-header">
          <div>
            <div class="greeting-text">Telemetry &amp; eco impact</div>
            <h1 class="screen-h1">Rides</h1>
          </div>
          <span class="tonal-chip"><span class="material-symbols-rounded">eco</span> 14-day streak</span>
        </div>

        <!-- Scalloped Expressive Longest Ride Story Hero -->
        <div class="milestone-card">
          <div>
            <span class="m3-badge" style="background:var(--md-primary);color:var(--md-on-primary)">LONGEST RIDE</span>
            <div style="font-family:var(--font-display);font-size:36px;font-weight:700;letter-spacing:-0.04em;margin-top:10px;line-height:1" class="tabular">68.4 <span style="font-size:18px">km</span></div>
            <div style="font-size:12px;opacity:0.86;margin-top:6px">Nandi Hills Dawn Loop · 44 km/h avg · 26 Wh/km</div>
          </div>
          <div class="scallop-badge" aria-hidden="true">
            <svg viewBox="0 0 100 100">
              <path fill="var(--md-primary)" d="M50 3 L60 11 L73 9 L79 21 L91 27 L89 40 L97 50 L89 60 L91 73 L79 79 L73 91 L60 89 L50 97 L40 89 L27 91 L21 79 L9 73 L11 60 L3 50 L11 40 L9 27 L21 21 L27 9 L40 11 Z"/>
            </svg>
            <div class="scallop-inner">
              <span class="material-symbols-rounded" style="font-size:26px">emoji_events</span>
              <div style="font-size:10px;font-weight:800">PB</div>
            </div>
          </div>
        </div>

        <!-- Interactive 7-Day Expressive Pill Bar Chart -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Last 7 days · ${sel.day}</span>
            <span style="color:var(--md-primary)" class="tabular">${sel.km} km · ${sel.eff} Wh/km</span>
          </div>
          <div class="week-chart">
            ${WEEK_DAYS.map((d, idx) => `
              <div class="bar-col ${idx === state.selectedDay ? 'selected' : ''}" data-act="select-day" data-val="${idx}">
                <div class="bar-pill" style="height:${Math.max(14, Math.round((d.km / maxKm) * 84))}px"></div>
                <span class="bar-day">${d.day}</span>
              </div>
            `).join('')}
          </div>
          <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:10px;display:flex;justify-content:space-between">
            <span>Avg speed ${sel.avg} km/h</span>
            <span>Regen recovered ${sel.regen}%</span>
          </div>
        </div>

        <!-- Lifetime Savings Bento -->
        <div class="m3-card">
          <div class="card-eyebrow"><span>Lifetime on record</span><span>184 rides</span></div>
          <div class="impact-grid">
            <div class="impact-tile">
              <div class="impact-val tabular">4,820</div>
              <div class="impact-lbl">Total km</div>
            </div>
            <div class="impact-tile">
              <div class="impact-val tabular">28</div>
              <div class="impact-lbl">Wh/km avg</div>
            </div>
            <div class="impact-tile">
              <div class="impact-val tabular">312 kg</div>
              <div class="impact-lbl">CO₂ avoided</div>
            </div>
          </div>
          <div class="savings-banner">
            <span style="display:inline-flex;align-items:center;gap:6px"><span class="material-symbols-rounded" style="font-size:18px">savings</span> ~ ₹14,460 saved vs petrol</span>
            <span style="font-size:11px;opacity:0.8">₹3/km est.</span>
          </div>
        </div>

        <!-- Recent Rides (Tap for M3 Bottom Sheet) -->
        <div class="card-eyebrow" style="padding:4px 4px 0"><span>Recent rides · tap for detail</span></div>
        ${RECENT_RIDES.map(r => `
          <div class="ride-row" data-act="open-ride" data-val="${r.id}">
            <div class="route-thumb">
              <svg width="36" height="36" viewBox="0 0 44 44">
                <path d="${r.path}" fill="none" stroke="var(--md-primary)" stroke-width="3" stroke-linecap="round"/>
                <circle cx="6" cy="34" r="3" fill="var(--md-tertiary)"/>
                <circle cx="38" cy="14" r="3.2" fill="var(--md-primary)"/>
              </svg>
            </div>
            <div style="flex:1;min-width:0">
              <div style="font-size:13.5px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${r.route}</div>
              <div style="font-size:11px;color:var(--md-on-surface-variant);margin-top:2px">${r.label} · ${r.avg} km/h · ${r.eff} Wh/km</div>
            </div>
            <div style="text-align:right">
              <div style="font-family:var(--font-display);font-size:16px;font-weight:700;color:var(--md-primary)" class="tabular">${r.km} km</div>
              <div style="font-size:10px;font-weight:700;color:var(--md-on-surface-variant)">${r.mode}</div>
            </div>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderTweaksScreen(interactive) {
    const vinObj = decodeVin(state.vinInput);
    const q = state.refQuery.trim().toLowerCase();
    const list = (SOLA_REF[state.refCat] || []).filter(item =>
      !q || item.title.toLowerCase().includes(q) || item.sub.toLowerCase().includes(q)
    );

    return `
      <div class="${interactive ? 'screen-enter stagger' : ''}">
        <div class="top-header">
          <div>
            <div class="greeting-text">Sola WiFi-CAN &amp; Offline Reference</div>
            <h1 class="screen-h1">Tweaks</h1>
          </div>
          <span class="sev-pill sev-high">gRPC :50005</span>
        </div>

        <!-- Sola Live Diagnostics Expressive Card -->
        <div class="sola-hero">
          <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:8px">
            <span class="m3-badge" style="background:rgba(0,0,0,0.22);color:inherit">SOLA LIVE TOOLKIT</span>
            <span style="font-size:11px;font-weight:700;display:inline-flex;align-items:center;gap:5px"><span class="live-dot" style="background:currentColor"></span> Hotspot ready</span>
          </div>
          <div style="font-family:var(--font-display);font-size:21px;font-weight:700;letter-spacing:-0.02em">Live CAN Diagnostics</div>
          <div style="font-size:12px;opacity:0.86;margin-top:4px;line-height:1.45">
            Direct scooter bus access — live cell voltages, DTC clear, actuator tests, service/mfg modes &amp; UDS seed-key.
          </div>
          <div class="can-pulse-strip">
            <div class="can-mini"><div style="font-size:10px;opacity:0.75">Cell Δ</div><div style="font-family:var(--font-mono);font-size:13px;font-weight:700">6 mV</div></div>
            <div class="can-mini"><div style="font-size:10px;opacity:0.75">Tbatt</div><div style="font-family:var(--font-mono);font-size:13px;font-weight:700">31.4°C</div></div>
            <div class="can-mini"><div style="font-size:10px;opacity:0.75">Bus</div><div style="font-family:var(--font-mono);font-size:13px;font-weight:700">500 kbps</div></div>
          </div>
          <button class="split-primary" style="width:100%;border-radius:var(--shape-pill);background:var(--md-on-amber-container);color:var(--md-amber-container)" data-act="open-sola-live">
            <span class="material-symbols-rounded" style="font-size:19px">terminal</span>
            Open live diagnostics
          </button>
        </div>

        <!-- Interactive 17-Char VIN Decoder -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>VIN decoder</span>
            <button class="slot-open-btn" style="padding:3px 9px;font-size:10.5px" data-act="cycle-vin">Try Gen 3 VIN</button>
          </div>
          <input class="m3-input" value="${state.vinInput}" maxlength="17" placeholder="17-char Ola VIN" data-act="vin-input" />
          ${vinObj ? `
            <div class="vin-decoded-grid">
              <div class="vin-spec"><div class="vin-spec-k">Model</div><div class="vin-spec-v">${vinObj.model}</div></div>
              <div class="vin-spec"><div class="vin-spec-k">Gen</div><div class="vin-spec-v">${vinObj.gen}</div></div>
              <div class="vin-spec"><div class="vin-spec-k">Pack</div><div class="vin-spec-v">${vinObj.battery}</div></div>
            </div>
          ` : `<div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:8px">Enter a valid 17-character Ola VIN (e.g. P53AW…)</div>`}
        </div>

        <!-- Offline CAN / Faults / DTC Reference Browser -->
        <div class="m3-card">
          <div class="card-eyebrow">
            <span>Reference browser</span>
            <span style="color:var(--md-primary)">1,264 CAN signals</span>
          </div>
          <div class="connected-group" style="margin-bottom:10px">
            ${[['FAULT', 'Faults'], ['DTC', 'DTCs'], ['LIVE', 'Live'], ['CAN', 'CAN']].map(([k, lbl]) => `
              <button class="conn-btn ${state.refCat === k ? 'active' : ''}" data-act="set-refcat" data-val="${k}">${lbl}</button>
            `).join('')}
          </div>
          <input class="m3-input" value="${state.refQuery}" placeholder="Filter ${state.refCat.toLowerCase()}…" data-act="ref-search" />
        </div>

        ${list.map(it => `
          <div class="ref-row">
            <div style="flex:1;min-width:0">
              <div style="font-size:13px;font-weight:700">${it.title}</div>
              <div style="font-size:11px;color:var(--md-on-surface-variant);font-family:var(--font-mono);margin-top:2px">${it.sub}</div>
            </div>
            <span class="sev-pill ${it.cls}">${it.sev}</span>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderProfileScreen(interactive) {
    return `
      <div class="${interactive ? 'screen-enter stagger' : ''}">
        <div class="top-header">
          <div>
            <div class="greeting-text">Account, Garage &amp; Material You</div>
            <h1 class="screen-h1">Profile</h1>
          </div>
          <span class="sev-pill sev-ok">TOKEN ACTIVE</span>
        </div>

        <!-- Rider Identity Card -->
        <div class="m3-card m3-card-primary" style="display:flex;align-items:center;gap:14px">
          <div style="width:52px;height:52px;border-radius:18px;background:var(--md-primary);color:var(--md-on-primary);display:grid;place-items:center;font-family:var(--font-display);font-size:20px;font-weight:700">AS</div>
          <div style="flex:1">
            <div style="font-family:var(--font-display);font-size:17px;font-weight:700">+91 98451 20412</div>
            <div style="font-size:12px;opacity:0.84;margin-top:2px">Ola S1 Pro Gen 2 · KA 01 EV 9421</div>
          </div>
          <button class="icon-tonal-btn" style="background:rgba(0,0,0,0.16);color:inherit" data-act="go-screen" data-val="login" title="Preview Login Flow">
            <span class="material-symbols-rounded">logout</span>
          </button>
        </div>

        <!-- Garage Bento Launcher -->
        <button class="setting-row-btn" style="background:var(--md-tertiary-container);color:var(--md-on-tertiary-container)" data-act="go-screen" data-val="garage">
          <div class="control-icon-shape" style="background:var(--md-tertiary);color:var(--md-on-tertiary)"><span class="material-symbols-rounded">garage</span></div>
          <div style="flex:1">
            <div style="font-family:var(--font-display);font-size:15.5px;font-weight:700">Garage · All 12 Live Features</div>
            <div style="font-size:11.5px;opacity:0.84">Riders, orders, drive modes, tech packs, geofence</div>
          </div>
          <span class="material-symbols-rounded">chevron_right</span>
        </button>

        <!-- Appearance & Dynamic Color Card -->
        <div class="m3-card">
          <div class="card-eyebrow"><span>Appearance · Material You</span><span>Android 16</span></div>
          <div class="connected-group" style="margin-bottom:12px">
            <button class="conn-btn ${state.theme === 'light' ? 'active' : ''}" data-act="set-theme" data-val="light">Light</button>
            <button class="conn-btn ${state.theme === 'dark' ? 'active' : ''}" data-act="set-theme" data-val="dark">Dark</button>
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between">
            <span style="font-size:12px;color:var(--md-on-surface-variant);font-weight:600">Dynamic Color seed</span>
            <div style="display:flex;gap:8px">
              ${[['mint', '#3BE39E'], ['coral', '#FF7D59'], ['cobalt', '#6391FF'], ['volt', '#D4DB28']].map(([k, c]) => `
                <button class="seed-dot ${state.seed === k ? 'active' : ''}" style="--dot:${c}" data-act="set-seed" data-val="${k}"></button>
              `).join('')}
            </div>
          </div>
        </div>

        <!-- Alerts & Telegram Switches -->
        <div class="m3-card">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:14px">
            <div>
              <div style="font-size:14px;font-weight:700">Charging &amp; tamper alerts</div>
              <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:2px">Checked on open &amp; widget sync — zero background drain</div>
            </div>
            <button class="m3-switch ${state.alertsOn ? 'on' : ''}" data-act="toggle-alerts" aria-label="Toggle alerts"></button>
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px">
            <div>
              <div style="font-size:14px;font-weight:700">Telegram log mirror</div>
              <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-top:2px">Forward basic HTTP &amp; alert events to your bot</div>
            </div>
            <button class="m3-switch ${state.telegramOn ? 'on' : ''}" data-act="toggle-tg" aria-label="Toggle telegram"></button>
          </div>
        </div>

        <!-- Developer Sub-Screens -->
        <div class="m3-card">
          <div class="card-eyebrow"><span>Developer &amp; research</span><span>Companion 5.4.1</span></div>
          <button class="setting-row-btn" data-act="go-screen" data-val="explorer">
            <div class="control-icon-shape"><span class="material-symbols-rounded">api</span></div>
            <div style="flex:1">
              <div style="font-size:14px;font-weight:700">API Explorer · 138 Endpoints</div>
              <div style="font-size:11.5px;color:var(--md-on-surface-variant)">Live Kong GET runner with token auth</div>
            </div>
            <span class="material-symbols-rounded">chevron_right</span>
          </button>
          <button class="setting-row-btn" style="margin-bottom:0" data-act="go-screen" data-val="security">
            <div class="control-icon-shape" style="color:var(--md-error)"><span class="material-symbols-rounded">shield</span></div>
            <div style="flex:1">
              <div style="font-size:14px;font-weight:700">Security Console</div>
              <div style="font-size:11.5px;color:var(--md-on-surface-variant)">3 interactive shipped vs fixed ECU demos</div>
            </div>
            <span class="material-symbols-rounded">chevron_right</span>
          </button>
        </div>
      </div>
    `;
  }

  function renderGarageScreen() {
    return `
      <div class="screen-enter-axis stagger">
        <div class="top-header">
          <div style="display:flex;align-items:center;gap:10px">
            <button class="icon-tonal-btn" data-act="go-screen" data-val="profile"><span class="material-symbols-rounded">arrow_back</span></button>
            <div>
              <div class="greeting-text">Live account endpoints</div>
              <h1 class="screen-h1">Garage</h1>
            </div>
          </div>
          <span class="sev-pill sev-ok">12 Live</span>
        </div>

        <div class="garage-grid">
          ${GARAGE_FEATURES.map((f, idx) => `
            <button class="garage-tile" data-act="open-garage-item" data-val="${idx}">
              <div class="control-icon-shape" style="width:38px;height:38px">
                <span class="material-symbols-rounded" style="font-size:20px">${f.icon}</span>
              </div>
              <div>
                <div style="font-size:13.5px;font-weight:700">${f.title}</div>
                <div style="font-size:11px;color:var(--md-on-surface-variant);margin-top:2px">${f.sub}</div>
              </div>
            </button>
          `).join('')}
        </div>
      </div>
    `;
  }

  function renderExplorerScreen() {
    const q = state.explorerQuery.trim().toLowerCase();
    const eps = API_ENDPOINTS.filter(e => !q || e.path.toLowerCase().includes(q) || e.group.toLowerCase().includes(q));
    return `
      <div class="screen-enter-axis">
        <div class="top-header">
          <div style="display:flex;align-items:center;gap:10px">
            <button class="icon-tonal-btn" data-act="go-screen" data-val="profile"><span class="material-symbols-rounded">arrow_back</span></button>
            <div>
              <div class="greeting-text">kong2.olaelectric.com</div>
              <h1 class="screen-h1">API Explorer</h1>
            </div>
          </div>
          <span class="sev-pill sev-info">138 routes</span>
        </div>

        <div style="margin-bottom:12px">
          <input class="m3-input" value="${state.explorerQuery}" placeholder="Search path or group…" data-act="exp-search" />
        </div>

        ${eps.map((ep, i) => {
      const mCls = ep.method === 'GET' ? 'sev-ok' : ep.method === 'POST' ? 'sev-info' : 'sev-high';
      const out = state.explorerResults[ep.path];
      return `
            <div class="m3-card" style="padding:14px">
              <div style="display:flex;align-items:center;gap:9px">
                <span class="sev-pill ${mCls}">${ep.method}</span>
                <div style="flex:1;min-width:0">
                  <div style="font-family:var(--font-mono);font-size:11.5px;word-break:break-all">${ep.path}</div>
                  <div style="font-size:10.5px;color:var(--md-on-surface-variant);margin-top:2px">${ep.group}</div>
                </div>
                <button class="slot-open-btn" data-act="run-ep" data-val="${i}">Run</button>
              </div>
              ${out ? `<div style="margin-top:10px;padding:10px;border-radius:12px;background:var(--md-surface-lowest);font-family:var(--font-mono);font-size:10.5px;color:var(--md-primary);line-height:1.45">${out}</div>` : ''}
            </div>
          `;
    }).join('')}
      </div>
    `;
  }

  function renderSecurityScreen() {
    return `
      <div class="screen-enter-axis stagger">
        <div class="top-header">
          <div style="display:flex;align-items:center;gap:10px">
            <button class="icon-tonal-btn" data-act="go-screen" data-val="profile"><span class="material-symbols-rounded">arrow_back</span></button>
            <div>
              <div class="greeting-text">On-device ECU &amp; crypto simulator</div>
              <h1 class="screen-h1">Security Console</h1>
            </div>
          </div>
        </div>

        ${SEC_FINDINGS.map(f => {
      const fixed = !!state.secFixed[f.num];
      const lines = fixed ? f.fixed : f.shipped;
      return `
            <div class="m3-card">
              <div style="display:flex;align-items:center;gap:8px;margin-bottom:6px">
                <span class="sev-pill ${fixed ? 'sev-ok' : 'sev-crit'}">${f.num} · ${fixed ? 'FIXED' : 'SHIPPED'}</span>
                <div style="font-family:var(--font-display);font-size:15px;font-weight:700">${f.title}</div>
              </div>
              <div style="font-size:11.5px;color:var(--md-on-surface-variant);margin-bottom:10px">${f.sub}</div>
              <div style="padding:11px 12px;border-radius:14px;background:var(--md-surface-lowest);font-family:var(--font-mono);font-size:10.5px;color:${fixed ? 'var(--md-primary)' : 'var(--md-error)'};line-height:1.55">
                ${lines.map(l => `<div>${l}</div>`).join('')}
              </div>
              <div class="connected-group" style="margin-top:10px">
                <button class="conn-btn ${!fixed ? 'active mode-hyper' : ''}" data-act="sec-mode" data-val="${f.num}:0">Run shipped</button>
                <button class="conn-btn ${fixed ? 'active' : ''}" data-act="sec-mode" data-val="${f.num}:1">Run fixed</button>
              </div>
              <div style="margin-top:10px;padding:9px 12px;border-radius:12px;background:var(--md-primary-container);color:var(--md-on-primary-container);font-size:11px;font-weight:600">
                ${f.fix}
              </div>
            </div>
          `;
    }).join('')}
      </div>
    `;
  }

  function renderLoginScreen(interactive) {
    return `
      <div class="${interactive ? 'screen-enter' : ''}" style="min-height:100%;display:flex;flex-direction:column;justify-content:center;padding:12px 4px">
        <div style="display:flex;align-items:center;gap:12px;margin-bottom:22px">
          <div class="brand-burst" style="width:54px;height:54px">
            <svg viewBox="0 0 40 40" class="burst-svg"><path class="burst-path" d="M20 1.5 L24.2 5.2 L29.7 4.1 L31.6 9.4 L36.9 11.3 L35.8 16.8 L39.5 21 L35.8 25.2 L36.9 30.7 L31.6 32.6 L29.7 37.9 L24.2 36.8 L20 40.5 L15.8 36.8 L10.3 37.9 L8.4 32.6 L3.1 30.7 L4.2 25.2 L0.5 21 L4.2 16.8 L3.1 11.3 L8.4 9.4 L10.3 4.1 L15.8 5.2 Z"/></svg>
            <span class="material-symbols-rounded brand-glyph" style="font-size:26px">electric_moped</span>
          </div>
          <div>
            <div style="font-family:var(--font-display);font-size:26px;font-weight:700;letter-spacing:-0.03em">Companion</div>
            <div style="font-size:12px;color:var(--md-on-surface-variant)">Independent Ola S1 Client</div>
          </div>
        </div>

        <div class="m3-card" style="padding:22px">
          <div class="card-eyebrow"><span>${state.loginStep === 'phone' ? 'Step 1 of 2 · Sign in' : 'Step 2 of 2 · Verify OTP'}</span></div>
          <div style="font-size:13px;color:var(--md-on-surface-variant);margin-bottom:14px;line-height:1.45">
            ${state.loginStep === 'phone'
        ? 'Sign in with the mobile number registered to your Ola S1 scooter.'
        : `Enter the 6-digit verification code sent to +91 ${state.loginPhone}.`}
          </div>

          ${state.loginStep === 'phone' ? `
            <div style="display:flex;gap:8px;margin-bottom:16px">
              <div style="padding:13px 14px;border-radius:18px;background:var(--md-surface-high);font-weight:700;font-size:13.5px">+91</div>
              <input class="m3-input" value="${state.loginPhone}" maxlength="10" data-act="login-phone" />
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="login-next">
              Send one-time code <span class="material-symbols-rounded" style="font-size:19px">arrow_forward</span>
            </button>
          ` : `
            <div class="otp-grid">
              ${state.loginOtp.split('').map(ch => `<div class="otp-cell filled">${ch}</div>`).join('')}
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="login-verify">
              <span class="material-symbols-rounded" style="font-size:19px">verified</span> Verify &amp; unlock cockpit
            </button>
            <button class="slot-open-btn" style="width:100%;margin-top:10px;padding:9px" data-act="login-back">Change mobile number</button>
          `}
        </div>

        <div style="text-align:center;margin-top:10px">
          <img src="../app/src/main/res/drawable/hero_teal.png" alt="Scooter" style="height:108px;object-fit:contain;filter:drop-shadow(0 12px 16px rgba(0,0,0,0.35))" />
          <div style="font-size:11px;color:var(--md-on-surface-variant);margin-top:10px;line-height:1.45;padding:0 12px">
            Not affiliated with Ola Electric · Speaks Kong API 5.4.1 with local encrypted token storage.
          </div>
        </div>
      </div>
    `;
  }

  function renderWidgetsScreen(interactive) {
    return `
      <div class="${interactive ? 'screen-enter-axis stagger' : ''}">
        <div class="top-header">
          <div style="display:flex;align-items:center;gap:10px">
            <button class="icon-tonal-btn" data-act="go-screen" data-val="home"><span class="material-symbols-rounded">arrow_back</span></button>
            <div>
              <div class="greeting-text">Android 16 System Surfaces</div>
              <h1 class="screen-h1">Widgets &amp; Live</h1>
            </div>
          </div>
          <span class="sev-pill sev-ok">Glance</span>
        </div>

        <div class="widget-showcase-stack">
          <div>
            <div class="card-eyebrow" style="margin-bottom:8px"><span>Android 16 Live Update · Lock Screen</span></div>
            <div class="m3-card m3-card-high" style="margin-bottom:0;border-radius:28px">
              <div class="live-update-head">
                <span class="live-tag"><span class="live-dot"></span> OLA S1 PRO · CHARGING</span>
                <span class="tabular" style="font-size:12px;font-weight:700">18 min left</span>
              </div>
              <div style="display:flex;justify-content:space-between;align-items:baseline">
                <span style="font-family:var(--font-display);font-size:20px;font-weight:700" class="tabular">${state.soc}% → ${state.chargeLimit}%</span>
                <span style="font-size:12px;color:var(--md-on-surface-variant)">11.2 kW · Indiranagar</span>
              </div>
              ${renderLinearWavy(state.soc, true)}
            </div>
          </div>

          <div>
            <div class="card-eyebrow" style="margin-bottom:8px"><span>4×2 Material You Pill Widget</span></div>
            <div class="glance-widget-4x2">
              <div>
                <div style="font-size:11px;font-weight:700;opacity:0.8">OLA S1 PRO GEN 2</div>
                <div style="font-family:var(--font-display);font-size:34px;font-weight:700;line-height:1.05;margin-top:4px" class="tabular">${state.soc}%</div>
                <div style="font-size:12.5px;font-weight:600;margin-top:2px">${MODE_META[state.mode].range} km · ${state.locked ? 'Locked' : 'Unlocked'}</div>
              </div>
              <div style="display:flex;align-items:center;gap:8px">
                <img src="${MODE_META[state.mode].img}" style="height:68px;object-fit:contain" alt="" />
                <button class="detached-fab ${!state.locked ? 'unlocked' : ''}" style="width:48px;height:48px;border-radius:18px" data-act="toggle-lock">
                  <span class="material-symbols-rounded" style="font-size:22px">${state.locked ? 'lock' : 'lock_open'}</span>
                </button>
              </div>
            </div>
          </div>

          <div>
            <div class="card-eyebrow" style="margin-bottom:8px"><span>2×2 Expressive Shapes (Clover &amp; Circle)</span></div>
            <div class="glance-row-2x2">
              <div class="glance-clover">
                <div style="display:flex;justify-content:space-between;align-items:center">
                  <span class="material-symbols-rounded">electric_moped</span>
                  <span style="font-size:10px;font-weight:800">${state.mode}</span>
                </div>
                <div>
                  <div style="font-family:var(--font-display);font-size:34px;font-weight:700;line-height:1" class="tabular">${state.soc}%</div>
                  <div style="font-size:11.5px;font-weight:600;opacity:0.82;margin-top:4px">${MODE_META[state.mode].range} km left</div>
                </div>
              </div>
              <div class="glance-pill-widget">
                <span class="material-symbols-rounded" style="font-size:26px;margin-bottom:4px">bolt</span>
                <div style="font-family:var(--font-display);font-size:26px;font-weight:700;line-height:1" class="tabular">11.2 kW</div>
                <div style="font-size:11px;font-weight:600;opacity:0.82;margin-top:5px">18m to ${state.chargeLimit}%</div>
              </div>
            </div>
          </div>

          <div>
            <div class="card-eyebrow" style="margin-bottom:8px"><span>Quick Settings Tiles · Android 16 Shade</span></div>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
              <div style="padding:12px 14px;border-radius:24px;background:var(--md-primary);color:var(--md-on-primary);display:flex;align-items:center;gap:10px">
                <span class="material-symbols-rounded">lock</span>
                <div><div style="font-size:12px;font-weight:700">Ola S1 Pro</div><div style="font-size:10.5px;opacity:0.84">${state.locked ? 'Locked' : 'Unlocked'}</div></div>
              </div>
              <div style="padding:12px 14px;border-radius:24px;background:var(--md-surface-high);color:var(--md-on-surface);display:flex;align-items:center;gap:10px">
                <span class="material-symbols-rounded" style="color:var(--md-primary)">luggage</span>
                <div><div style="font-size:12px;font-weight:700">Pop Trunk</div><div style="font-size:10.5px;color:var(--md-on-surface-variant)">34L Boot</div></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  function renderScreenById(id, interactive) {
    switch (id) {
      case 'home': return renderHomeScreen(interactive);
      case 'energy': return renderEnergyScreen(interactive);
      case 'rides': return renderRidesScreen(interactive);
      case 'tweaks': return renderTweaksScreen(interactive);
      case 'profile': return renderProfileScreen(interactive);
      case 'garage': return renderGarageScreen();
      case 'explorer': return renderExplorerScreen();
      case 'security': return renderSecurityScreen();
      case 'login': return renderLoginScreen(interactive);
      case 'widgets': return renderWidgetsScreen(interactive);
      default: return renderHomeScreen(interactive);
    }
  }

  // ---- Phone Device Shell Renderer ----
  function renderPhoneShell(screenId, interactive) {
    const showNav = ['home', 'energy', 'rides', 'tweaks', 'profile'].includes(screenId);
    const showFab = screenId === 'home' || screenId === 'energy';
    const tabs = [
      ['home', 'Home', 'home'],
      ['energy', 'Energy', 'bolt'],
      ['rides', 'Rides', 'timeline'],
      ['tweaks', 'Tweaks', 'tune'],
      ['profile', 'Profile', 'person'],
    ];

    return `
      <div class="phone-bezel">
        <div class="phone-screen">
          <div class="status-bar">
            <span class="tabular">15:52</span>
            <div class="camera-hole"></div>
            <div class="status-icons">
              <span class="material-symbols-rounded">signal_cellular_alt</span>
              <span class="material-symbols-rounded">wifi</span>
              <span class="material-symbols-rounded">battery_5_bar</span>
            </div>
          </div>

          ${interactive ? `
            <div class="live-update-pill ${state.liveUpdateVisible ? 'visible' : ''}">
              <div class="live-update-head">
                <span class="live-tag"><span class="live-dot"></span> LIVE UPDATE · CHARGING</span>
                <button class="slot-open-btn" style="padding:2px 8px;font-size:10px" data-act="toggle-live-pill">Hide</button>
              </div>
              <div style="display:flex;justify-content:space-between;font-size:12.5px;font-weight:700">
                <span>Ola S1 Pro · ${state.soc}% → ${state.chargeLimit}%</span>
                <span style="color:var(--md-primary)">11.2 kW</span>
              </div>
              ${renderLinearWavy(state.soc, true)}
            </div>
          ` : ''}

          <div class="screen-viewport ${showNav ? '' : 'no-nav-pad'}">
            ${renderScreenById(screenId, interactive)}
          </div>

          ${showNav ? `
            <div class="floating-nav-wrap">
              <nav class="floating-toolbar" aria-label="Bottom Navigation">
                ${tabs.map(([id, lbl, icon]) => `
                  <button class="nav-item ${screenId === id ? 'active' : ''}" data-act="go-screen" data-val="${id}">
                    <span class="nav-pill-bg"></span>
                    <span class="material-symbols-rounded ${screenId === id ? '' : 'outlined'}">${icon}</span>
                    <span class="nav-lbl">${lbl}</span>
                  </button>
                `).join('')}
              </nav>
              ${showFab ? `
                <button class="detached-fab ${!state.locked ? 'unlocked' : ''}" data-act="toggle-lock" title="Quick Lock / Unlock">
                  <span class="material-symbols-rounded">${state.locked ? 'lock' : 'lock_open'}</span>
                </button>
              ` : ''}
            </div>
          ` : ''}

          ${interactive ? `
            <div class="m3-toast ${state.toast ? 'show' : ''}">
              <span class="material-symbols-rounded" style="font-size:18px;color:var(--md-primary)">check_circle</span>
              <span>${state.toast || ''}</span>
            </div>

            <div class="sheet-backdrop ${state.sheet ? 'open' : ''}" data-act="close-sheet">
              <div class="m3-sheet" onclick="event.stopPropagation()">
                <div class="sheet-handle"></div>
                ${state.sheet ? `
                  <div style="font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:0.08em;color:var(--md-primary)">${state.sheet.subtitle}</div>
                  <div style="font-family:var(--font-display);font-size:21px;font-weight:700;margin:2px 0 12px">${state.sheet.title}</div>
                  ${state.sheet.html}
                ` : ''}
              </div>
            </div>
          ` : ''}

          <div class="gesture-bar"></div>
        </div>
      </div>
    `;
  }

  // ---- Main Views ----
  function renderPrototypeView() {
    const flowTriggers = [
      ['home', 'Home Cockpit', 'Dynamic Drive Mode hero, wavy gauge & shape-morphing controls', 'home'],
      ['energy', 'Energy & Charging', 'Animated wavy arc/bar, thick slider & Split Button schedule', 'bolt'],
      ['rides', 'Rides & Eco Impact', 'Scalloped PB trophy, interactive 7-day bars & route bottom sheet', 'timeline'],
      ['tweaks', 'Sola WiFi-CAN', 'Live gRPC :50005 telemetry, 17-char VIN decoder & 1,264 signals', 'tune'],
      ['profile', 'Profile & Dynamic You', 'Live Material You seed switcher, alerts & developer hub', 'person'],
      ['garage', 'Garage (12 Live APIs)', 'Shared-axis push into 12 live Ola endpoints with JSON inspector', 'garage'],
      ['security', 'Security Console', '3 real SolaEngine findings with interactive Shipped vs Fixed diff', 'shield'],
      ['explorer', 'API Explorer (138)', 'Searchable Kong endpoint runner with live response viewer', 'api'],
      ['login', 'Phone + OTP Flow', 'Smooth 2-step onboarding into unlocked Home cockpit', 'login'],
      ['widgets', 'Android 16 Widgets', 'Glance 4×2 pill, 2×2 clover/circle & Lock Screen Live Update', 'widgets'],
    ];

    return `
      <section class="proto-layout">
        <div class="phone-stage">
          ${renderPhoneShell(state.screen, true)}
        </div>

        <aside class="proto-sidebar">
          <div class="side-card">
            <h2>Interactive Screens &amp; Flows</h2>
            <p>Tap directly inside the Pixel 9 Pro frame or jump to any screen below. Every control, drive mode, wavy charging indicator, slider, bottom sheet, and Dynamic Color seed is live.</p>
            <div class="flow-btn-grid">
              ${flowTriggers.map(([id, title, desc, icon]) => `
                <button class="flow-chip-btn ${state.screen === id ? 'active' : ''}" data-act="go-screen" data-val="${id}">
                  <span class="material-symbols-rounded">${icon}</span>
                  <span>
                    <span class="flow-chip-title">${title}</span>
                    <span class="flow-chip-desc">${desc}</span>
                  </span>
                </button>
              `).join('')}
            </div>
          </div>

          <div class="side-card">
            <h2>Material 3 Expressive Upgrades</h2>
            <div class="flow-checklist">
              <div class="check-row"><span class="check-pill"><span class="material-symbols-rounded">check</span></span><span><strong>Floating Toolbar + Detached FAB</strong> replaces the flat edge-to-edge bottom bar with spring-gliding indicator pills.</span></div>
              <div class="check-row"><span class="check-pill"><span class="material-symbols-rounded">check</span></span><span><strong>Wavy Progress Indicators</strong> animate live sine waves on active charging rings &amp; Android 16 Live Updates.</span></div>
              <div class="check-row"><span class="check-pill"><span class="material-symbols-rounded">check</span></span><span><strong>Shape Morphing &amp; Connected Groups</strong> morph drive modes and controls smoothly between squircles and pills.</span></div>
              <div class="check-row"><span class="check-pill"><span class="material-symbols-rounded">check</span></span><span><strong>True HCT Tonal Elevation</strong> eliminates noisy 1dp box borders using stepped Material You surface containers.</span></div>
            </div>
          </div>
        </aside>
      </section>
    `;
  }

  function renderGalleryView() {
    const secondary = state.gallerySet === 'secondary';
    const slots = secondary ? [
      ['login', '07 · Phone + OTP Onboarding'],
      ['garage', '08 · Garage · 12 Live Features'],
      ['security', '09 · Security Console Simulator'],
    ] : [
      ['home', '01 · Home Cockpit'],
      ['energy', '02 · Energy & Charging'],
      ['rides', '03 · Rides & Eco Story'],
      ['tweaks', '04 · Tweaks & Sola CAN'],
      ['profile', '05 · Profile & Dynamic You'],
      ['widgets', '06 · Android 16 Widgets & Live'],
    ];
    return `
      <section>
        <div class="gallery-header">
          <div>
            <h1>Ola Companion · Material 3 Expressive Gallery</h1>
            <p>All flagship Android 16 screens rendered side-by-side with live HCT Dynamic Color (${state.seed.toUpperCase()} · ${state.theme.toUpperCase()}).</p>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap">
            <button class="slot-open-btn" style="padding:8px 14px" data-act="gallery-sub" data-val="garage">Inspect Garage</button>
            <button class="slot-open-btn" style="padding:8px 14px" data-act="gallery-sub" data-val="security">Inspect Security Console</button>
            <button class="slot-open-btn" style="padding:8px 14px" data-act="gallery-sub" data-val="login">Inspect Login Flow</button>
          </div>
        </div>
        <div class="gallery-grid">
          ${slots.map(([id, title]) => `
            <div class="gallery-slot">
              <div class="gallery-slot-meta">
                <span class="slot-title">${title}</span>
                <button class="slot-open-btn" data-act="open-in-proto" data-val="${id}">Play Flow →</button>
              </div>
              ${renderPhoneShell(id, false)}
            </div>
          `).join('')}
        </div>
      </section>
    `;
  }

  function renderSpecView() {
    const swatches = [
      ['Primary', 'var(--md-primary)', 'var(--md-on-primary)', 'CTA, Active Mode, Wavy Arc'],
      ['Primary Container', 'var(--md-primary-container)', 'var(--md-on-primary-container)', 'Hero, Active Bento, Trophy'],
      ['Secondary Container', 'var(--md-secondary-container)', 'var(--md-on-secondary-container)', 'Nav Indicator Pill, Chips'],
      ['Tertiary Container', 'var(--md-tertiary-container)', 'var(--md-on-tertiary-container)', 'Savings, Garage, Trunk'],
      ['Surface', 'var(--md-surface)', 'var(--md-on-surface)', 'App Canvas Backdrop'],
      ['Surface Container', 'var(--md-surface-container)', 'var(--md-on-surface)', 'Default Tonal Card'],
      ['Surface High', 'var(--md-surface-high)', 'var(--md-on-surface)', 'Floating Toolbar & Tiles'],
      ['Surface Highest', 'var(--md-surface-highest)', 'var(--md-on-surface)', 'Inputs, Tracks, Live Pill'],
      ['Error Container', 'var(--md-error-container)', 'var(--md-on-error-container)', 'Critical Faults & Shipped'],
    ];

    return `
      <section class="spec-grid">
        <div class="spec-card">
          <h3>Material You Dynamic Color Roles (HCT)</h3>
          <p>Switch Wallpaper Seed or Light/Dark in the top bar to watch all 9 core surface and accent container roles adapt without breaking contrast.</p>
          <div class="token-swatch-grid">
            ${swatches.map(([name, bg, fg, use]) => `
              <div class="swatch" style="background:${bg};color:${fg}">
                <span>${name}</span>
                <small>${use}</small>
              </div>
            `).join('')}
          </div>
        </div>

        <div class="spec-card">
          <h3>Expressive Shape Morphing &amp; Motion</h3>
          <p>Tap any shape below to experience Material 3 Expressive spatial spring physics (overshoot + corner morphing) used across Ola Companion.</p>
          <div class="shape-playground">
            <button class="shape-demo" data-act="toggle-morph">
              <div class="morph-box"><span class="material-symbols-rounded">lock</span></div>
              <span>Squircle → Pill</span>
            </button>
            <button class="shape-demo" data-act="toggle-morph">
              <div class="morph-box shape-clover"><span class="material-symbols-rounded">luggage</span></div>
              <span>Clover Tile</span>
            </button>
            <button class="shape-demo" data-act="toggle-morph">
              <div class="morph-box shape-burst">
                <svg viewBox="0 0 100 100" style="position:absolute;inset:0;width:100%;height:100%"><path fill="var(--md-primary)" d="M50 3 L60 11 L73 9 L79 21 L91 27 L89 40 L97 50 L89 60 L91 73 L79 79 L73 91 L60 89 L50 97 L40 89 L27 91 L21 79 L9 73 L11 60 L3 50 L11 40 L9 27 L21 21 L27 9 L40 11 Z"/></svg>
                <span class="material-symbols-rounded" style="position:relative">emoji_events</span>
              </div>
              <span>12-Lobe Burst</span>
            </button>
            <button class="shape-demo" data-act="toggle-morph">
              <div class="morph-box shape-pill"><span class="material-symbols-rounded">bolt</span></div>
              <span>Expressive Pill</span>
            </button>
          </div>
          <div style="margin-top:18px">
            <div class="card-eyebrow"><span>Wavy Progress Live Sample</span><span>11.2 kW</span></div>
            ${renderLinearWavy(78, true)}
          </div>
        </div>

        <div class="spec-card" style="grid-column: 1 / -1">
          <h3>Jetpack Compose Material3 1.4+ Implementation Map</h3>
          <p>Direct 1:1 upgrade map from the current Ola Companion Kotlin files to official Google Material 3 Expressive Compose APIs.</p>
          <table class="compose-table">
            <thead>
              <tr><th>Current App Component</th><th>Material 3 Expressive Upgrade</th><th>Official Compose API</th></tr>
            </thead>
            <tbody>
              <tr><td><code>OlaColors</code> static palette in <code>Theme.kt</code></td><td>Dynamic Wallpaper Color + HCT tonal fallback</td><td><code>MaterialExpressiveTheme</code> + <code>dynamicDarkColorScheme()</code></td></tr>
              <tr><td>Edge-to-edge <code>BottomBar</code> in <code>MainActivity.kt</code></td><td>Floating pill toolbar + detached Lock/Unlock FAB</td><td><code>HorizontalFloatingToolbar</code> + <code>ToggleFloatingActionButton</code></td></tr>
              <tr><td>Static <code>RadialGauge</code> in <code>Kit.kt</code></td><td>Animated sine-wave charging progress arc</td><td><code>CircularWavyProgressIndicator</code> + <code>LinearWavyProgressIndicator</code></td></tr>
              <tr><td><code>DriveMode</code> pill row in <code>HomeScreen.kt</code></td><td>Spring-expanding connected button group</td><td><code>ButtonGroup</code> + <code>ToggleButton</code> with shape morph</td></tr>
              <tr><td>Custom Canvas slider in <code>EnergyScreen.kt</code></td><td>Thick track slider with vertical handle + value bubble</td><td>M3 Expressive <code>Slider</code> (stop indicators + label)</td></tr>
              <tr><td><code>StoryCard</code> in <code>RidesScreen.kt</code></td><td>Rotating 12-lobe cookie milestone badge</td><td><code>MaterialShapes.Cookie12Sided.toShape()</code></td></tr>
              <tr><td><code>widget_scooter.xml</code> RemoteViews</td><td>Material You dynamic Glance 4×2 &amp; 2×2 widgets</td><td><code>androidx.glance:glance-material3</code></td></tr>
            </tbody>
          </table>
        </div>
      </section>
    `;
  }

  // ---- Toast Helper ----
  let toastTimer = null;
  function showToast(msg) {
    state.toast = msg;
    render();
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      state.toast = null;
      const el = document.querySelector('.m3-toast');
      if (el) el.classList.remove('show');
    }, 2400);
  }

  // ---- Master Render ----
  function syncRootAttributes() {
    document.documentElement.dataset.theme = state.theme;
    document.documentElement.dataset.seed = state.seed;

    document.querySelectorAll('.view-tab').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.view === state.view);
    });
    document.querySelectorAll('.studio-controls .seed-dot').forEach(dot => {
      dot.classList.toggle('active', dot.dataset.seed === state.seed);
    });
    const icon = document.getElementById('themeToggleIcon');
    const txt = document.getElementById('themeToggleText');
    if (icon) icon.textContent = state.theme === 'dark' ? 'dark_mode' : 'light_mode';
    if (txt) txt.textContent = state.theme === 'dark' ? 'Dark' : 'Light';
  }

  function render() {
    syncRootAttributes();
    const root = document.getElementById('studioMain');
    if (state.view === 'prototype') root.innerHTML = renderPrototypeView();
    else if (state.view === 'gallery') root.innerHTML = renderGalleryView();
    else root.innerHTML = renderSpecView();
  }

  // ---- Event Delegation ----
  document.addEventListener('click', e => {
    const viewBtn = e.target.closest('.view-tab');
    if (viewBtn) {
      state.view = viewBtn.dataset.view;
      render();
      return;
    }

    const topSeed = e.target.closest('.studio-controls .seed-dot');
    if (topSeed) {
      state.seed = topSeed.dataset.seed;
      render();
      return;
    }

    if (e.target.closest('#themeToggleBtn')) {
      state.theme = state.theme === 'dark' ? 'light' : 'dark';
      render();
      return;
    }

    const el = e.target.closest('[data-act]');
    if (!el) return;
    const act = el.dataset.act;
    const val = el.dataset.val;

    switch (act) {
      case 'go-screen':
        state.screen = val;
        state.sheet = null;
        render();
        break;
      case 'go-widgets':
        state.screen = 'widgets';
        render();
        break;
      case 'open-in-proto':
      case 'gallery-sub':
        state.view = 'prototype';
        state.screen = val;
        render();
        break;
      case 'set-mode':
        state.mode = val;
        showToast(`Ride mode switched to ${val} · ${MODE_META[val].range} km range`);
        break;
      case 'toggle-lock':
        state.locked = !state.locked;
        showToast(state.locked ? 'Scooter locked & tamper guard armed' : 'Scooter unlocked · ready to ride');
        break;
      case 'toggle-trunk':
        state.trunkOpen = !state.trunkOpen;
        showToast(state.trunkOpen ? 'Trunk unlatched (34L boot open)' : 'Trunk marked closed');
        break;
      case 'trigger-find':
        state.finding = true;
        showToast('Find my Ola: horn & headlamps pulsing');
        setTimeout(() => { state.finding = false; render(); }, 2800);
        break;
      case 'toggle-charge':
        state.charging = !state.charging;
        showToast(state.charging ? 'Fast charging resumed · 11.2 kW' : 'Charging session paused');
        break;
      case 'toggle-live-pill':
        state.liveUpdateVisible = !state.liveUpdateVisible;
        render();
        break;
      case 'set-limit':
        state.chargeLimit = Number(val);
        showToast(`Charge limit capped at ${state.chargeLimit}%`);
        break;
      case 'open-charge-schedule':
        state.sheet = {
          subtitle: 'Smart Charging',
          title: 'Off-Peak Charge Schedule',
          html: `
            <div class="m3-card" style="margin-bottom:10px">
              <div style="font-size:13.5px;font-weight:700">Night Saver · 11:00 PM – 06:00 AM</div>
              <div style="font-size:12px;color:var(--md-on-surface-variant);margin-top:4px">Automatically charges to ${state.chargeLimit}% at lower BESCOM off-peak tariff.</div>
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="close-sheet">Done</button>
          `,
        };
        render();
        break;
      case 'select-day':
        state.selectedDay = Number(val);
        render();
        break;
      case 'open-ride': {
        const r = RECENT_RIDES.find(x => x.id === val);
        if (!r) break;
        state.sheet = {
          subtitle: r.label,
          title: r.route,
          html: `
            <div class="impact-grid" style="margin-bottom:12px">
              <div class="impact-tile"><div class="impact-val">${r.km} km</div><div class="impact-lbl">Distance</div></div>
              <div class="impact-tile"><div class="impact-val">${r.avg} km/h</div><div class="impact-lbl">Avg speed</div></div>
              <div class="impact-tile"><div class="impact-val">${r.eff}</div><div class="impact-lbl">Wh/km</div></div>
            </div>
            <div class="savings-banner" style="margin-bottom:14px">
              <span>Regen recovered: ${r.regen}</span>
              <span>Mode: ${r.mode}</span>
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="close-sheet">Close summary</button>
          `,
        };
        render();
        break;
      }
      case 'open-sola-live':
        state.sheet = {
          subtitle: 'wifican.WifiCanRpc · :50005',
          title: 'Sola Live Bus Stream',
          html: `
            <div style="padding:12px;border-radius:16px;background:var(--md-surface-lowest);font-family:var(--font-mono);font-size:11px;color:var(--md-primary);line-height:1.65;margin-bottom:12px">
              <div>0x168 BMS_Pack_SoC      = 84.0 %</div>
              <div>0x170 BMS_Cell_Min/Max  = 3984 / 3990 mV</div>
              <div>0x174 BMS_Pack_Temp     = 31.4 °C</div>
              <div>0x114 VCU_Mode_Status   = ${state.mode}</div>
              <div>0x208 MCU_Bus_Voltage   = 52.8 V</div>
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="close-sheet">Close CAN stream</button>
          `,
        };
        render();
        break;
      case 'cycle-vin': {
        const samples = ['P53AW24G9R0048219', 'P53BS25K1S0019284', 'P53AU24C4R0088120', 'P53BH25M7S0004411'];
        const nextIdx = (samples.indexOf(state.vinInput) + 1) % samples.length;
        state.vinInput = samples[nextIdx];
        render();
        break;
      }
      case 'set-refcat':
        state.refCat = val;
        state.refQuery = '';
        render();
        break;
      case 'set-theme':
        state.theme = val;
        render();
        break;
      case 'set-seed':
        state.seed = val;
        render();
        break;
      case 'toggle-alerts':
        state.alertsOn = !state.alertsOn;
        showToast(state.alertsOn ? 'Charging & tamper alerts enabled' : 'Alerts muted');
        break;
      case 'toggle-tg':
        state.telegramOn = !state.telegramOn;
        showToast(state.telegramOn ? 'Telegram log mirror enabled' : 'Telegram mirror disabled');
        break;
      case 'open-garage-item': {
        const f = GARAGE_FEATURES[Number(val)];
        if (!f) break;
        state.sheet = {
          subtitle: f.path,
          title: f.title,
          html: `
            <div style="display:flex;flex-direction:column;gap:8px;margin-bottom:14px">
              ${Object.entries(f.sample).map(([k, v]) => `
                <div style="display:flex;justify-content:space-between;padding:10px 12px;border-radius:14px;background:var(--md-surface-high);font-size:12.5px">
                  <span style="color:var(--md-on-surface-variant)">${k}</span>
                  <span style="font-weight:700;font-family:var(--font-mono)">${v}</span>
                </div>
              `).join('')}
            </div>
            <button class="split-primary" style="width:100%;border-radius:var(--shape-pill)" data-act="close-sheet">Close</button>
          `,
        };
        render();
        break;
      }
      case 'run-ep': {
        const ep = API_ENDPOINTS[Number(val)];
        if (!ep) break;
        state.explorerResults[ep.path] = ep.resp;
        render();
        break;
      }
      case 'sec-mode': {
        const [num, flag] = val.split(':');
        state.secFixed[num] = flag === '1';
        render();
        break;
      }
      case 'login-next':
        state.loginStep = 'otp';
        showToast('OTP sent to +91 ' + state.loginPhone);
        break;
      case 'login-back':
        state.loginStep = 'phone';
        render();
        break;
      case 'login-verify':
        state.loginStep = 'phone';
        state.screen = 'home';
        showToast('Signed in · Ola S1 Pro Gen 2 synced');
        break;
      case 'close-sheet':
        state.sheet = null;
        render();
        break;
      case 'toggle-morph':
        el.classList.toggle('morphed');
        break;
    }
  });

  document.addEventListener('input', e => {
    const act = e.target.dataset.act;
    if (!act) return;
    if (act === 'slide-limit') {
      state.chargeLimit = Number(e.target.value);
      render();
    } else if (act === 'vin-input') {
      state.vinInput = e.target.value.toUpperCase();
      render();
      const inp = document.querySelector('[data-act="vin-input"]');
      if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
    } else if (act === 'ref-search') {
      state.refQuery = e.target.value;
      render();
      const inp = document.querySelector('[data-act="ref-search"]');
      if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
    } else if (act === 'exp-search') {
      state.explorerQuery = e.target.value;
      render();
      const inp = document.querySelector('[data-act="exp-search"]');
      if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
    } else if (act === 'login-phone') {
      state.loginPhone = e.target.value.replace(/\D/g, '').slice(0, 10);
    }
  });

  // ---- URL Query Params for Automated High-DPI Showcase Captures ----
  const params = new URLSearchParams(window.location.search);
  if (params.get('view')) state.view = params.get('view');
  if (params.get('theme')) state.theme = params.get('theme');
  if (params.get('seed')) state.seed = params.get('seed');
  if (params.get('screen')) state.screen = params.get('screen');
  if (params.get('mode')) state.mode = params.get('mode').toUpperCase();
  if (params.get('set')) state.gallerySet = params.get('set');

  render();
})();
