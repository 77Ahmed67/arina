/* ليزر أرينا AR — Vercel-ready Web Edition
 * Optional: Replace null with your Firebase Web config object to enable cross-device online rooms & global leaderboard.
 * By default, rooms sync live across browser tabs via BroadcastChannel and progress persists in localStorage.
 */
const FIREBASE_CONFIG = null;

const WEAPONS = [
  { id: 'viper', name: 'Viper', cat: 'رشاش خفيف سريع', dmg: 22, rate: 150, heat: 0.08, recoil: 10, acc: 82, freq: 880, price: 0, color: '#00E5FF' },
  { id: 'hornet', name: 'Hornet', cat: 'مسدس ليزر تكتيكي', dmg: 30, rate: 260, heat: 0.11, recoil: 14, acc: 88, freq: 1120, price: 0, color: '#B4FF39' },
  { id: 'kodiak', name: 'Kodiak', cat: 'مدفع نبضات ثقيل', dmg: 54, rate: 460, heat: 0.22, recoil: 26, acc: 74, freq: 320, price: 420, color: '#FF3D6E' },
  { id: 'stingray', name: 'Stingray', cat: 'بندقية قناص حرارية', dmg: 82, rate: 700, heat: 0.30, recoil: 32, acc: 97, freq: 640, price: 680, color: '#A855F7' },
  { id: 'piranha', name: 'Piranha', cat: 'شوزن بلازما قريب المدى', dmg: 64, rate: 520, heat: 0.25, recoil: 28, acc: 68, freq: 240, price: 540, color: '#FFB800' },
];

const SCOPES = [
  { id: 'none', name: 'بدون منظار', bonus: 'تصويب قياسي' },
  { id: 'red_dot', name: 'نقطة حمراء', bonus: '+6% دقة' },
  { id: 'holo_x2', name: 'هولو 2x', bonus: 'تكبير +12%' },
  { id: 'thermal_x4', name: 'حراري 4x', bonus: 'كشف نقاط الضعف' },
];
const MUZZLES = [
  { id: 'none', name: 'قياسي', bonus: 'بدون تعديل' },
  { id: 'suppressor', name: 'كاتم صوت', bonus: '-25% ارتداد' },
  { id: 'compensator', name: 'معوّض نبض', bonus: '-18% حرارة' },
];
const LASERS = [
  { id: 'none', name: 'بدون ليزر', bonus: 'قياسي' },
  { id: 'cyan_dot', name: 'ليزر سيان', bonus: 'توجيه سريع' },
  { id: 'pulse_beam', name: 'شعاع نبضي', bonus: '+10% ضرر' },
];
const SKINS = [
  { id: 'obsidian', name: 'أوبسيديان', body: '#1F2937', accent: '#00E5FF' },
  { id: 'cyan_pulse', name: 'نبض سيان', body: '#0A4D68', accent: '#00E5FF' },
  { id: 'crimson_viper', name: 'قرمزي ناري', body: '#5A1128', accent: '#FF3D6E' },
  { id: 'lime_volt', name: 'فولت لايم', body: '#2B4110', accent: '#B4FF39' },
  { id: 'gold_apex', name: 'ذهبي أسطوري', body: '#5E4300', accent: '#FFB800' },
];
const POWERUPS = [
  { id: 'cooldown', name: 'جهاز التبريد', desc: 'يبرد السلاح فوراً لإطلاق متواصل', cd: 12, color: '#00E5FF' },
  { id: 'flashbang', name: 'قنبلة الوميض', desc: 'تشوش الخصوم وتشل الدرونز 4 ثوانٍ', cd: 16, color: '#FFB800' },
  { id: 'smoke', name: 'قنبلة الدخان', desc: 'سحابة تمويه تمنع الإصابات 5 ثوانٍ', cd: 18, color: '#94A3B8' },
  { id: 'regen_shield', name: 'درع وتجديد الصحة', desc: 'يستعيد الطاقة سريعاً ويفعل درع حماية', cd: 20, color: '#B4FF39' },
];
const RARITIES = [
  { id: 'common', name: 'عادي', color: '#94A3B8', price: 120, unlock: 12, coins: [90, 170], desc: 'فرصة جيدة للعملات والترقيات الأساسية' },
  { id: 'rare', name: 'نادر', color: '#38BDF8', price: 260, unlock: 32, coins: [210, 340], desc: 'فرصة عالية لفتح سلاح جديد أو ترقية' },
  { id: 'epic', name: 'ملحمي', color: '#A855F7', price: 520, unlock: 60, coins: [380, 620], desc: '60% لفتح سلاح غير مملوك + عملات وفيرة' },
  { id: 'legendary', name: 'أسطوري', color: '#FFB800', price: 950, unlock: 88, coins: [700, 1200], desc: '88% لفتح سلاح نادر + أكبر مكافأة' },
];

const STORAGE_KEY = 'laser_arena_ar_profile_v1';
const ROOMS_STORAGE_KEY = 'laser_arena_ar_rooms_v1';
const TAB_UID_KEY = 'laser_arena_ar_tab_uid_v1';
const ROOM_CHANNEL = typeof BroadcastChannel !== 'undefined' ? new BroadcastChannel('laser_arena_rooms') : null;

function getOrCreateTabUid() {
  const gen = () => 't_' + Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-4);
  try {
    let id = sessionStorage.getItem(TAB_UID_KEY);
    if (!id) {
      id = gen();
      sessionStorage.setItem(TAB_UID_KEY, id);
    }
    return id;
  } catch {
    return gen();
  }
}

const TAB_UID = getOrCreateTabUid();

function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

const weaponById = (id) => WEAPONS.find((w) => w.id === id) || WEAPONS[0];
const skinById = (id) => SKINS.find((s) => s.id === id) || SKINS[0];
const powerUpById = (id) => POWERUPS.find((p) => p.id === id) || POWERUPS[0];
const rankForLevel = (lv) => lv >= 20 ? 'أسطورة الأرينا' : lv >= 15 ? 'قائد نخبة' : lv >= 10 ? 'قناص محترف' : lv >= 6 ? 'صياد متقدم' : lv >= 3 ? 'مقاتل' : 'مبتدئ';
const levelFromXp = (xp) => Math.min(999, 1 + Math.floor(Math.max(0, Number(xp) || 0) / 350));
const epochDay = () => Math.floor(Date.now() / 86400000);
const defaultWeaponCfg = () => ({ level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' });

function defaultProfile() {
  return {
    uid: 'p_' + Math.random().toString(36).slice(2, 10),
    displayName: 'مقاتل الليزر',
    xp: 0,
    coins: 300,
    wins: 0,
    kills: 0,
    bestWave: 0,
    primary: 'viper',
    secondary: 'hornet',
    powerUp: 'cooldown',
    owned: ['viper', 'hornet'],
    configs: {
      viper: defaultWeaponCfg(),
      hornet: defaultWeaponCfg(),
    },
    boxes: { common: 1, rare: 0, epic: 0, legendary: 0 },
    dailyClaimDay: 0,
    history: [],
  };
}

let state = loadProfile();
let pendingSafetyAction = null;
let gunsmithDraft = null;
let activeRoom = null;
let roomStore = loadRooms();
let audioCtx = null;

function toNonNegInt(val, fallback = 0) {
  const n = Math.floor(Number(val));
  return Number.isFinite(n) && n >= 0 ? n : fallback;
}

function normalizeWeaponCfg(raw) {
  const base = defaultWeaponCfg();
  if (!raw || typeof raw !== 'object') return base;
  const lv = Math.floor(Number(raw.level));
  return {
    level: Number.isFinite(lv) ? Math.max(1, Math.min(10, lv)) : 1,
    scope: SCOPES.some((s) => s.id === raw.scope) ? raw.scope : 'none',
    muzzle: MUZZLES.some((m) => m.id === raw.muzzle) ? raw.muzzle : 'none',
    laser: LASERS.some((l) => l.id === raw.laser) ? raw.laser : 'none',
    skin: SKINS.some((s) => s.id === raw.skin) ? raw.skin : 'obsidian',
  };
}

function loadProfile() {
  const base = defaultProfile();
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return base;
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object') return base;

    const validWeaponIds = new Set(WEAPONS.map((w) => w.id));
    const ownedSet = new Set(['viper', 'hornet']);
    if (Array.isArray(parsed.owned)) {
      parsed.owned.forEach((id) => {
        if (validWeaponIds.has(id)) ownedSet.add(id);
      });
    }
    const owned = Array.from(ownedSet);

    const configs = {};
    const rawConfigs = parsed.configs && typeof parsed.configs === 'object' ? parsed.configs : {};
    owned.forEach((id) => {
      configs[id] = normalizeWeaponCfg(rawConfigs[id]);
    });

    const rawBoxes = parsed.boxes && typeof parsed.boxes === 'object' ? parsed.boxes : {};
    const boxes = {
      common: toNonNegInt(rawBoxes.common, base.boxes.common),
      rare: toNonNegInt(rawBoxes.rare, 0),
      epic: toNonNegInt(rawBoxes.epic, 0),
      legendary: toNonNegInt(rawBoxes.legendary, 0),
    };

    const primary = ownedSet.has(parsed.primary) ? parsed.primary : 'viper';
    const secondary = ownedSet.has(parsed.secondary) ? parsed.secondary : 'hornet';
    const powerUp = POWERUPS.some((p) => p.id === parsed.powerUp) ? parsed.powerUp : 'cooldown';
    const displayName = typeof parsed.displayName === 'string' && parsed.displayName.trim()
      ? parsed.displayName.trim().slice(0, 24)
      : base.displayName;
    const history = Array.isArray(parsed.history)
      ? parsed.history.filter((h) => h && typeof h === 'object').slice(0, 30)
      : [];

    return {
      uid: typeof parsed.uid === 'string' && parsed.uid ? parsed.uid : base.uid,
      displayName,
      xp: toNonNegInt(parsed.xp, 0),
      coins: toNonNegInt(parsed.coins, base.coins),
      wins: toNonNegInt(parsed.wins, 0),
      kills: toNonNegInt(parsed.kills, 0),
      bestWave: toNonNegInt(parsed.bestWave, 0),
      primary,
      secondary,
      powerUp,
      owned,
      configs,
      boxes,
      dailyClaimDay: toNonNegInt(parsed.dailyClaimDay, 0),
      history,
    };
  } catch {
    return base;
  }
}

function saveProfile() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {}
}

