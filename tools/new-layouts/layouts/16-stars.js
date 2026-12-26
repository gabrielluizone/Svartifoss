(() => {
  const { tm, C, TAU, lerp, clamp, half, rgba, mix, rng, T, line, circ, pol, glow } = L;
  // Stars. Every song has a constellation of its own, made from its name. The line reaches the next star as it plays.
  const sky = (tr) => {
    if (tr.sky) return tr.sky;
    const r = rng(tr.h),
      n = 8 + Math.floor(r() * 3),
      pts = [];
    let tries = 0;
    while (pts.length < n && tries++ < 4000) {
      const a = r() * TAU,
        q = Math.sqrt(r()) * 76,
        x = C + q * Math.cos(a) * 1.08,
        y = 88 + q * Math.sin(a) * 0.72;
      if (y < 38 || y > 146 || Math.hypot(x - C, y - C) > 92) continue;
      if (pts.every((p) => Math.hypot(p.x - x, p.y - y) > 31)) pts.push({ x, y, m: 0.45 + r() * 0.55 });
    }
    // shortest open path, so the line never crosses itself much
    let best = null;
    for (let st = 0; st < pts.length; st++) {
      const left = pts.map((_, i) => i),
        o = [left.splice(st, 1)[0]];
      while (left.length) {
        const l = pts[o.at(-1)];
        left.sort((a, b) => Math.hypot(pts[a].x - l.x, pts[a].y - l.y) - Math.hypot(pts[b].x - l.x, pts[b].y - l.y));
        o.push(left.shift());
      }
      for (let it = 0; it < 40; it++)
        for (let i = 0; i < o.length - 1; i++)
          for (let j = i + 1; j < o.length; j++) {
            const len = (z) => z.slice(1).reduce((s, v, k) => s + Math.hypot(pts[v].x - pts[z[k]].x, pts[v].y - pts[z[k]].y), 0);
            const z = [...o.slice(0, i), ...o.slice(i, j + 1).reverse(), ...o.slice(j + 1)];
            if (len(z) < len(o) - 0.01) o.splice(0, o.length, ...z);
          }
      const L1 = o.slice(1).reduce((s, v, k) => s + Math.hypot(pts[v].x - pts[o[k]].x, pts[v].y - pts[o[k]].y), 0);
      if (!best || L1 < best.L) best = { L: L1, o };
    }
    let o = best.o.map((i) => pts[i]);
    if (o[0].x > o.at(-1).x) o.reverse();
    const seg = o.slice(1).map((p, i) => Math.hypot(p.x - o[i].x, p.y - o[i].y));
    const dust = [];
    for (let i = 0; i < 70; i++) {
      const a = r() * TAU,
        q = Math.sqrt(r()) * 108;
      dust.push([C + q * Math.cos(a), C + q * Math.sin(a), 0.25 + r() * 0.6, 0.12 + r() * 0.45]);
    }
    return (tr.sky = { o, seg, tot: seg.reduce((a, b) => a + b, 0), dust });
  };
  LAYOUTS.push({
    key: 'stars',
    name: 'Stars',
    draw: (g, s) => {
      const P = s.P,
        K = sky(s.tr);
      g.strokeStyle = 'rgba(255,255,255,.07)';
      g.lineWidth = 0.7;
      for (const r of [36, 66, 96]) {
        circ(g, C, C, r);
        g.stroke();
      }
      for (let i = 0; i < 12; i++) {
        const [x0, y0] = pol(36, (i * TAU) / 12),
          [x1, y1] = pol(108, (i * TAU) / 12);
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
      }
      circ(g, C, C, 108);
      g.strokeStyle = 'rgba(255,255,255,.16)';
      g.stroke();
      for (let i = 0; i < 72; i++) {
        const a = (i / 72) * TAU;
        const [x0, y0] = pol(108, a),
          [x1, y1] = pol(i % 6 ? 105.6 : 103, a);
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
      }
      for (const [x, y, r, a] of K.dust) {
        if (y > 158 && Math.abs(x - C) < 80) continue;
        circ(g, x, y, r);
        g.fillStyle = `rgba(255,255,255,${a})`;
        g.fill();
      }
      g.save();
      g.setLineDash([1.2, 3.4]);
      g.strokeStyle = 'rgba(255,255,255,.34)';
      g.lineWidth = 1;
      g.beginPath();
      K.o.forEach((p, i) => (i ? g.lineTo(p.x, p.y) : g.moveTo(p.x, p.y)));
      g.stroke();
      g.restore();
      let d = K.tot * s.p,
        head = K.o[0],
        reached = 0;
      g.beginPath();
      g.moveTo(head.x, head.y);
      for (let i = 0; i < K.seg.length; i++) {
        const u = clamp(d / K.seg[i]);
        head = { x: lerp(K.o[i].x, K.o[i + 1].x, u), y: lerp(K.o[i].y, K.o[i + 1].y, u) };
        g.lineTo(head.x, head.y);
        if (u < 1) break;
        reached = i + 1;
        d -= K.seg[i];
      }
      g.strokeStyle = P.m.a80;
      g.lineWidth = 1.5;
      g.lineJoin = 'round';
      g.stroke();
      K.o.forEach((p, i) => {
        const on = i <= reached,
          c = on ? [P.m.a80, P.s.a80, P.t.a80][i % 3] : '#ffffff',
          r = 1.5 + p.m * 2.2;
        const tw = on ? 1 + 0.12 * Math.sin(s.t * 2.3 + i * 2) * s.e : 1;
        if (on) glow(g, p.x, p.y, r * 5.4 * tw, c, 0.75);
        circ(g, p.x, p.y, r * (on ? 1 : 0.72));
        g.fillStyle = on ? mix(c, '#ffffff', 0.72) : 'rgba(255,255,255,.55)';
        g.fill();
        if (on && p.m > 0.7) {
          g.strokeStyle = rgba(mix(c, '#ffffff', 0.5), 0.7);
          g.lineWidth = 0.7;
          const l = r * 3.4 * tw;
          g.beginPath();
          g.moveTo(p.x - l, p.y);
          g.lineTo(p.x + l, p.y);
          g.moveTo(p.x, p.y - l);
          g.lineTo(p.x, p.y + l);
          g.stroke();
        }
      });
      glow(g, head.x, head.y, 9, '#ffffff', 0.8);
      circ(g, head.x, head.y, 1.8);
      g.fillStyle = '#fff';
      g.fill();
      tm(g, s, s.clock, C, 21, { f: 'Marcellus', s: 13, c: 'rgba(255,255,255,.72)' });
      const t = s.tr.title;
      line(g, t, C, 178, { f: 'Marcellus', s: 21, c: '#fff', ls: 0.5 }, 2 * half(176, 16), 13);
      line(g, s.tr.artist, C, 195, { f: 'Marcellus', s: 13, c: P.m.a80, ls: 0.3 }, 2 * half(196, 16));
    },
    alwaysOn: (g, s) => {
      const K = sky(s.tr);
      g.strokeStyle = 'rgba(255,255,255,.3)';
      g.lineWidth = 1;
      g.beginPath();
      K.o.forEach((p, i) => (i ? g.lineTo(p.x, p.y) : g.moveTo(p.x, p.y)));
      g.stroke();
      K.o.forEach((p, i) => {
        circ(g, p.x, p.y, 1.4 + p.m * 1.5);
        g.fillStyle = i / K.o.length <= s.p ? '#fff' : 'rgba(255,255,255,.45)';
        g.fill();
      });
      T(g, s.clock, C, 182, { f: 'Marcellus', s: 29, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, 200, { f: 'Marcellus', s: 13, c: 'rgba(255,255,255,.6)' }, 120);
    },
  });
})();
