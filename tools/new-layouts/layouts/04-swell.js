(() => {
  const { tm, D, C, lerp, half, rgba, mix, mmss, T, W, line, fitWrap, clock } = L;
  // Swell. The cover is water. It rises as the song plays, and the sea goes flat on pause.
  LAYOUTS.push({
    key: 'swell',
    name: 'Swell',
    draw: (g, s) => {
      const P = s.P,
        L0 = lerp(212, 14, s.p),
        e = s.e;
      const wv = (x, ph, A) => A * e * (Math.sin(x * 0.045 + s.t * 1.6 + ph) + 0.45 * Math.sin(x * 0.097 - s.t * 2.1 + ph * 1.7));
      const path = (ph, A, dy) => {
        g.beginPath();
        g.moveTo(-2, D + 2);
        for (let x = -2; x <= D + 2; x += 3) g.lineTo(x, L0 + dy + wv(x, ph, A));
        g.lineTo(D + 2, D + 2);
        g.closePath();
      };
      path(2.1, 4.6, -5.5);
      g.fillStyle = rgba(P.m.a60, 0.34);
      g.fill();
      g.save();
      path(0, 4.2, 0);
      g.clip();
      g.drawImage(s.tr.img, 0, 0, D, D);
      const q = g.createLinearGradient(0, L0, 0, D);
      q.addColorStop(0, 'rgba(0,0,0,.10)');
      q.addColorStop(0.5, 'rgba(0,0,0,.34)');
      q.addColorStop(1, 'rgba(0,0,0,.62)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      g.restore();
      g.beginPath();
      for (let x = -2; x <= D + 2; x += 3) {
        const y = L0 + wv(x, 0, 4.2);
        x < 0 ? g.moveTo(x, y) : g.lineTo(x, y);
      }
      g.strokeStyle = mix(P.m.a80, '#ffffff', 0.55);
      g.lineWidth = 1.5;
      g.stroke();
      const o = { f: 'Urbanist', s: 35, w: 800 };
      const f = fitWrap(g, s.tr.title, o, (i, z) => 2 * half(C - 10 + (i - 0.5) * z, 24), 3, 19);
      const lh = f.s * 1.0;
      const y0 = C - ((f.l.length - 1) * lh) / 2 + f.s * 0.3 - 7;
      const words = (ink, ink2) => {
        f.l.forEach((l, i) => T(g, l, C, y0 + i * lh, { ...o, s: f.s, c: ink }));
        line(g, s.tr.artist, C, y0 + f.l.length * lh - f.s * 0.16, { f: 'Urbanist', s: 15, w: 600, c: ink2 }, 150);
      };
      words(P.m.a80, rgba(P.m.a80, 0.72));
      g.save();
      path(0, 4.2, 0);
      g.clip();
      g.save();
      g.shadowColor = 'rgba(0,0,0,.45)';
      g.shadowBlur = 7 * g.k;
      words('#fff', 'rgba(255,255,255,.86)');
      g.restore();
      g.restore();
      const wet = L0 < 24;
      clock(g, s, { f: 'Urbanist', w: 600, s: 13, c: wet ? '#fff' : 'rgba(255,255,255,.72)' });
      tm(g, s, mmss(s.pos), C, 205, { f: 'Urbanist', s: 12, w: 600, c: 'rgba(255,255,255,.9)' });
    },
    alwaysOn: (g, s) => {
      const y = lerp(212, 14, s.p);
      const h = half(y, 2),
        oc = { f: 'Urbanist', s: 40, w: 400 },
        ot = { f: 'Urbanist', s: 14, w: 500 },
        gapH =
          y > C - 34 && y < C + 5 ? W(g, s.clock, oc) / 2 + 9 : y >= C + 5 && y < C + 29 ? Math.min(75, W(g, s.tr.title, ot) / 2) + 8 : 0;
      g.strokeStyle = 'rgba(255,255,255,.55)';
      g.lineWidth = 1.2;
      g.beginPath();
      if (gapH) {
        g.moveTo(C - h, y);
        g.lineTo(C - gapH, y);
        g.moveTo(C + gapH, y);
        g.lineTo(C + h, y);
      } else {
        g.moveTo(C - h, y);
        g.lineTo(C + h, y);
      }
      g.stroke();
      T(g, s.clock, C, C - 2, { f: 'Urbanist', s: 40, w: 400, c: 'rgba(255,255,255,.88)' });
      line(g, s.tr.title, C, C + 22, { f: 'Urbanist', s: 14, w: 500, c: 'rgba(255,255,255,.62)' }, 150);
    },
  });
})();