function loadRooms() {
  try {
    const raw = localStorage.getItem(ROOMS_STORAGE_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed !== 'object') return {};
    const cutoff = Date.now() - 6 * 3600 * 1000;
    const clean = {};
    Object.entries(parsed).forEach(([code, room]) => {
      if (room && typeof room === 'object' && room.players && typeof room.players === 'object' && (room.updatedAt || 0) >= cutoff) {
        clean[code] = room;
      }
    });
    return clean;
  } catch {
    return {};
  }
}

function saveRooms(store) {
  try {
    localStorage.setItem(ROOMS_STORAGE_KEY, JSON.stringify(store));
  } catch {}
}

function toast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(toast._t);
  toast._t = setTimeout(() => el.classList.add('hidden'), 2400);
}

/* ---- Procedural Web Audio API Laser Synthesizer ---- */
function ensureAudio() {
  if (!audioCtx && (window.AudioContext || window.webkitAudioContext)) {
    audioCtx = new (window.AudioContext || window.webkitAudioContext)();
  }
  if (audioCtx && audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
}

function playSweep(startHz, endHz, ms, vol = 0.16) {
  try {
    ensureAudio();
    if (!audioCtx) return;
    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = 'sawtooth';
    const now = audioCtx.currentTime;
    osc.frequency.setValueAtTime(startHz, now);
    osc.frequency.exponentialRampToValueAtTime(Math.max(40, endHz), now + ms / 1000);
    gain.gain.setValueAtTime(vol, now);
    gain.gain.exponentialRampToValueAtTime(0.001, now + ms / 1000);
    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start(now);
    osc.stop(now + ms / 1000);
  } catch {}
}

/* ---- Weapon Silhouette Canvas Renderer ---- */
function roundRectPath(ctx, x, y, w, h, r) {
  const rad = Math.max(0, Math.min(r, w / 2, h / 2));
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.arcTo(x + w, y, x + w, y + h, rad);
  ctx.arcTo(x + w, y + h, x, y + h, rad);
  ctx.arcTo(x, y + h, x, y, rad);
  ctx.arcTo(x, y, x + w, y, rad);
  ctx.closePath();
}

function drawWeaponCanvas(canvas, weaponId, cfg) {
  if (!canvas) return;
  const ctx = canvas.getContext('2d');
  if (!ctx) return;
  const w = canvas.width, h = canvas.height, cy = h * 0.52;
  const spec = weaponById(weaponId);
  const skin = skinById(cfg?.skin || 'obsidian');
  ctx.clearRect(0, 0, w, h);

  const grad = ctx.createRadialGradient(w * 0.5, cy, 4, w * 0.5, cy, w * 0.42);
  grad.addColorStop(0, skin.accent + '40');
  grad.addColorStop(1, 'transparent');
  ctx.fillStyle = grad;
  ctx.beginPath(); ctx.arc(w * 0.5, cy, w * 0.42, 0, Math.PI * 2); ctx.fill();

  const bw = weaponId === 'hornet' ? w * 0.42 : weaponId === 'stingray' ? w * 0.66 : w * 0.54;
  const bh = weaponId === 'kodiak' ? h * 0.28 : weaponId === 'hornet' ? h * 0.18 : h * 0.22;
  const bx = (w - bw) * 0.42, by = cy - bh * 0.55;

  // Grip
  ctx.fillStyle = skin.body;
  ctx.beginPath();
  ctx.moveTo(bx + bw * 0.18, by + bh * 0.85);
  ctx.lineTo(bx + bw * 0.34, by + bh * 0.85);
  ctx.lineTo(bx + bw * 0.26, by + bh + h * 0.24);
  ctx.lineTo(bx + bw * 0.10, by + bh + h * 0.22);
  ctx.closePath(); ctx.fill();
  ctx.strokeStyle = skin.accent; ctx.lineWidth = 1.5; ctx.stroke();

  // Body
  ctx.fillStyle = skin.body;
  roundRectPath(ctx, bx, by, bw, bh, 8); ctx.fill();
  ctx.strokeStyle = skin.accent; ctx.lineWidth = 2; ctx.stroke();

  // Plasma strip
  ctx.fillStyle = spec.color;
  roundRectPath(ctx, bx + bw * 0.22, by + bh * 0.36, bw * 0.52, bh * 0.24, 4); ctx.fill();

  // Barrel
  const barX = bx + bw - 2;
  const barW = weaponId === 'stingray' ? w * 0.2 : weaponId === 'hornet' ? w * 0.08 : w * 0.14;
  ctx.fillStyle = '#334155';
  ctx.fillRect(barX, cy - bh * 0.28, barW, bh * 0.42);

  if (cfg?.muzzle === 'suppressor') {
    ctx.fillStyle = '#1E293B';
    ctx.fillRect(barX + barW - 2, cy - bh * 0.34, w * 0.10, bh * 0.54);
  } else if (cfg?.muzzle === 'compensator') {
    ctx.fillStyle = skin.accent;
    ctx.fillRect(barX + barW - 2, cy - bh * 0.36, w * 0.05, bh * 0.58);
  }
  if (cfg?.scope && cfg.scope !== 'none') {
    const sw = cfg.scope === 'thermal_x4' ? bw * 0.36 : cfg.scope === 'holo_x2' ? bw * 0.24 : bw * 0.16;
    ctx.fillStyle = '#0F172A';
    ctx.fillRect(bx + bw * 0.28, by - h * 0.14, sw, h * 0.11);
    ctx.strokeStyle = skin.accent; ctx.lineWidth = 1.5;
    ctx.strokeRect(bx + bw * 0.28, by - h * 0.14, sw, h * 0.11);
  }
  if (cfg?.laser && cfg.laser !== 'none') {
    ctx.strokeStyle = cfg.laser === 'pulse_beam' ? spec.color : '#00E5FF';
    ctx.lineWidth = cfg.laser === 'pulse_beam' ? 3 : 1.5;
    ctx.beginPath(); ctx.moveTo(barX + barW * 0.6, by + bh * 0.9); ctx.lineTo(w, by + bh * 0.9); ctx.stroke();
  }
}

/* ---- Render Hub UI ---- */
function renderAll() {
  const lv = levelFromXp(state.xp);
  const rank = rankForLevel(lv);
  document.getElementById('profile-level').textContent = lv;
  document.getElementById('profile-name').textContent = state.displayName;
  document.getElementById('profile-rank').textContent = `${rank} • مستوى ${lv}`;
  document.getElementById('profile-coins').textContent = state.coins;
  document.getElementById('arsenal-coins').textContent = state.coins;
  document.getElementById('loot-coins').textContent = state.coins;
  document.getElementById('profile-xp-fill').style.width = `${((state.xp % 350) / 350) * 100}%`;
  document.getElementById('stat-wins').textContent = state.wins;
  document.getElementById('stat-kills').textContent = state.kills;
  document.getElementById('stat-wave').textContent = state.bestWave;
  document.getElementById('callsign-input').value = state.displayName;

  const dailyEl = document.getElementById('daily-banner');
  dailyEl.classList.toggle('hidden', state.dailyClaimDay >= epochDay());

  const pw = weaponById(state.primary), sw = weaponById(state.secondary), pu = powerUpById(state.powerUp);
  document.getElementById('lobby-weapons-text').textContent = `${pw.name} / ${sw.name}`;
  document.getElementById('lobby-powerup-text').textContent = `⚡ ${pu.name}`;
  drawWeaponCanvas(document.getElementById('lobby-weapon-canvas'), pw.id, state.configs[pw.id]);

  renderArsenal();
  renderLoot();
  renderLeaderboard();
}

function renderArsenal() {
  const list = document.getElementById('weapons-list');
  list.innerHTML = '';
  WEAPONS.forEach((w) => {
    const owned = state.owned.includes(w.id);
    const isP = state.primary === w.id, isS = state.secondary === w.id;
    const cfg = state.configs[w.id] || { level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' };
    const card = document.createElement('div');
    card.className = 'card weapon-card';
    if (isP) card.style.borderColor = '#00E5FF';
    else if (isS) card.style.borderColor = '#B4FF39';
    card.innerHTML = `
      <div class="row-between">
        <div>
          <strong class="mono" style="font-size:20px">${w.name}</strong>
          <span class="chip cyan-chip">Lv.${cfg.level}</span>
          <div class="muted small">${w.cat}</div>
        </div>
        ${isP ? '<span class="chip cyan-chip">أساسي</span>' : isS ? '<span class="chip" style="background:#2B4110;color:#B4FF39;border:1px solid #B4FF39">ثانوي</span>' : ''}
      </div>
      <canvas width="320" height="110" class="weapon-preview"></canvas>
      <div class="weapon-stat-grid">
        <div><span class="small muted">الضرر</span><div class="mini-bar"><div class="mini-fill" style="width:${Math.min(100, (w.dmg + (cfg.level - 1) * 5) / 1.2)}%;background:#FF3D6E"></div></div></div>
        <div><span class="small muted">السرعة</span><div class="mini-bar"><div class="mini-fill" style="width:${Math.max(15, 100 - w.rate / 8)}%;background:#00E5FF"></div></div></div>
        <div><span class="small muted">الدقة</span><div class="mini-bar"><div class="mini-fill" style="width:${w.acc}%;background:#B4FF39"></div></div></div>
      </div>
      <div class="inline-row">
        ${owned ? `
          <button class="btn btn-outline full-width" data-act="primary">${isP ? 'مجهز أساسي' : 'أساسي'}</button>
          <button class="btn btn-outline full-width" data-act="secondary">${isS ? 'مجهز ثانوي' : 'ثانوي'}</button>
          <button class="btn btn-cyan full-width" data-act="gs">تخصيص</button>
        ` : `<button class="btn btn-gold full-width" data-act="unlock">فتح مقابل ${w.price} عملة</button>`}
      </div>`;
    drawWeaponCanvas(card.querySelector('canvas'), w.id, cfg);
    card.querySelector('[data-act="primary"]')?.addEventListener('click', () => { state.primary = w.id; saveProfile(); renderAll(); toast(`تم تجهيز ${w.name} كأساسي`); });
    card.querySelector('[data-act="secondary"]')?.addEventListener('click', () => { state.secondary = w.id; saveProfile(); renderAll(); toast(`تم تجهيز ${w.name} كثانوي`); });
    card.querySelector('[data-act="gs"]')?.addEventListener('click', () => openGunsmith(w.id));
    card.querySelector('[data-act="unlock"]')?.addEventListener('click', () => {
      if (state.coins < w.price) return toast('عملات غير كافية!');
      state.coins -= w.price; state.owned.push(w.id);
      state.configs[w.id] = { level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' };
      saveProfile(); renderAll(); toast(`تم فتح ${w.name}!`);
    });
    list.appendChild(card);
  });

  const puList = document.getElementById('powerups-list');
  puList.innerHTML = '';
  POWERUPS.forEach((p) => {
    const active = state.powerUp === p.id;
    const el = document.createElement('button');
    el.type = 'button';
    el.className = 'card row-between';
    el.style.cursor = 'pointer';
    el.style.borderColor = active ? p.color : 'var(--outline)';
    el.innerHTML = `<div><strong style="color:${p.color}">⚡ ${p.name}</strong><div class="muted small">${p.desc}</div></div>${active ? '<span class="chip cyan-chip">مختار</span>' : ''}`;
    el.addEventListener('click', () => { state.powerUp = p.id; saveProfile(); renderAll(); toast(`تم اختيار ${p.name}`); });
    puList.appendChild(el);
  });
}

function renderLoot() {
  const list = document.getElementById('loot-list');
  list.innerHTML = '';
  RARITIES.forEach((r) => {
    const count = state.boxes[r.id] || 0;
    const el = document.createElement('div');
    el.className = 'card loot-item';
    el.style.borderColor = r.color + 'AA';
    el.innerHTML = `
      <div class="loot-icon-box" style="background:${r.color}26">🎁</div>
      <div style="flex:1">
        <div class="inline-row" style="gap:8px"><strong>صندوق ${r.name}</strong><span class="chip" style="color:${r.color};border:1px solid ${r.color}">لديك ${count}</span></div>
        <div class="muted small">${r.desc}</div>
      </div>
      <div class="loot-actions">
        ${count > 0 ? `<button class="btn" style="background:${r.color};color:#070B14" data-act="open">افتح</button>` : ''}
        <button class="btn btn-outline" data-act="buy">${r.price}</button>
      </div>`;
    el.querySelector('[data-act="buy"]')?.addEventListener('click', () => {
      if (state.coins < r.price) return toast('عملات غير كافية!');
      state.coins -= r.price; state.boxes[r.id] = count + 1;
      saveProfile(); renderAll(); toast(`تم شراء صندوق ${r.name}`);
    });
    el.querySelector('[data-act="open"]')?.addEventListener('click', () => openLootBox(r));
    list.appendChild(el);
  });
}

function openLootBox(r) {
  if ((state.boxes[r.id] || 0) <= 0) return;
  state.boxes[r.id] -= 1;
  playSweep(523, 1046, 260, 0.2);
  const locked = WEAPONS.filter((w) => !state.owned.includes(w.id));
  const [minC, maxC] = r.coins;
  let title = '', sub = '';
  if (locked.length && Math.random() * 100 < r.unlock) {
    const w = locked[Math.floor(Math.random() * locked.length)];
    const bonus = Math.floor(minC / 2 + Math.random() * (maxC - minC) / 2);
    state.owned.push(w.id);
    state.configs[w.id] = { level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' };
    state.coins += bonus;
    title = `سلاح جديد: ${w.name}!`;
    sub = `${w.cat} + ${bonus} عملة إضافية`;
  } else if (Math.random() < 0.55) {
    const targetId = state.owned[Math.floor(Math.random() * state.owned.length)];
    const cfg = state.configs[targetId] || { level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' };
    cfg.level = Math.min(10, cfg.level + 1);
    state.configs[targetId] = cfg;
    const bonus = Math.floor(minC / 2 + Math.random() * (maxC - minC) / 2);
    state.coins += bonus;
    title = `ترقية ${weaponById(targetId).name} إلى Lv.${cfg.level}`;
    sub = `قوة نيران أعلى + ${bonus} عملة`;
  } else {
    const c = Math.floor(minC + Math.random() * (maxC - minC));
    state.coins += c;
    title = `+${c} عملة أرينا!`;
    sub = 'جاهزة لفتح أسلحة وتعديلات Gunsmith';
  }
  saveProfile(); renderAll();
  document.getElementById('loot-reveal-title').textContent = title;
  document.getElementById('loot-reveal-title').style.color = r.color;
  document.getElementById('loot-reveal-rarity').textContent = `ندرة: ${r.name}`;
  document.getElementById('loot-reveal-rarity').style.color = r.color;
  document.getElementById('loot-reveal-rarity').style.borderColor = r.color;
  document.getElementById('loot-reveal-sub').textContent = sub;
  document.getElementById('loot-modal').classList.remove('hidden');
}

function renderLeaderboard() {
  const myScore = state.xp + state.wins * 250 + state.bestWave * 180 + state.kills * 35;
  const lv = levelFromXp(state.xp);
  const lb = document.getElementById('leaderboard-list');
  lb.innerHTML = `
    <div class="card row-between" style="border-color:var(--cyan)">
      <div class="inline-row">
        <div class="rank-orb" style="background:rgba(255,184,0,0.2);color:var(--gold)">#1</div>
        <div>
          <strong>${escapeHtml(state.displayName)}</strong> <span class="chip cyan-chip">أنت</span>
          <div class="muted small">${escapeHtml(rankForLevel(lv))} • ${state.wins} فوز • ${state.kills} إصابة</div>
        </div>
      </div>
      <div class="center"><strong class="gold mono">${myScore}</strong><div class="small muted">نقطة</div></div>
    </div>`;

  const hl = document.getElementById('history-list');
  if (!state.history.length) {
    hl.innerHTML = '<p class="muted small">لا توجد مباريات مسجلة بعد. ابدأ معركتك الأولى الآن!</p>';
    return;
  }
  hl.innerHTML = state.history.slice(0, 12).map((h) => {
    const code = escapeHtml(h.code || '');
    const title = h.mode === 'solo'
      ? `الوضع الفردي (موجة ${toNonNegInt(h.wave, 1)})`
      : h.mode === 'teams'
        ? `معركة فرق (${code})`
        : `الكل ضد الكل (${code})`;
    return `
      <div class="card row-between">
        <div>
          <strong>${title}</strong>
          <div class="muted small">${toNonNegInt(h.kills, 0)} إصابة • +${toNonNegInt(h.xp, 0)} XP • +${toNonNegInt(h.coins, 0)} عملة</div>
        </div>
        <span class="chip ${h.won ? 'cyan-chip' : 'coral-badge'}">${h.won ? 'فوز' : h.mode === 'solo' ? 'مكتملة' : 'خسارة'}</span>
      </div>`;
  }).join('');
}

/* ---- Gunsmith Modal ---- */
function openGunsmith(weaponId) {
  const w = weaponById(weaponId);
  gunsmithDraft = { weaponId, cfg: { ...(state.configs[weaponId] || { level: 1, scope: 'none', muzzle: 'none', laser: 'none', skin: 'obsidian' }) } };
  renderGunsmith();
  document.getElementById('gunsmith-modal').classList.remove('hidden');
}

function renderGunsmith() {
  const { weaponId, cfg } = gunsmithDraft;
  const w = weaponById(weaponId);
  document.getElementById('gs-title').textContent = `Gunsmith • ${w.name}`;
  document.getElementById('gs-level').textContent = `Lv.${cfg.level}`;
  drawWeaponCanvas(document.getElementById('gs-weapon-canvas'), weaponId, cfg);
  const upCost = cfg.level * 140;
  document.getElementById('btn-gs-upgrade').textContent = cfg.level >= 10 ? 'الحد الأقصى' : `ترقية (${upCost})`;

  const makeRow = (label, key, items) => `
    <div>
      <div class="muted small" style="margin-bottom:6px">${label}</div>
      <div class="attach-scroll">
        ${items.map((it) => `<button type="button" class="attach-chip ${cfg[key] === it.id ? 'active' : ''}" data-key="${key}" data-id="${it.id}"><strong>${it.name}</strong><div class="small muted">${it.bonus || ''}</div></button>`).join('')}
      </div>
    </div>`;
  const box = document.getElementById('gs-options');
  box.innerHTML = makeRow('المنظار', 'scope', SCOPES) + makeRow('كاتم / سبطانة', 'muzzle', MUZZLES) + makeRow('الليزر', 'laser', LASERS) + makeRow('اللون والمؤثر البصري', 'skin', SKINS);
  box.querySelectorAll('.attach-chip').forEach((btn) => {
    btn.addEventListener('click', () => {
      gunsmithDraft.cfg[btn.dataset.key] = btn.dataset.id;
      renderGunsmith();
    });
  });
}

/* ---- Multiplayer Rooms (Live sync across browser tabs via BroadcastChannel + localStorage) ---- */
function genCode() {
  const c = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let code = '';
  for (let tries = 0; tries < 20; tries++) {
    code = Array.from({ length: 4 }, () => c[Math.floor(Math.random() * c.length)]).join('');
    if (!roomStore[code]) return code;
  }
  return code;
}

function handleRoomUpdate(room) {
  if (!room || !room.code || !room.players || typeof room.players !== 'object') return;
  roomStore[room.code] = room;
  if (!activeRoom || activeRoom.code !== room.code) return;
  if (!room.players[TAB_UID]) return;

  const prevHp = activeRoom.players[TAB_UID]?.hp ?? 100;
  activeRoom = room;
  const newHp = activeRoom.players[TAB_UID]?.hp ?? 100;
  if (newHp < prevHp && battle.active) {
    battle.hp = newHp;
    battle.dmgFlash = 0.7;
    playSweep(190, 70, 180, 0.2);
  }
  if (activeRoom.status === 'playing' && !battle.active) {
    startBattle(activeRoom.mode);
  } else if (activeRoom.status === 'finished' && battle.active) {
    const myTeam = activeRoom.players[TAB_UID]?.team;
    endBattle(activeRoom.winner === TAB_UID || (activeRoom.mode === 'teams' && myTeam && activeRoom.winnerTeam === myTeam));
  } else if (!document.getElementById('room-view').classList.contains('hidden')) {
    renderRoom();
  }
}

function broadcastRoom(room) {
  room.updatedAt = Date.now();
  const latest = loadRooms();
  roomStore = { ...latest, [room.code]: room };
  saveRooms(roomStore);
  ROOM_CHANNEL?.postMessage({ type: 'room_update', room });
  if (activeRoom && activeRoom.code === room.code) {
    activeRoom = room;
    if (room.status === 'playing' && !battle.active) {
      startBattle(room.mode);
    } else if (!document.getElementById('room-view').classList.contains('hidden')) {
      renderRoom();
    }
  }
}

ROOM_CHANNEL?.addEventListener('message', (ev) => {
  const msg = ev.data;
  if (msg?.type === 'room_update' && msg.room) {
    handleRoomUpdate(msg.room);
  } else if (msg?.type === 'room_delete' && msg.code) {
    delete roomStore[msg.code];
  }
});

window.addEventListener('storage', (ev) => {
  if (ev.key !== ROOMS_STORAGE_KEY) return;
  const latest = loadRooms();
  roomStore = latest;
  if (activeRoom && latest[activeRoom.code]) {
    handleRoomUpdate(latest[activeRoom.code]);
  }
});

function createRoom(mode) {
  roomStore = loadRooms();
  const code = genCode();
  const room = {
    code,
    host: TAB_UID,
    mode,
    max: mode === 'teams' ? 6 : 4,
    status: 'waiting',
    winner: '',
    winnerTeam: '',
    updatedAt: Date.now(),
    players: {
      [TAB_UID]: { name: state.displayName, team: mode === 'teams' ? 'alpha' : 'ffa', weapon: state.primary, hp: 100, score: 0, kills: 0 },
    },
  };
  activeRoom = room;
  broadcastRoom(room);
  document.getElementById('hub-view').classList.add('hidden');
  document.getElementById('room-view').classList.remove('hidden');
  renderRoom();
}

function joinRoom(rawCode) {
  const code = rawCode.trim().toUpperCase();
  if (!/^[A-Z0-9]{4}$/.test(code)) return toast('الكود يجب أن يكون 4 أحرف أو أرقام');
  roomStore = loadRooms();
  const room = roomStore[code];
  if (!room || !room.players || !Object.keys(room.players).length) {
    return toast(`لم يتم العثور على الغرفة ${code}. أنشئها في تبويب آخر بنفس المتصفح أولاً`);
  }
  if (room.status === 'playing') return toast('المباراة بدأت بالفعل في هذه الغرفة');
  if (room.status === 'finished') return toast('انتهت المباراة في هذه الغرفة');
  if (!room.players[TAB_UID] && Object.keys(room.players).length >= room.max) return toast('الغرفة ممتلئة');
  const alpha = Object.values(room.players).filter((p) => p.team === 'alpha').length;
  const beta = Object.values(room.players).filter((p) => p.team === 'beta').length;
  room.players[TAB_UID] = {
    name: state.displayName,
    team: room.mode === 'teams' ? (alpha <= beta ? 'alpha' : 'beta') : 'ffa',
    weapon: state.primary,
    hp: 100,
    score: 0,
    kills: 0,
  };
  activeRoom = room;
  broadcastRoom(room);
  document.getElementById('hub-view').classList.add('hidden');
  document.getElementById('room-view').classList.remove('hidden');
  renderRoom();
}

function leaveRoom() {
  if (!activeRoom) return;
  const code = activeRoom.code;
  const latest = loadRooms();
  const room = latest[code] || activeRoom;
  if (room && room.players) {
    delete room.players[TAB_UID];
    const remaining = Object.keys(room.players);
    if (remaining.length === 0) {
      delete latest[code];
      delete roomStore[code];
      saveRooms(latest);
      ROOM_CHANNEL?.postMessage({ type: 'room_delete', code });
    } else {
      if (room.host === TAB_UID) room.host = remaining[0];
      room.updatedAt = Date.now();
      latest[code] = room;
      roomStore[code] = room;
      saveRooms(latest);
      ROOM_CHANNEL?.postMessage({ type: 'room_update', room });
    }
  }
  activeRoom = null;
}

function renderRoom() {
  if (!activeRoom) return;
  document.getElementById('room-mode-title').textContent = activeRoom.mode === 'teams' ? 'غرفة فرق 3 ضد 3' : 'غرفة الكل ضد الكل';
  document.getElementById('room-code-display').textContent = activeRoom.code;
  document.getElementById('room-team-picker').classList.toggle('hidden', activeRoom.mode !== 'teams');
  const ids = Object.keys(activeRoom.players);
  document.getElementById('room-players-count').textContent = `اللاعبون المتصلون (${ids.length}/${activeRoom.max})`;
  document.getElementById('room-roster').innerHTML = ids.map((uid) => {
    const p = activeRoom.players[uid];
    const color = p.team === 'alpha' ? '#00E5FF' : p.team === 'beta' ? '#FF3D6E' : '#B4FF39';
    return `<div class="card row-between"><div><strong style="color:${color}">${escapeHtml(p.name)}${uid === activeRoom.host ? ' ★' : ''}</strong><div class="small muted">${p.team === 'alpha' ? 'فريق ألفا' : p.team === 'beta' ? 'فريق بيتا' : 'مقاتل مستقل'}</div></div><span class="mono muted">${escapeHtml(weaponById(p.weapon).name)}</span></div>`;
  }).join('');
  const isHost = activeRoom.host === TAB_UID;
  document.getElementById('btn-room-start').classList.toggle('hidden', !isHost);
  document.getElementById('room-wait-msg').classList.toggle('hidden', isHost);
}

/* ---- AR Battle Engine (WebRTC + DeviceOrientation + Canvas HUD) ---- */
const battle = {
  active: false, mode: 'solo', hp: 100, shield: 0, heat: 0, overheated: false,
  wave: 1, kills: 0, score: 0, combo: 0, usingPrimary: true, scopeOn: false,
  yaw: 0, pitch: 0, sensorYaw: 0, sensorPitch: 0, dragYaw: 0, dragPitch: 0,
  lastShot: 0, beamAlpha: 0, recoil: 0, dmgFlash: 0, flashAlpha: 0, smokeAlpha: 0,
  stunUntil: 0, smokeUntil: 0, puReadyAt: 0, targets: [], t: 0, raf: null,
  stream: null, cameraActive: false, originYaw: null, originPitch: null,
};

const arenaCanvas = document.getElementById('arena-canvas');
const arenaCtx = arenaCanvas.getContext('2d');
const fpCanvas = document.getElementById('fp-weapon-canvas');

function spawnWave(wNum) {
  battle.targets = [];
  if (wNum % 3 === 0) {
    battle.targets.push({ id: `boss_${wNum}`, label: `زعيم الدرونز MK-${wNum}`, yaw: 0, pitch: -4, hp: 260 + wNum * 45, maxHp: 260 + wNum * 45, boss: true, color: '#FF3D6E', phase: 0, flash: 0 });
    battle.targets.push({ id: `esc_${wNum}`, label: 'درون مرافق', yaw: -26, pitch: 8, hp: 65 + wNum * 12, maxHp: 65 + wNum * 12, boss: false, color: '#FFB800', phase: 1.5, flash: 0 });
  } else {
    const cnt = Math.min(6, 2 + wNum);
    for (let i = 0; i < cnt; i++) {
      battle.targets.push({
        id: `d_${wNum}_${i}`, label: `درون #${i + 1}`,
        yaw: -36 + (72 / cnt) * i + Math.random() * 10,
        pitch: Math.random() * 20 - 10,
        hp: 55 + wNum * 16, maxHp: 55 + wNum * 16,
        boss: false, color: i % 2 === 0 ? '#FF3D6E' : '#00E5FF', phase: i * 1.4, flash: 0,
      });
    }
  }
}

let lastFpWeaponKey = '';

function requestMotionPermission() {
  try {
    if (typeof DeviceOrientationEvent?.requestPermission === 'function') {
      DeviceOrientationEvent.requestPermission().catch(() => {});
    }
  } catch {}
}

function setModeBadge(isCamera) {
  const badge = document.getElementById('hud-mode-badge');
  if (isCamera) {
    badge.textContent = 'كاميرا AR نشطة';
    badge.style.color = '#B4FF39';
  } else {
    badge.textContent = 'وضع المحاكاة';
    badge.style.color = '#FFB800';
  }
}

async function enableWebRtcCamera() {
  if (battle.cameraActive && battle.stream) return;
  try {
    if (!navigator.mediaDevices?.getUserMedia) {
      setModeBadge(false);
      return toast('المتصفح لا يدعم WebRTC للكاميرا، تم تفعيل وضع المحاكاة');
    }
    const stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' }, audio: false });
    if (!battle.active) {
      stream.getTracks().forEach((t) => t.stop());
      return;
    }
    if (battle.stream) battle.stream.getTracks().forEach((t) => t.stop());
    battle.stream = stream;
    battle.cameraActive = true;
    const video = document.getElementById('camera-video');
    video.srcObject = stream;
    video.play?.().catch(() => {});
    setModeBadge(true);
  } catch {
    battle.cameraActive = false;
    setModeBadge(false);
    toast('تعذّر تشغيل الكاميرا — يمكنك اللعب في وضع المحاكاة');
  }
}

function handleOrientation(e) {
  if (!battle.active || e.alpha == null) return;
  if (battle.originYaw == null) { battle.originYaw = e.alpha; battle.originPitch = e.beta || 0; }
  let dy = battle.originYaw - e.alpha;
  if (dy > 180) dy -= 360;
  if (dy < -180) dy += 360;
  battle.sensorYaw = dy;
  battle.sensorPitch = Math.max(-45, Math.min(45, (e.beta || 0) - battle.originPitch));
}

function startBattle(mode) {
  if (battle.active && battle.raf) cancelAnimationFrame(battle.raf);
  ensureAudio();
  battle.active = true; battle.mode = mode;
  battle.hp = 100; battle.shield = 0; battle.heat = 0; battle.overheated = false;
  battle.wave = 1; battle.kills = 0; battle.score = 0; battle.combo = 0;
  battle.usingPrimary = true; battle.scopeOn = false;
  battle.dragYaw = 0; battle.dragPitch = 0;
  battle.sensorYaw = 0; battle.sensorPitch = 0;
  battle.originYaw = null; battle.originPitch = null;
  battle.lastShot = 0; battle.beamAlpha = 0; battle.recoil = 0;
  battle.dmgFlash = 0; battle.flashAlpha = 0; battle.smokeAlpha = 0;
  battle.puReadyAt = 0; battle.stunUntil = 0; battle.smokeUntil = 0;
  battle.t = 0; battle.lastFrame = 0;
  lastFpWeaponKey = '';

  if (mode === 'solo') spawnWave(1);
  else battle.targets = [];

  setModeBadge(false);
  document.getElementById('hub-view').classList.add('hidden');
  document.getElementById('room-view').classList.add('hidden');
  document.getElementById('battle-view').classList.remove('hidden');
  document.getElementById('match-over-modal').classList.add('hidden');

  window.removeEventListener('deviceorientation', handleOrientation);
  window.addEventListener('deviceorientation', handleOrientation);
  enableWebRtcCamera();
  resizeArena();
  updateBattleHud();
  battle.raf = requestAnimationFrame(battleLoop);
}

function exitBattle() {
  battle.active = false;
  cancelAnimationFrame(battle.raf);
  battle.raf = null;
  window.removeEventListener('deviceorientation', handleOrientation);
  if (battle.stream) { battle.stream.getTracks().forEach((t) => t.stop()); battle.stream = null; battle.cameraActive = false; }
  document.getElementById('camera-video').srcObject = null;
  document.getElementById('fx-damage').style.opacity = 0;
  document.getElementById('fx-flash').style.opacity = 0;
  document.getElementById('fx-smoke').style.opacity = 0;
  document.getElementById('hit-marker').classList.add('hidden');
  document.getElementById('powerup-banner').classList.add('hidden');
  document.getElementById('battle-view').classList.add('hidden');
  document.getElementById('room-view').classList.add('hidden');
  document.getElementById('hub-view').classList.remove('hidden');
  leaveRoom();
  renderAll();
}

function resizeArena() {
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  arenaCanvas.width = Math.max(1, Math.floor(window.innerWidth * dpr));
  arenaCanvas.height = Math.max(1, Math.floor(window.innerHeight * dpr));
}
window.addEventListener('resize', resizeArena);

function currentWeaponAndCfg() {
  const id = battle.usingPrimary ? state.primary : state.secondary;
  return { spec: weaponById(id), cfg: state.configs[id] || defaultWeaponCfg() };
}

function updateBattleHud() {
  const { spec, cfg } = currentWeaponAndCfg();
  document.getElementById('hud-wave').textContent = battle.mode === 'solo' ? `موجة ${battle.wave}` : `غرفة ${activeRoom?.code || ''}`;
  document.getElementById('hud-score').textContent = `${battle.score} PTS`;
  document.getElementById('hud-kills').textContent = `${battle.kills} إقصاء`;
  document.getElementById('hud-hp-text').textContent = battle.hp;
  const hpFill = document.getElementById('hud-hp-fill');
  hpFill.style.width = `${battle.hp}%`;
  hpFill.style.background = battle.hp > 35 ? '#B4FF39' : '#FF3D6E';
  document.getElementById('hud-shield-box').classList.toggle('hidden', battle.shield <= 0);
  document.getElementById('hud-shield-text').textContent = battle.shield;
  document.getElementById('active-weapon-name').textContent = spec.name;
  document.getElementById('btn-scope-toggle').classList.toggle('hidden', cfg.scope === 'none');
  document.getElementById('btn-scope-toggle').classList.toggle('active', battle.scopeOn);
  const heatFill = document.getElementById('hud-heat-fill');
  heatFill.style.width = `${battle.heat * 100}%`;
  heatFill.style.background = battle.overheated ? '#FF3D6E' : spec.color;
  const fireBtn = document.getElementById('btn-fire');
  fireBtn.classList.toggle('overheated', battle.overheated);
  fireBtn.textContent = battle.overheated ? 'سخونة!' : 'إطلاق';

  const cdRem = Math.max(0, Math.ceil((battle.puReadyAt - Date.now()) / 1000));
  document.getElementById('powerup-cd-text').textContent = cdRem === 0 ? 'جاهز' : `${cdRem}s`;

  const fpKey = `${spec.id}:${cfg.skin}:${cfg.scope}:${cfg.muzzle}:${cfg.laser}`;
  if (fpKey !== lastFpWeaponKey) {
    lastFpWeaponKey = fpKey;
    drawWeaponCanvas(fpCanvas, spec.id, cfg);
  }
  fpCanvas.style.transform = `translateX(-45%) translateY(${battle.recoil}px)`;
}

function showHit(txt) {
  const el = document.getElementById('hit-marker');
  el.textContent = txt;
  el.classList.remove('hidden');
  clearTimeout(showHit._t);
  showHit._t = setTimeout(() => el.classList.add('hidden'), 650);
}

function showBanner(txt) {
  const el = document.getElementById('powerup-banner');
  el.textContent = txt;
  el.classList.remove('hidden');
  clearTimeout(showBanner._t);
  showBanner._t = setTimeout(() => el.classList.add('hidden'), 1700);
}

function liveTargets() {
  if (battle.mode === 'solo') return battle.targets;
  if (!activeRoom || !activeRoom.players) return [];
  const myTeam = activeRoom.players[TAB_UID]?.team || 'ffa';
  return Object.entries(activeRoom.players)
    .filter(([uid, p]) => uid !== TAB_UID && p && p.hp > 0 && (battle.mode !== 'teams' || p.team !== myTeam))
    .map(([uid, p], i) => ({
      id: uid, label: p.name, yaw: -26 + i * 24, pitch: -2 + (i % 2) * 8,
      hp: p.hp, maxHp: 100, human: true, phase: i * 1.8, flash: 0,
      color: p.team === 'alpha' ? '#00E5FF' : '#FF3D6E',
    }));
}

function fireShot() {
  const now = Date.now();
  const { spec, cfg } = currentWeaponAndCfg();
  if (!battle.active || battle.overheated || now - battle.lastShot < spec.rate) return;
  battle.lastShot = now;
  const sup = cfg.muzzle === 'suppressor', comp = cfg.muzzle === 'compensator';
  battle.heat = Math.min(1, battle.heat + spec.heat * (comp ? 0.82 : 1));
  if (battle.heat >= 1) battle.overheated = true;
  battle.recoil = spec.recoil * (sup ? 0.75 : 1);
  battle.beamAlpha = 1;
  playSweep(sup ? spec.freq * 0.72 : spec.freq, spec.freq * 0.24, sup ? 85 : 130, sup ? 0.1 : 0.2);

  const tol = cfg.scope === 'thermal_x4' ? 16 : cfg.scope !== 'none' ? 14 : 12;
  const list = liveTargets();
  let hit = null, bestDist = 999;
  for (const tg of list) {
    const ty = tg.yaw + Math.sin(battle.t * 1.1 + tg.phase) * (tg.boss ? 8 : 11);
    const tp = tg.pitch + Math.cos(battle.t * 1.3 + tg.phase) * 5;
    const d = Math.abs(ty - battle.yaw) + Math.abs(tp - battle.pitch);
    if (Math.abs(ty - battle.yaw) <= tol && Math.abs(tp - battle.pitch) <= tol + 3 && d < bestDist) {
      bestDist = d; hit = tg;
    }
  }
  if (!hit) { battle.combo = 0; return; }

  const baseDmg = spec.dmg + (cfg.level - 1) * 5 + (cfg.laser === 'pulse_beam' ? 8 : 0);
  const crit = bestDist <= 5.5;
  const dmg = crit ? Math.round(baseDmg * 1.5) : baseDmg;
  battle.combo += 1;
  const pts = (crit ? 45 : 25) + battle.combo * 5;

  if (battle.mode === 'solo') {
    hit.hp -= dmg; hit.flash = now;
    if (hit.hp <= 0) {
      battle.targets = battle.targets.filter((x) => x.id !== hit.id);
      battle.kills += 1; battle.score += pts + (hit.boss ? 300 : 60);
      playSweep(520, 110, 220, 0.24);
      showHit(hit.boss ? 'تم تدمير الزعيم! +300' : 'إصابة قاضية!');
      if (!battle.targets.length) {
        battle.wave += 1; battle.hp = Math.min(100, battle.hp + 18);
        spawnWave(battle.wave);
        showBanner(battle.wave % 3 === 0 ? `موجة زعيم ${battle.wave}!` : `الموجة ${battle.wave}`);
      }
    } else {
      battle.score += pts; playSweep(1350, 1850, 65, 0.16);
      showHit(crit ? `إصابة حرجة! -${dmg}` : `-${dmg}`);
    }
  } else if (activeRoom && activeRoom.players) {
    const latestRoom = loadRooms()[activeRoom.code];
    if (latestRoom && latestRoom.players) {
      activeRoom.players = { ...latestRoom.players, ...activeRoom.players };
    }
    const p = activeRoom.players[hit.id];
    const me = activeRoom.players[TAB_UID];
    if (p && me) {
      p.hp = Math.max(0, p.hp - dmg);
      me.score += pts;
      battle.score += pts;
      if (p.hp === 0) {
        battle.kills += 1; me.kills += 1;
        playSweep(520, 110, 220, 0.24); showHit(`تم إقصاء ${p.name}!`);
      } else {
        playSweep(1350, 1850, 65, 0.16); showHit(crit ? `حرجة! -${dmg}` : `-${dmg}`);
      }
      if (liveTargets().length === 0) {
        activeRoom.status = 'finished';
        activeRoom.winner = TAB_UID;
        activeRoom.winnerTeam = me.team;
        broadcastRoom(activeRoom);
        endBattle(true);
      } else {
        broadcastRoom(activeRoom);
      }
    }
  }
}

function endBattle(won) {
  if (!battle.active) return;
  battle.active = false;
  cancelAnimationFrame(battle.raf);
  battle.raf = null;
  const xpEarned = 80 + battle.kills * 28 + (battle.mode === 'solo' ? battle.wave * 40 : 0) + (won ? 120 : 0);
  const coinsEarned = 50 + battle.kills * 14 + (battle.mode === 'solo' ? battle.wave * 25 : 0) + (won ? 90 : 0);
  const oldLv = levelFromXp(state.xp);
  state.xp += xpEarned; state.coins += coinsEarned; state.kills += battle.kills;
  if (won) state.wins += 1;
  if (battle.mode === 'solo') state.bestWave = Math.max(state.bestWave, battle.wave);
  let boxNote = '';
  if (won || levelFromXp(state.xp) > oldLv) { state.boxes.rare = (state.boxes.rare || 0) + 1; boxNote = ' + صندوق نادر!'; }
  else if (battle.kills >= 4) { state.boxes.common = (state.boxes.common || 0) + 1; boxNote = ' + صندوق عادي!'; }
  state.history.unshift({ mode: battle.mode, won, kills: battle.kills, wave: battle.wave, xp: xpEarned, coins: coinsEarned, code: activeRoom?.code || '' });
  if (state.history.length > 30) state.history = state.history.slice(0, 30);
  saveProfile();

  document.getElementById('match-over-title').textContent = battle.mode === 'solo' ? 'انتهت معركة الدرونز' : won ? 'انتصار ساحق!' : 'انتهت المباراة';
  document.getElementById('match-over-score').textContent = `${battle.score} PTS`;
  document.getElementById('match-over-kills').textContent = battle.kills;
  document.getElementById('match-over-wave').textContent = battle.wave;
  document.getElementById('match-over-wave-pill').classList.toggle('hidden', battle.mode !== 'solo');
  document.getElementById('match-over-reward').textContent = `+${xpEarned} XP • +${coinsEarned} عملة${boxNote}`;
  document.getElementById('match-over-modal').classList.remove('hidden');
}

function battleLoop(ts) {
  if (!battle.active) return;
  const frameNow = typeof ts === 'number' ? ts : performance.now();
  const dt = battle.lastFrame ? Math.min(0.05, Math.max(0.001, (frameNow - battle.lastFrame) / 1000)) : 1 / 60;
  battle.lastFrame = frameNow;
  const step = dt * 60;

  battle.t += 0.032 * step;
  battle.yaw = battle.sensorYaw + battle.dragYaw;
  battle.pitch = Math.max(-42, Math.min(42, battle.sensorPitch + battle.dragPitch));
  battle.heat = Math.max(0, battle.heat - (battle.overheated ? 0.014 : 0.009) * step);
  if (battle.overheated && battle.heat <= 0.15) battle.overheated = false;
  battle.beamAlpha = Math.max(0, battle.beamAlpha - 0.12 * step);
  battle.recoil = Math.max(0, battle.recoil - 2.6 * step);
  battle.dmgFlash = Math.max(0, battle.dmgFlash - 0.05 * step);
  battle.flashAlpha = Math.max(0, battle.flashAlpha - 0.03 * step);
  const now = Date.now();
  battle.smokeAlpha = now < battle.smokeUntil ? 0.48 : Math.max(0, battle.smokeAlpha - 0.03 * step);

  // Enemy counter-fire
  if (battle.mode === 'solo' && now > battle.stunUntil && now > battle.smokeUntil && battle.targets.length) {
    const chance = 1 - Math.pow(1 - Math.min(0.025, 0.006 + battle.wave * 0.002), step);
    if (Math.random() < chance) {
      const dmg = battle.targets.some((t) => t.boss) ? 9 : 6;
      battle.dmgFlash = 0.65; playSweep(190, 70, 170, 0.18);
      if (battle.shield > 0) battle.shield = Math.max(0, battle.shield - dmg);
      else battle.hp = Math.max(0, battle.hp - dmg);
      if (battle.hp <= 0) { endBattle(false); return; }
    }
  }

  // Render arena canvas
  const w = arenaCanvas.width, h = arenaCanvas.height;
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  arenaCtx.clearRect(0, 0, w, h);

  if (!battle.cameraActive) {
    const bg = arenaCtx.createLinearGradient(0, 0, 0, h);
    bg.addColorStop(0, '#070B14'); bg.addColorStop(0.55, '#0B1D36'); bg.addColorStop(1, '#070B14');
    arenaCtx.fillStyle = bg; arenaCtx.fillRect(0, 0, w, h);
    const hz = h * 0.52 + battle.pitch * 3 * dpr;
    arenaCtx.strokeStyle = 'rgba(0,229,255,0.18)'; arenaCtx.lineWidth = 1.5;
    for (let i = 1; i <= 9; i++) {
      const t = i / 9; const y = hz + (h - hz) * t * t;
      arenaCtx.beginPath(); arenaCtx.moveTo(0, y); arenaCtx.lineTo(w, y); arenaCtx.stroke();
    }
    const sx = (-battle.yaw * 7 * dpr) % (70 * dpr);
    for (let i = -8; i <= 8; i++) {
      arenaCtx.beginPath(); arenaCtx.moveTo(w / 2 + sx + i * 24 * dpr, hz); arenaCtx.lineTo(w / 2 + sx + i * 110 * dpr, h); arenaCtx.stroke();
    }
  }

  // Draw AR Targets
  const tgs = liveTargets();
  for (const tg of tgs) {
    const ty = tg.yaw + Math.sin(battle.t * 1.1 + tg.phase) * (tg.boss ? 8 : 11);
    const tp = tg.pitch + Math.cos(battle.t * 1.3 + tg.phase) * 5;
    const x = w / 2 + ((ty - battle.yaw) / 55) * (w * 0.48);
    const y = h / 2 - 20 * dpr + ((tp - battle.pitch) / 42) * (h * 0.36);
    const r = (tg.boss ? 70 : tg.human ? 50 : 42) * dpr;
    const flash = now - tg.flash < 120;
    const col = flash ? '#ffffff' : tg.color;

    // Bracket box
    arenaCtx.strokeStyle = col; arenaCtx.lineWidth = 3 * dpr;
    const s = 14 * dpr;
    arenaCtx.beginPath();
    arenaCtx.moveTo(x - r, y - r + s); arenaCtx.lineTo(x - r, y - r); arenaCtx.lineTo(x - r + s, y - r);
    arenaCtx.moveTo(x + r - s, y - r); arenaCtx.lineTo(x + r, y - r); arenaCtx.lineTo(x + r, y - r + s);
    arenaCtx.moveTo(x - r, y + r - s); arenaCtx.lineTo(x - r, y + r); arenaCtx.lineTo(x - r + s, y + r);
    arenaCtx.moveTo(x + r - s, y + r); arenaCtx.lineTo(x + r, y + r); arenaCtx.lineTo(x + r, y + r - s);
    arenaCtx.stroke();

    if (tg.human) {
      arenaCtx.beginPath(); arenaCtx.arc(x, y - r * 0.42, r * 0.24, 0, Math.PI * 2); arenaCtx.stroke();
      arenaCtx.beginPath(); arenaCtx.moveTo(x - r * 0.48, y - r * 0.08); arenaCtx.lineTo(x + r * 0.48, y - r * 0.08); arenaCtx.stroke();
      arenaCtx.beginPath(); arenaCtx.moveTo(x, y - r * 0.18); arenaCtx.lineTo(x, y + r * 0.55); arenaCtx.stroke();
    } else {
      arenaCtx.fillStyle = '#0F172A';
      arenaCtx.beginPath(); arenaCtx.ellipse(x, y, r * 0.62, r * 0.42, 0, 0, Math.PI * 2); arenaCtx.fill(); arenaCtx.stroke();
      arenaCtx.fillStyle = col;
      arenaCtx.beginPath(); arenaCtx.arc(x, y, r * (tg.boss ? 0.26 : 0.20), 0, Math.PI * 2); arenaCtx.fill();
      arenaCtx.fillStyle = '#fff';
      arenaCtx.beginPath(); arenaCtx.arc(x, y, r * 0.08, 0, Math.PI * 2); arenaCtx.fill();
    }

    // Label + HP bar
    const bw = r * 1.4;
    arenaCtx.fillStyle = '#fff';
    arenaCtx.font = `700 ${12 * dpr}px Cairo`;
    arenaCtx.textAlign = 'center';
    arenaCtx.fillText(tg.label, x, y - r - 14 * dpr);
    arenaCtx.fillStyle = 'rgba(7,11,20,0.85)';
    arenaCtx.fillRect(x - bw / 2, y - r - 9 * dpr, bw, 5 * dpr);
    arenaCtx.fillStyle = col;
    arenaCtx.fillRect(x - bw / 2, y - r - 9 * dpr, bw * Math.max(0, tg.hp / tg.maxHp), 5 * dpr);
  }

  // Laser Beam + Crosshair
  const { spec, cfg } = currentWeaponAndCfg();
  const cx = w / 2, cy = h / 2 - 20 * dpr;
  if (battle.beamAlpha > 0.02) {
    arenaCtx.strokeStyle = spec.color; arenaCtx.globalAlpha = battle.beamAlpha * 0.55; arenaCtx.lineWidth = 18 * dpr;
    arenaCtx.beginPath(); arenaCtx.moveTo(cx + 48 * dpr, h - 56 * dpr); arenaCtx.lineTo(cx, cy); arenaCtx.stroke();
    arenaCtx.strokeStyle = '#fff'; arenaCtx.globalAlpha = battle.beamAlpha; arenaCtx.lineWidth = 4 * dpr;
    arenaCtx.beginPath(); arenaCtx.moveTo(cx + 48 * dpr, h - 56 * dpr); arenaCtx.lineTo(cx, cy); arenaCtx.stroke();
    arenaCtx.globalAlpha = 1;
  }
  if (battle.scopeOn && cfg.scope !== 'none') {
    const sr = Math.min(w, h) * 0.34;
    arenaCtx.fillStyle = cfg.scope === 'thermal_x4' ? 'rgba(255,184,0,0.12)' : 'rgba(0,229,255,0.08)';
    arenaCtx.beginPath(); arenaCtx.arc(cx, cy, sr, 0, Math.PI * 2); arenaCtx.fill();
    arenaCtx.strokeStyle = spec.color; arenaCtx.lineWidth = 4 * dpr; arenaCtx.stroke();
  }
  const cross = battle.overheated ? '#FF3D6E' : spec.color;
  arenaCtx.strokeStyle = cross; arenaCtx.lineWidth = 2.5 * dpr;
  const g = (battle.scopeOn ? 10 : 16) * dpr, ln = 20 * dpr;
  arenaCtx.beginPath(); arenaCtx.arc(cx, cy, g + 12 * dpr, 0, Math.PI * 2); arenaCtx.stroke();
  arenaCtx.beginPath();
  arenaCtx.moveTo(cx - g - ln, cy); arenaCtx.lineTo(cx - g, cy);
  arenaCtx.moveTo(cx + g, cy); arenaCtx.lineTo(cx + g + ln, cy);
  arenaCtx.moveTo(cx, cy - g - ln); arenaCtx.lineTo(cx, cy - g);
  arenaCtx.moveTo(cx, cy + g); arenaCtx.lineTo(cx, cy + g + ln);
  arenaCtx.stroke();

  document.getElementById('fx-damage').style.opacity = battle.dmgFlash;
  document.getElementById('fx-flash').style.opacity = battle.flashAlpha;
  document.getElementById('fx-smoke').style.opacity = battle.smokeAlpha;

  updateBattleHud();
  battle.raf = requestAnimationFrame(battleLoop);
}

/* ---- Drag-to-Aim Fallback ---- */
let dragging = false, activePointerId = null, lastX = 0, lastY = 0;
const bv = document.getElementById('battle-view');
bv.addEventListener('pointerdown', (e) => {
  if (e.target.closest('button') || dragging) return;
  dragging = true; activePointerId = e.pointerId; lastX = e.clientX; lastY = e.clientY;
});
window.addEventListener('pointermove', (e) => {
  if (!dragging || !battle.active || e.pointerId !== activePointerId) return;
  battle.dragYaw = Math.max(-65, Math.min(65, battle.dragYaw - (e.clientX - lastX) * 0.16));
  battle.dragPitch = Math.max(-38, Math.min(38, battle.dragPitch - (e.clientY - lastY) * 0.12));
  lastX = e.clientX; lastY = e.clientY;
});
const endDrag = (e) => {
  if (activePointerId !== null && e.pointerId !== activePointerId) return;
  dragging = false; activePointerId = null;
};
window.addEventListener('pointerup', endDrag);
window.addEventListener('pointercancel', endDrag);

/* ---- Event Wiring ---- */
document.querySelectorAll('.nav-btn').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-btn').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.tab-panel').forEach((p) => p.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add('active');
  });
});

document.getElementById('btn-open-arsenal').addEventListener('click', () => document.querySelector('[data-tab="arsenal"]').click());
document.getElementById('btn-save-name').addEventListener('click', () => {
  const val = document.getElementById('callsign-input').value.trim().slice(0, 24);
  if (!val) return;
  state.displayName = val; saveProfile(); renderAll(); toast('تم تحديث الاسم');
});
document.getElementById('btn-claim-daily').addEventListener('click', () => {
  if (state.dailyClaimDay >= epochDay()) return;
  state.dailyClaimDay = epochDay();
  state.coins += 180;
  state.boxes.common = (state.boxes.common || 0) + 1;
  if (Math.random() < 0.35) state.boxes.rare = (state.boxes.rare || 0) + 1;
  saveProfile(); renderAll(); playSweep(523, 880, 180, 0.2); toast('تم استلام مكافأة اليوم!');
});

document.getElementById('callsign-input').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') document.getElementById('btn-save-name').click();
});

