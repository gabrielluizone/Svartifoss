// Every shape here moves only in ways an AnimatedVectorDrawable can do: groups that move and grow,
// clip paths that change, trimmed strokes, alpha.
const W = 1080, H = 1920, PW = 720, PH = 1560;
const [D1, D2, D3] = MARK.map(d => new Path2D(d));
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const seg = (t, a, b) => clamp((t - a) / (b - a));
const lerp = (a, b, k) => a + (b - a) * k;
function bez(x1, y1, x2, y2) {
  const f = (a, b, t) => 3 * a * t * (1 - t) ** 2 + 3 * b * t * t * (1 - t) + t ** 3;
  return x => { if (x <= 0) return 0; if (x >= 1) return 1; let l = 0, h = 1;
    for (let i = 0; i < 30; i++) { const m = (l + h) / 2; f(x1, x2, m) < x ? l = m : h = m; } return f(y1, y2, l); };
}
const E = { std: bez(.2, 0, 0, 1), dec: bez(0, 0, 0, 1), acc: bez(.4, 0, 1, 1), fall: x => x ** 1.8, out: bez(.2, .7, .3, 1),
  lin: x => x, io: bez(.4, 0, .2, 1),
  back: (s = 1.7) => x => { x = clamp(x) - 1; return 1 + (s + 1) * x ** 3 + s * x * x; },
  spring: (f = 2.2, d = 5) => x => x <= 0 ? 0 : x >= 1 ? 1 : 1 - Math.exp(-d * x) * Math.cos(f * Math.PI * x) * (1 - x * .0) };
const LIGHT = { bg: '#FFFFFF', ink: '#55776F', on: '#FFFFFF', soft: 'rgba(85,119,111,' };
const DARK = { bg: '#0A0A0A', ink: '#87A89F', on: '#0A0A0A', soft: 'rgba(135,168,159,' };

let c;
function group(fn, { x = 0, y = 0, s = 1, sx = s, sy = s, px = 0, py = 0, r = 0, a = 1 } = {}) {
  c.save(); c.globalAlpha *= a; c.translate(x + px, y + py); c.rotate(r); c.scale(sx, sy); c.translate(-px, -py); fn(); c.restore();
}
const clipRect = (x, y, w, h, fn) => { if (w <= 0 || h <= 0) return; c.save(); c.beginPath(); c.rect(x, y, w, h); c.clip(); fn(); c.restore(); };
// A strand of water: runs along the lip from the right, then falls. Both ends of it are round.
function strand(path, left, right, lipRight, lip, fall, bottom, ink) {
  if (lip <= 0) return;
  const m = (left + right) / 2, w = (right - left) / 2 + 1;
  c.save(); c.beginPath();
  if (lip < 1) { const reach = lerp(0, lipRight - left + 8, lip); c.ellipse(lipRight + 2, 8, reach, Math.max(18, reach * .8), 0, 0, 7); c.save(); c.clip(); c.beginPath(); c.rect(left - 3, -4, lipRight - left + 8, 30); c.clip(); c.fillStyle = ink; c.fill(path); c.restore(); }
  else {
    const y = lerp(24, bottom + 4, fall);
    c.moveTo(left - 3, -4); c.lineTo(lipRight + 4, -4); c.lineTo(lipRight + 4, 27); c.lineTo(m + w, 27); c.lineTo(m + w, Math.max(27, y - w));
    c.arc(m, Math.max(27, y - w), w, 0, Math.PI); c.lineTo(left - 3, -4); c.closePath(); c.clip(); c.fillStyle = ink; c.fill(path);
  }
  c.restore();
}
const HEAD = { x: 29.75, y: 121.65, rx: 29.45, ry: 28.75 };
function head(scale, ink, stretch = 0) {
  if (scale <= 0) return;
  group(() => { c.beginPath(); c.ellipse(HEAD.x, HEAD.y, HEAD.rx, HEAD.ry, 0, 0, 7); c.fillStyle = ink; c.fill(); },
    { px: 51.5, py: 124, sx: scale * (1 + stretch), sy: scale * (1 - stretch) });
}
const dot = (x, y, r, ink, a = 1) => { if (a <= 0 || r <= 0) return; c.save(); c.globalAlpha *= a; c.beginPath(); c.arc(x, y, r, 0, 7); c.fillStyle = ink; c.fill(); c.restore(); };
const stem1 = fn => { c.save(); c.beginPath(); c.moveTo(43.2, -6); c.lineTo(103, -6); c.lineTo(103, 30); c.lineTo(59.9, 30); c.lineTo(59.9, 120); c.arc(51.55, 120, 8.35, 0, Math.PI); c.closePath(); c.clip(); fn(); c.restore(); };

