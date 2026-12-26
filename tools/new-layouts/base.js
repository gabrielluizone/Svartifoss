// What the approved layouts are drawn with. Every number is in dp of a 225 dp round watch.
(() => {
  const D = 225, R = D / 2, C = R, TAU = Math.PI * 2;
  const rad = (d) => d * Math.PI / 180;
  const lerp = (a, b, t) => a + (b - a) * t;
  const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
  const smooth = (a, b, x) => { const t = clamp((x - a) / (b - a)); return t * t * (3 - 2 * t); };
  // half the width of the glass at a height, less a margin
  const half = (y, pad = 0) => Math.sqrt(Math.max(0, (R - pad) ** 2 - (y - R) ** 2));
  const pol = (r, a, cx = C, cy = C) => [cx + r * Math.cos(a), cy + r * Math.sin(a)];

  const hx = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  const rgba = (h, a) => { const c = hx(h); return `rgba(${c[0]},${c[1]},${c[2]},${a})`; };
  const mix = (a, b, t) => {
    const x = hx(a), y = hx(b);
    return '#' + x.map((v, i) => Math.round(lerp(v, y[i], t)).toString(16).padStart(2, '0')).join('');
  };

  // The seed of a song: FNV-1a over the title and the artist, then mulberry32.
  const hash = (s) => { let h = 2166136261; for (const c of s) { h ^= c.codePointAt(0); h = Math.imul(h, 16777619); } return h >>> 0; };
  const rng = (seed) => {
    let a = seed >>> 0;
    return () => {
      a = a + 0x6D2B79F5 | 0;
      let t = Math.imul(a ^ a >>> 15, 1 | a);
      t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
      return ((t ^ t >>> 14) >>> 0) / 4294967296;
    };
  };
  const mmss = (ms) => { const s = Math.max(0, Math.floor(ms / 1000)); return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); };

  // Text style: f family, s size, w weight, st stretch, ls tracking, c colour, al alignment.
  const F = (g, o) => {
    g.font = `${o.w || 400} ${o.s}px "${o.f}"`;
    g.letterSpacing = (o.ls || 0) + 'px';
    g.fontStretch = o.st || 'normal';
    g.fontKerning = 'normal';
  };
  const W = (g, str, o) => { F(g, o); return g.measureText(str).width - (o.ls || 0); };
  const T = (g, str, x, y, o) => {
    F(g, o);
    g.fillStyle = o.c || '#fff';
    g.textAlign = o.al || 'center';
    g.textBaseline = 'alphabetic';
    const dx = (o.al || 'center') === 'center' ? (o.ls || 0) / 2 : 0;
    if (o.stroke) return outline(g, str, x + dx, y, o);
    g.fillText(str, x + dx, y);
  };
  // The outer edge only. The letters of a variable font are overlapping pieces, and a plain stroke
  // shows every seam.
  const outline = (g, str, x, y, o) => {
    const lw = o.lw || 1, w = W(g, str, o) + 12, h = o.s * 1.5;
    const m = memo(['ol', str, o.f, o.s, o.ls || 0, o.stroke, lw].join('|'), w, h, g.k, (q) => {
      F(q, o);
      q.textAlign = 'left';
      q.textBaseline = 'alphabetic';
      q.lineJoin = 'round';
      q.lineWidth = 2 * lw;
      q.strokeStyle = o.stroke;
      q.strokeText(str, 6, o.s * 1.1);
      q.globalCompositeOperation = 'destination-out';
      q.fillStyle = '#000';
      q.fillText(str, 6, o.s * 1.1);
    });
    g.drawImage(m, ((o.al || 'center') === 'center' ? x - (w - 12) / 2 : x) - 6, y - o.s * 1.1, m.width / g.k, m.height / g.k);
  };
  const cut = (g, str, o, max) => {
    let t = str;
    while (t.length > 2 && W(g, t, o) > max) t = t.slice(0, -2).trimEnd() + '…';
    return t;
  };
  // One line: smaller down to the floor, then an ellipsis.
  const line = (g, str, x, y, o, max, min = 10) => {
    let s = o.s;
    while (s > min && W(g, str, { ...o, s }) > max) s -= .5;
    T(g, cut(g, str, { ...o, s }, max), x, y, { ...o, s });
    return s;
  };
  // Words over at most n lines whose room depends on the line. Null when they do not fit.
  const wrap = (g, str, o, room, n) => {
    const out = [];
    let cur = '';
    for (const w of str.split(' ')) {
      const t = cur ? cur + ' ' + w : w;
      if (W(g, t, o) <= room(out.length)) { cur = t; continue; }
      if (cur) out.push(cur);
      cur = w;
      if (W(g, w, o) > room(out.length)) return null;
    }
    out.push(cur);
    return out.length <= n ? out : null;
  };
  const fitWrap = (g, str, o, room, n, min) => {
    for (let s = o.s; s >= min; s -= .5) {
      const l = wrap(g, str, { ...o, s }, (i) => room(i, s), n);
      if (l) return { s, l };
    }
    let t = str;
    while (t.length > 3) {
      t = t.slice(0, -2).trimEnd();
      const l = wrap(g, t + '…', { ...o, s: min }, (i) => room(i, min), n);
      if (l) return { s: min, l };
    }
    return { s: min, l: [t] };
  };
  // Title over artist, centred between two heights.
  const block = (g, s, y0, y1, room, o, oa, n, min) => {
    const f = fitWrap(g, s.tr.title, o, () => room, n, min), lh = f.s * 1.07, ah = oa.s * 1.3, h = lh * f.l.length + ah;
    let y = (y0 + y1) / 2 - h / 2 + f.s * .80;
    f.l.forEach((l) => { T(g, l, C, y, { ...o, s: f.s }); y += lh; });
    line(g, s.tr.artist, C, y - f.s * .80 + oa.s * .98, oa, room * .94, 10);
  };
  // Text along a circle. dir 1 reads clockwise (upper arc), -1 left to right along the lower arc.
  const arcText = (g, str, r, mid, dir, o, ink) => {
    F(g, o);
    const ch = [...str], w = ch.map((c) => g.measureText(c).width), tot = w.reduce((a, b) => a + b, 0) - (o.ls || 0);
    let a = mid - dir * tot / 2 / r;
    g.textAlign = 'center';
    g.textBaseline = 'alphabetic';
    ch.forEach((c, i) => {
      const m = a + dir * (w[i] - (o.ls || 0)) / 2 / r;
      g.save();
      g.translate(C + r * Math.cos(m), C + r * Math.sin(m));
      g.rotate(m + dir * Math.PI / 2);
      g.fillStyle = ink ? ink(i, ch.length, m) : o.c;
      g.letterSpacing = '0px';
      g.fillText(c, 0, 0);
      g.restore();
      a += dir * w[i] / r;
    });
  };
  const arcFit = (g, str, o, max, min) => {
    const z = { ...o };
    while (W(g, str, z) > max && z.s > min) z.s -= .5;
    return [cut(g, str, z, max), z];
  };

  const circ = (g, x, y, r) => { g.beginPath(); g.arc(x, y, r, 0, TAU); };
  const rr = (g, x, y, w, h, r) => { g.beginPath(); g.roundRect(x, y, w, h, r); };
  const poly = (g, p) => { g.beginPath(); p.forEach(([x, y], i) => i ? g.lineTo(x, y) : g.moveTo(x, y)); g.closePath(); };
  const glow = (g, x, y, r, c, a) => {
    const q = g.createRadialGradient(x, y, 0, x, y, r);
    q.addColorStop(0, rgba(c, a));
    q.addColorStop(.45, rgba(c, a * .38));
    q.addColorStop(1, rgba(c, 0));
    g.fillStyle = q;
    g.fillRect(x - r, y - r, 2 * r, 2 * r);
  };
  const cover = (g, img, x, y, w, h, z = 1, fx = .5, fy = .5) => {
    const s = img.width, k = Math.max(w, h) / s * z, sw = w / k, sh = h / k;
    g.drawImage(img, clamp(s * fx - sw / 2, 0, s - sw), clamp(s * fy - sh / 2, 0, s - sh), sw, sh, x, y, w, h);
  };

  // Pictures made once and kept, as the app has to do.
  const cache = new Map();
  const memo = (key, w, h, k, fn) => {
    const id = key + '@' + k;
    if (!cache.has(id)) {
      const c = new OffscreenCanvas(Math.ceil(w * k), Math.ceil(h * k)), x = c.getContext('2d');
      x.scale(k, k);
      fn(x);
      cache.set(id, c);
      if (cache.size > 150) cache.delete(cache.keys().next().value);
    }
    return cache.get(id);
  };
  const sheets = {};
  const scratch = (name, k) => {
    const n = Math.ceil(D * k), q = sheets[name] ??= new OffscreenCanvas(n, n);
    if (q.width !== n) q.width = q.height = n;
    const x = q.getContext('2d');
    x.reset();
    x.scale(k, k);
    return [q, x];
  };
  // The cover reduced to n by n, and one colour of it.
  const px = (tr, n) => {
    const id = 'px' + tr.id + n;
    if (!cache.has(id)) {
      let src = tr.img, s = src.width;
      while (s / 2 > n) {
        const h = new OffscreenCanvas(s / 2 | 0, s / 2 | 0);
        h.getContext('2d').drawImage(src, 0, 0, s / 2 | 0, s / 2 | 0);
        src = h;
        s = s / 2 | 0;
      }
      const x = new OffscreenCanvas(n, n).getContext('2d', { willReadFrequently: true });
      x.drawImage(src, 0, 0, n, n);
      cache.set(id, x.getImageData(0, 0, n, n).data);
    }
    return cache.get(id);
  };
  const at = (d, n, u, v) => {
    const x = clamp(Math.round(u * (n - 1)), 0, n - 1), y = clamp(Math.round(v * (n - 1)), 0, n - 1), i = (y * n + x) * 4;
    return [d[i], d[i + 1], d[i + 2]];
  };
  const blurred = (tr, r) => memo('blur' + tr.id + r, D, D, 1, (x) => {
    x.filter = `blur(${r}px)`;
    x.drawImage(tr.img, -r * 2, -r * 2, D + r * 4, D + r * 4);
  });
  const gray = (tr, b) => memo('gray' + tr.id + b, D, D, 2, (q) => {
    q.filter = `grayscale(1) brightness(${b})`;
    q.drawImage(tr.img, 0, 0, D, D);
  });

  const play = (g, x, y, r, playing, c) => {
    g.fillStyle = c;
    if (playing) {
      rr(g, x - r * .62, y - r * .8, r * .44, r * 1.6, r * .12);
      g.fill();
      rr(g, x + r * .18, y - r * .8, r * .44, r * 1.6, r * .12);
      g.fill();
    } else {
      poly(g, [[x - r * .5, y - r * .82], [x + r * .86, y], [x - r * .5, y + r * .82]]);
      g.fill();
    }
  };
  const skip = (g, x, y, r, next, c) => {
    g.save();
    g.translate(x, y);
    if (!next) g.scale(-1, 1);
    g.fillStyle = c;
    poly(g, [[-r * .8, -r * .75], [r * .45, 0], [-r * .8, r * .75]]);
    g.fill();
    g.fillRect(r * .5, -r * .75, r * .26, r * 1.5);
    g.restore();
  };
  // How a paused song shows: over the cover, or before a line that is still on screen.
  const pausedOn = (g, x, y, r, k = 1) => { circ(g, x, y, r); g.fillStyle = 'rgba(0,0,0,.5)'; g.fill(); play(g, x + r * .02, y, r * .56 * k, false, '#fff'); };
  const tm = (g, s, str, x, y, o) => {
    if (s.e >= .5) return T(g, str, x, y, o);
    const w = W(g, str, o), z = o.s * .36;
    T(g, str, x + z * 1.1, y, o);
    play(g, x - w / 2 - z * .55, y - o.s * .35, z, false, '#fff');
  };
  const clock = (g, s, o = {}) => T(g, s.clock, o.x ?? C, o.y ?? 19,
    { f: o.f || 'GSans', s: o.s || 12.5, w: o.w || 400, c: o.c || 'rgba(255,255,255,.72)', ls: o.ls || 0, al: o.al });

  window.L = { D, R, C, TAU, rad, lerp, clamp, smooth, half, pol, rgba, mix, hash, rng, mmss, F, W, T, line, wrap, fitWrap, block,
    arcText, arcFit, circ, rr, poly, glow, cover, memo, scratch, px, at, blurred, gray, play, skip, pausedOn, tm, clock };
  window.LAYOUTS = [];

  // s: i track, p progress 0..1, playing, t seconds since it opened, on (always on).
  // e is how much the drawing moves: 0 paused, 1 playing.
  window.paint = (g, layout, s, size) => {
    const k = size / D;
    g.save();
    g.setTransform(k, 0, 0, k, 0, 0);
    g.k = k;
    g.clearRect(0, 0, D, D);
    circ(g, C, C, R);
    g.clip();
    g.fillStyle = '#000';
    g.fillRect(0, 0, D, D);
    const n = TRACKS.length, tr = TRACKS[s.i], q = (j) => TRACKS[((s.i + j) % n + n) % n];
    const st = { clock: '10:08', h: 10, m: 8, playing: true, t: 0, ...s, tr, q, P: tr.pal, pos: tr.durationMs * s.p, left: tr.durationMs * (1 - s.p) };
    st.e = st.playing ? 1 : 0;
    (s.on ? layout.alwaysOn : layout.draw)(g, st);
    g.restore();
  };
})();