function askSafety(action) { pendingSafetyAction = action; document.getElementById('safety-modal').classList.remove('hidden'); }
document.getElementById('btn-safety-cancel').addEventListener('click', () => {
  pendingSafetyAction = null;
  document.getElementById('safety-modal').classList.add('hidden');
});
document.getElementById('btn-safety-confirm').addEventListener('click', () => {
  requestMotionPermission();
  document.getElementById('safety-modal').classList.add('hidden');
  const fn = pendingSafetyAction; pendingSafetyAction = null; fn?.();
});

document.getElementById('btn-mode-solo').addEventListener('click', () => askSafety(() => startBattle('solo')));
document.getElementById('btn-mode-ffa').addEventListener('click', () => askSafety(() => createRoom('ffa')));
document.getElementById('btn-mode-teams').addEventListener('click', () => askSafety(() => createRoom('teams')));

document.getElementById('btn-open-join').addEventListener('click', () => {
  const input = document.getElementById('join-code-input');
  input.value = '';
  document.getElementById('join-modal').classList.remove('hidden');
  setTimeout(() => input.focus(), 50);
});
document.getElementById('btn-join-cancel').addEventListener('click', () => document.getElementById('join-modal').classList.add('hidden'));
document.getElementById('join-code-input').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') document.getElementById('btn-join-confirm').click();
});
document.getElementById('btn-join-confirm').addEventListener('click', () => {
  const code = document.getElementById('join-code-input').value.trim().toUpperCase();
  if (!/^[A-Z0-9]{4}$/.test(code)) return toast('الكود يجب أن يكون 4 أحرف أو أرقام');
  document.getElementById('join-modal').classList.add('hidden');
  askSafety(() => joinRoom(code));
});