/* 1. The water runs off the lip and falls, strand by strand. The first one fills the note. */
function waterfall(t, ink) {
  const land = E.spring(2.4, 5.2)(seg(t, 505, 1000));
  const push = seg(t, 505, 560) * (1 - E.out(seg(t, 560, 900))) * 3.2;
  group(() => {
    strand(D3, 97.6, 113, 154, E.lin(seg(t, 0, 110)), E.fall(seg(t, 95, 350)), 129, ink);
    strand(D2, 71.4, 86.9, 104, E.lin(seg(t, 90, 160)), E.fall(seg(t, 145, 415)), 129, ink);
    stem1(() => strand(D1, 43.5, 60, 78, E.lin(seg(t, 160, 230)), E.fall(seg(t, 215, 500)), 116, ink));
    if (t > 470) head(t < 505 ? .22 * seg(t, 470, 505) : lerp(.22, 1, land), ink);
  }, { y: push });
  // What is left of the water drips off the two strands that end in the air.
  for (const [x, at] of [[105.3, 350], [79.1, 415]]) {
    const k = seg(t, at, at + 330);
    if (k > 0 && k < 1) dot(x, 127 + 40 * E.fall(k), lerp(4.6, 2.6, k), ink, 1 - seg(k, .6, 1));
  }
  // And jumps out of the note where the first one landed.
  for (const [x0, dx, up, r, d] of [[22, -24, 24, 3.1, 0], [30, -9, 33, 2.4, 25], [14, -20, 11, 2.2, 45]]) {
    const k = seg(t, 545 + d, 925 + d);
    if (k > 0 && k < 1) dot(x0 + dx * k, 97 - 4 * up * k * (1 - k) + 22 * k * k, r * (1 - .35 * k), ink, 1 - seg(k, .62, 1));
  }
}
/* 2. One line draws the note, then it fills. */
function line(t, ink) {
  const fill = E.io(seg(t, 560, 820)), w = lerp(3.4, 0, E.io(seg(t, 640, 860)));
  group(() => {
    [[D3, 0, 366], [D2, 70, 312], [D1, 130, 460]].forEach(([p, at, len], i) => {
      const k = E.std(seg(t, at, at + 560));
      if (k <= 0) return;
      if (fill > 0) { c.save(); c.globalAlpha *= fill; c.fillStyle = ink; c.fill(p); c.restore(); }
      if (w > .05) { c.save(); c.strokeStyle = ink; c.lineWidth = w; c.lineCap = 'round'; c.lineJoin = 'round';
        const L = LEN[i]; c.setLineDash([L * k, L * 2]); c.clip === 0; c.stroke(p); c.restore(); }
    });
  }, { px: 76.5, py: 76, s: lerp(.92, 1, E.dec(seg(t, 0, 900))) });
}
/* 3. The three bars the app shows while it waits play a beat and become the note. */
function bars(t, ink) {
  const base = 128.8, cols = [[43.6, 59.9], [71.4, 86.9], [97.6, 113]];
  const beat = [[0, 34, 120, 62, 230, 88, 340, 46, 440, 105], [30, 30, 150, 104, 270, 52, 380, 90, 480, 105], [60, 26, 170, 70, 290, 104, 400, 60, 520, 105]];
  const height = b => { if (t <= b[0]) return 0; let h0 = 0, t0 = b[0] - 60;
    for (let i = 0; i < b.length; i += 2) { const e = b[i] + 60; if (t < e) return lerp(h0, b[i + 1], E.io(seg(t, t0, e))); h0 = b[i + 1]; t0 = e; } return h0; };
  cols.forEach(([l, r], i) => { const h = height(beat[i]); if (h <= 0) return; const w = r - l, y = base - Math.max(h, w);
    c.beginPath(); c.roundRect(l, y, w, base - y, w / 2); c.fillStyle = ink; c.fill(); });
  // The curves on top open to the right, one after the other.
  [[D1, 43.4, 60, 78, 480], [D2, 71.3, 87, 104, 525], [D3, 97.5, 113, 154, 570]].forEach(([p, l, r, far, at], i) => {
    const k = E.io(seg(t, at, at + 270)); if (k <= 0) return; const m = (l + r) / 2;
    c.save(); c.beginPath(); c.rect(l - 1, -4, far - l + 6, i === 0 ? 96 : 60); c.clip();
    c.beginPath(); c.arc(m, 30, lerp(7, far - m + 26, k), 0, 7); c.clip(); c.fillStyle = ink; c.fill(p); c.restore();
  });
  if (t > 540) head(E.back(2.1)(seg(t, 540, 830)), ink);
}
/* 4. A drop falls, opens into the round icon and sends out two waves. */
function drop(t, ink, pal, dpUnit) {
  const R = 118; // of the disc, in the units of the mark
  const cx = 76.5, cy = 76, fall = E.fall(seg(t, 0, 240));
  for (const [at, to] of [[250, 1.66], [340, 1.42]]) {
    const k = E.dec(seg(t, at, at + 620)); if (k <= 0 || k >= 1) continue;
    c.save(); c.globalAlpha *= (1 - k) * .55; c.beginPath(); c.arc(cx, cy, R * lerp(.35, to, k), 0, 7); c.lineWidth = lerp(9, 1.5, k); c.strokeStyle = ink; c.stroke(); c.restore();
  }
  if (t < 240) { const y = lerp(-168, 0, fall), st = 1 + .55 * fall;
    c.save(); c.globalAlpha *= seg(t, 0, 70); c.translate(cx, cy + y); c.scale(lerp(.5, 1, E.out(seg(t, 0, 110))), lerp(.5, 1, E.out(seg(t, 0, 110)))); c.beginPath(); c.moveTo(0, -17 * st * 1.35); c.bezierCurveTo(4, -17 * st, 13, -6, 13, 3); c.arc(0, 3, 13, 0, Math.PI); c.bezierCurveTo(-13, -6, -4, -17 * st, 0, -17 * st * 1.35);
    c.fillStyle = ink; c.fill(); c.restore(); return; }
  const open = lerp(.11, 1, E.back(1.5)(seg(t, 240, 560)));
  const sq = Math.sin(seg(t, 240, 420) * Math.PI) * .10;
  c.save(); c.translate(cx, cy); c.scale(1 + sq, 1 - sq); c.beginPath(); c.arc(0, 0, R * open, 0, 7); c.fillStyle = ink; c.fill(); c.restore();
  c.save(); c.beginPath(); c.arc(cx, cy, R * open, 0, 7); c.clip();
  group(() => {
    const u = t - 330;
    strand(D3, 97.6, 113, 154, E.lin(seg(u, 0, 80)), E.fall(seg(u, 70, 270)), 129, pal.on);
    strand(D2, 71.4, 86.9, 104, E.lin(seg(u, 60, 110)), E.fall(seg(u, 100, 320)), 129, pal.on);
    stem1(() => strand(D1, 43.5, 60, 78, E.lin(seg(u, 110, 160)), E.fall(seg(u, 150, 380)), 116, pal.on));
    if (u > 360) head(E.back(2)(seg(u, 360, 640)), pal.on);
  }, { px: 76.5, py: 76, s: .82 });
  c.restore();
}
const OPTIONS = [
  { key: 'cachoeira', name: '1 · Cachoeira', note: 'A água escorre, cai e enche a nota', len: 960, exit: 380, unit: .70 },
  { key: 'traco', name: '2 · Traço', note: 'Uma linha desenha a nota e ela se preenche', len: 900, exit: 280, unit: .70 },
  { key: 'barras', name: '3 · Barras', note: 'As três barras do app tocam e viram a nota', len: 860, exit: 300, unit: .70 },
  { key: 'gota', name: '4 · Gota', note: 'Uma gota cai, abre o ícone e vira o app', len: 1010, exit: 420, unit: .48 }];
