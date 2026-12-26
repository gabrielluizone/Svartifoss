(() => {
  const { tm, D, C, TAU, lerp, clamp, half, rgba, mix, rng, T, line, cover, memo, glow, poly } = L;
  // Basalt. The place the app is named after. The waterfall is the playhead and lights the rock it has passed.
  const cols = (() => {
    const r = rng(77),
      o = [];
    let x = -6;
    while (x < 232) {
      const w = 13 + r() * 4.5;
      o.push({ x, w, b: 112 + r() * 24 + Math.abs(x + w / 2 - C) * 0.05, t: 33 + r() * 5 });
      x += w;
    }
    return o;
  })();
  const rock = (g, s, lit) => {
    for (const c of cols) {
      const { x, w, b, t } = c,
        d = 4.2,
        a = x + w * 0.27,
        e = x + w * 0.73;
      const face = (p, sh, hl) => {
        g.save();
        poly(g, p);
        g.clip();
        if (lit) {
          cover(g, s.tr.img, 0, 24, D, 118, 1, 0.5, 0.46);
          g.fillStyle = `rgba(0,0,0,${sh})`;
          g.fillRect(x - 1, 0, w + 2, D);
          if (hl) {
            g.fillStyle = `rgba(255,255,255,${hl})`;
            g.fillRect(x - 1, 0, w + 2, D);
          }
        } else {
          g.fillStyle = mix('#000000', '#54545c', 1 - sh * 1.05);
          g.fillRect(x - 1, 0, w + 2, D);
          const q = g.createLinearGradient(0, t, 0, b);
          q.addColorStop(0, 'rgba(0,0,0,.45)');
          q.addColorStop(0.6, 'rgba(0,0,0,.1)');
          q.addColorStop(1, 'rgba(0,0,0,.35)');
          g.fillStyle = q;
          g.fillRect(x - 1, 0, w + 2, D);
        }
        g.restore();
      };
      face(
        [
          [x, t + 1.5],
          [a, t - 1.5],
          [a, b - d],
          [x, b],
        ],
        0.42,
      );
      face(
        [
          [a, t - 1.5],
          [e, t - 1.5],
          [e, b - d],
          [a, b - d],
        ],
        0.04,
        0.07,
      );
      face(
        [
          [e, t - 1.5],
          [x + w, t + 1.5],
          [x + w, b],
          [e, b - d],
        ],
        0.62,
      );
      poly(g, [
        [x, b],
        [a, b - d],
        [e, b - d],
        [x + w, b],
        [e, b + d],
        [a, b + d],
      ]);
      g.fillStyle = lit ? mix('#0a0a0c', s.P.m.a30, 0.75) : '#111114';
      g.fill();
      g.strokeStyle = 'rgba(0,0,0,.75)';
      g.lineWidth = 0.6;
      g.stroke();
    }
  };
  LAYOUTS.push({
    key: 'basalt',
    name: 'Basalt',
    draw: (g, s) => {
      const P = s.P,
        k = g.k,
        X = lerp(12, 213, s.p);
      g.drawImage(
        memo('rockd' + s.tr.id, D, D, k, (x) => rock(x, s, false)),
        0,
        0,
        D,
        D,
      );
      g.save();
      g.beginPath();
      g.rect(0, 0, X, D);
      g.clip();
      g.drawImage(
        memo('rockl' + s.tr.id, D, D, k, (x) => rock(x, s, true)),
        0,
        0,
        D,
        D,
      );
      g.restore();
      const top = 31,
        pool = 151;
      let q = g.createLinearGradient(X - 16, 0, X + 16, 0);
      q.addColorStop(0, 'rgba(0,0,0,0)');
      q.addColorStop(0.32, 'rgba(0,0,0,.72)');
      q.addColorStop(0.68, 'rgba(0,0,0,.72)');
      q.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = q;
      g.fillRect(X - 16, top, 32, pool - top - 6);
      const ice = s.e < 0.5;
      const rn = rng(9);
      for (let i = 0; i < 15; i++) {
        const u = (i / 14) * 2 - 1,
          x0 = X + u * 4.6,
          x1 = X + u * (ice ? 3.2 : 8.2),
          al = (0.32 + rn() * 0.6) * (1 - Math.abs(u) * 0.55) * (ice ? 0.62 : 1);
        const q = g.createLinearGradient(0, top, 0, pool);
        const c = mix(P.m.a80, '#ffffff', 0.55 + rn() * 0.45);
        const ph = (s.t * 0.9 * (0.7 + rn() * 0.6) + rn()) % 1;
        q.addColorStop(0, rgba(c, al));
        q.addColorStop(clamp(ph, 0.01, 0.98), rgba(c, al));
        q.addColorStop(clamp(ph + 0.05, 0.02, 0.99), rgba(c, al * 0.38));
        q.addColorStop(1, rgba(c, al * 0.75));
        g.strokeStyle = q;
        g.lineWidth = 0.7 + rn() * 0.9;
        g.beginPath();
        g.moveTo(x0, top - 1);
        g.quadraticCurveTo(x0, top + 30, x1, pool);
        g.stroke();
      }
      if (!ice) glow(g, X, pool - 1, 25, mix(P.m.a80, '#ffffff', 0.5), 0.5);
      for (let i = 0; i < (ice ? 0 : 4); i++) {
        const y = pool + 1 + i * 3.1,
          h = Math.min(half(y, 8), 16 + i * 24);
        g.strokeStyle = rgba(mix(P.m.a80, '#ffffff', 0.3), 0.55 - 0.12 * i);
        g.lineWidth = 0.8;
        g.beginPath();
        g.ellipse(X, y, h, 1.2 + i * 0.5, 0, 0, TAU);
        g.save();
        g.beginPath();
        g.rect(0, pool - 4, D, 20);
        g.clip();
        g.beginPath();
        g.ellipse(X, y, h, 1.2 + i * 0.6, 0, 0, TAU);
        g.stroke();
        g.restore();
      }
      tm(g, s, s.clock, C, 20, { f: 'SpaceG', s: 12.5, c: 'rgba(255,255,255,.72)' });
      line(g, s.tr.title, C, 183, { f: 'SpaceG', s: 19, w: 600, c: '#fff' }, 2 * half(183, 13), 12);
      line(g, s.tr.artist, C, 200, { f: 'SpaceG', s: 12.5, w: 400, c: P.m.a80 }, 2 * half(200, 13));
    },
    alwaysOn: (g, s) => {
      const X = lerp(12, 213, s.p);
      g.strokeStyle = 'rgba(255,255,255,.34)';
      g.lineWidth = 0.9;
      for (const c of cols) {
        const { x, w, b } = c,
          d = 4.2,
          a = x + w * 0.27,
          e = x + w * 0.73;
        poly(g, [
          [x, b],
          [a, b - d],
          [e, b - d],
          [x + w, b],
          [e, b + d],
          [a, b + d],
        ]);
        g.stroke();
        g.beginPath();
        g.moveTo(x, b);
        g.lineTo(x, b - 26);
        g.stroke();
      }
      g.strokeStyle = 'rgba(255,255,255,.85)';
      for (const u of [-3, 0, 3]) {
        g.beginPath();
        g.moveTo(X + u, 60);
        g.lineTo(X + u * 1.6, 151);
        g.stroke();
      }
      T(g, s.clock, C, 56, { f: 'SpaceG', s: 32, w: 300, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, 183, { f: 'SpaceG', s: 15, w: 500, c: 'rgba(255,255,255,.62)' }, 160);
    },
  });
})();