document.getElementById('btn-copy-code').addEventListener('click', () => {
  if (!activeRoom) return;
  const code = activeRoom.code;
  if (navigator.clipboard?.writeText) {
    navigator.clipboard.writeText(code).then(() => toast(`تم نسخ ${code}`)).catch(() => toast(`الكود: ${code}`));
  } else {
    try {
      const ta = document.createElement('textarea');
      ta.value = code;
      ta.style.position = 'fixed';
      ta.style.opacity = '0';
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      document.body.removeChild(ta);
      toast(`تم نسخ ${code}`);
    } catch {
      toast(`الكود: ${code}`);
    }
  }
});
function mutateMyRoom(mutator) {
  if (!activeRoom) return;
  const latest = loadRooms()[activeRoom.code] || activeRoom;
  if (!latest.players || !latest.players[TAB_UID]) return;
  mutator(latest);
  activeRoom = latest;
  broadcastRoom(latest);
}

document.getElementById('btn-team-alpha').addEventListener('click', () => {
  mutateMyRoom((room) => { room.players[TAB_UID].team = 'alpha'; });
});
document.getElementById('btn-team-beta').addEventListener('click', () => {
  mutateMyRoom((room) => { room.players[TAB_UID].team = 'beta'; });
});
document.getElementById('btn-room-start').addEventListener('click', () => {
  mutateMyRoom((room) => { room.status = 'playing'; });
});
document.getElementById('btn-room-leave').addEventListener('click', () => {
  leaveRoom();
  document.getElementById('room-view').classList.add('hidden');
  document.getElementById('hub-view').classList.remove('hidden');
});