let LEN = [];
function icon(i, t, pal) {
  const o = OPTIONS[i], s = o.unit * 2; // dp to px at 320 dpi
  c.save(); c.translate(PW / 2 - 76.5 * s, PH / 2 - 76 * s); c.scale(s, s);
  [waterfall, line, bars, drop][i](t, pal.ink, pal, s); c.restore();
}
/* What is on the phone at a given moment. Zero is the tap on the icon. */
const OPEN = 300, START = 150;
function phone(i, t, theme, imgs) {
  const o = OPTIONS[i], pal = theme === 'dark' ? DARK : LIGHT, app = imgs[theme];
  c.save(); c.beginPath(); c.rect(0, 0, PW, PH); c.clip();
  const end = START + o.len + 60, k = seg(t, end, end + o.exit);
  if (t < OPEN) home(theme, t);
  if (t >= end) c.drawImage(app, 0, 0, PW, PH);
  if (t > 0 && k < 1) {
    const q = E.std(seg(t, 0, OPEN));
    const box = { x: lerp(ICON.x, 0, q), y: lerp(ICON.y, 0, q), w: lerp(ICON.s, PW, q), h: lerp(ICON.s, PH, q) };
    c.save();
    if (i === 0) c.translate(0, PH * 1.02 * E.acc(k));
    if (i === 1) c.globalAlpha = 1 - E.io(k);
    if (i === 2) c.globalAlpha = 1 - E.io(seg(k, .15, 1));
    c.beginPath(); c.roundRect(box.x, box.y, box.w, box.h, lerp(ICON.s / 2, 0, q));
    if (i === 3 && k > 0) { const r = 900 * E.std(k); c.moveTo(PW / 2 + r, PH / 2); c.arc(PW / 2, PH / 2, r, 0, 2 * Math.PI); }
    c.clip('evenodd');
    c.fillStyle = pal.bg; c.fillRect(0, 0, PW, PH);
    if (t < START + 60 && t < OPEN) { /* the launcher's icon gives way to the splash */
      const a = 1 - seg(t, 60, 200); if (a > 0) { c.save(); c.globalAlpha *= a; launcherIcon(box.x + box.w / 2, box.y + box.h / 2, lerp(ICON.s, 210, q)); c.restore(); } }
    c.save();
    if (i === 1 || i === 2) { const z = i === 1 ? lerp(1, 1.12, E.acc(k)) : lerp(1, .86, E.acc(k)); c.translate(PW / 2, PH / 2); c.scale(z, z); c.translate(-PW / 2, -PH / 2); }
    icon(i, t - START, pal); c.restore();
    c.restore();
    if (i === 3 && k > 0) { const r = 900 * E.std(k); c.save(); c.globalAlpha = 1 - k; c.beginPath(); c.arc(PW / 2, PH / 2, r, 0, 7); c.lineWidth = 26 * (1 - k); c.strokeStyle = pal.ink; c.stroke(); c.restore(); }
  }
  c.restore();
}
const ICON = { x: 412, y: 1004, s: 116 };
function launcherIcon(x, y, s) {
  c.save(); c.beginPath(); c.arc(x, y, s / 2, 0, 7); c.fillStyle = '#55776F'; c.fill();
  const u = s / 290; c.translate(x - 76.5 * u, y - 76 * u); c.scale(u, u); c.fillStyle = '#fff'; [D1, D2, D3].forEach(p => c.fill(p)); c.restore();
}
function home(theme, t) {
  const g = c.createLinearGradient(0, 0, PW, PH), d = theme === 'dark';
  g.addColorStop(0, d ? '#1B2A33' : '#B9CFD6'); g.addColorStop(.55, d ? '#22312E' : '#D8DECF'); g.addColorStop(1, d ? '#0F1513' : '#A9BDB2');
  c.fillStyle = g; c.fillRect(0, 0, PW, PH);
  c.fillStyle = d ? 'rgba(255,255,255,.92)' : 'rgba(20,30,28,.85)'; c.font = '400 92px G'; c.textAlign = 'left'; c.fillText('10:09', 52, 250); c.font = '400 30px G'; c.fillText('sex., 25 de dez.', 56, 300);
  for (let r = 0; r < 2; r++) for (let n = 0; n < 4; n++) { const x = 64 + n * 174 + 0, y = 1004 + r * 196;
    if (r === 0 && n === 2) { if (t <= 0) launcherIcon(ICON.x + ICON.s / 2, ICON.y + ICON.s / 2, ICON.s * (t < -40 ? 1 : lerp(1, .92, seg(t, -120, 0)))); continue; }
    c.beginPath(); c.arc(x + 58, y + 58, 58, 0, 7); c.fillStyle = d ? 'rgba(255,255,255,.13)' : 'rgba(255,255,255,.55)'; c.fill(); }
}
function frame(i, t, theme, label, imgs) {
  c.setTransform(1, 0, 0, 1, 0, 0); c.globalAlpha = 1; c.fillStyle = '#15191A'; c.fillRect(0, 0, W, H);
  const o = OPTIONS[i]; c.textAlign = 'center'; c.fillStyle = '#fff'; c.font = '700 54px G'; c.fillText(o.name, W / 2, 92);
  c.fillStyle = '#9FB0AC'; c.font = '400 33px G'; c.fillText(o.note, W / 2, 146);
  const s = 1.04, x = (W - PW * s) / 2, y = 186;
  c.fillStyle = '#2B3132'; c.beginPath(); c.roundRect(x - 12, y - 12, PW * s + 24, PH * s + 24, 68); c.fill();
  c.save(); c.beginPath(); c.roundRect(x, y, PW * s, PH * s, 56); c.clip(); c.translate(x, y); c.scale(s, s); phone(i, t, theme, imgs); c.restore();
  c.textAlign = 'center'; c.fillStyle = '#9FB0AC'; c.font = '400 32px G'; c.fillText(label, W / 2, H - 38);
}