document.getElementById('btn-fire').addEventListener('click', fireShot);
document.getElementById('btn-swap-weapon').addEventListener('click', () => {
  if (!battle.active) return;
  battle.usingPrimary = !battle.usingPrimary;
  updateBattleHud();
});
document.getElementById('btn-scope-toggle').addEventListener('click', () => {
  if (!battle.active) return;
  battle.scopeOn = !battle.scopeOn;
  updateBattleHud();
});
document.getElementById('btn-enable-camera').addEventListener('click', () => {
  requestMotionPermission();
  enableWebRtcCamera();
});
document.getElementById('btn-arena-exit').addEventListener('click', exitBattle);
document.getElementById('btn-match-return').addEventListener('click', exitBattle);
document.getElementById('btn-powerup-fire').addEventListener('click', () => {
  if (!battle.active) return;
  const now = Date.now();
  if (now < battle.puReadyAt) return;
  const pu = powerUpById(state.powerUp);
  battle.puReadyAt = now + pu.cd * 1000;
  playSweep(440, 1320, 200, 0.2); showBanner(pu.name);
  if (pu.id === 'cooldown') { battle.heat = 0; battle.overheated = false; }
  else if (pu.id === 'flashbang') { battle.flashAlpha = 0.85; battle.stunUntil = now + 4000; }
  else if (pu.id === 'smoke') { battle.smokeUntil = now + 5000; }
  else if (pu.id === 'regen_shield') { battle.hp = Math.min(100, battle.hp + 40); battle.shield = Math.min(60, battle.shield + 45); }
});

document.getElementById('btn-gs-upgrade').addEventListener('click', () => {
  if (!gunsmithDraft) return;
  const { cfg } = gunsmithDraft;
  const cost = cfg.level * 140;
  if (cfg.level >= 10) return;
  if (state.coins < cost) return toast('عملات غير كافية!');
  state.coins -= cost; cfg.level += 1;
  state.configs[gunsmithDraft.weaponId] = { ...cfg };
  saveProfile(); renderGunsmith(); renderAll(); toast(`تمت الترقية إلى Lv.${cfg.level}!`);
});
document.getElementById('btn-gs-save').addEventListener('click', () => {
  if (!gunsmithDraft) return;
  state.configs[gunsmithDraft.weaponId] = { ...gunsmithDraft.cfg };
  saveProfile(); renderAll();
  document.getElementById('gunsmith-modal').classList.add('hidden');
  toast('تم حفظ تعديلات السلاح');
});
document.getElementById('btn-gs-close').addEventListener('click', () => document.getElementById('gunsmith-modal').classList.add('hidden'));
document.getElementById('btn-loot-dismiss').addEventListener('click', () => document.getElementById('loot-modal').classList.add('hidden'));

document.addEventListener('keydown', (e) => {
  if (e.key !== 'Escape') return;
  ['safety-modal', 'join-modal', 'gunsmith-modal', 'loot-modal'].forEach((id) => {
    document.getElementById(id)?.classList.add('hidden');
  });
  pendingSafetyAction = null;
});

renderAll();
