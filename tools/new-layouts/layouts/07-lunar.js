(() => {
  const { scratch, pausedOn, C, TAU, clamp, half, rgba, rng, T, line, circ, px, glow, clock } = L;
  // Lunar. The cover is a moon. New at the start of the song, full at the end.
  LAYOUTS.push({
    key: 'lunar',
    name: 'Lunar',
    draw: (g, s) => {
      const P = s.P,
        x = C,
        y = 91,
        r = 62,
        p = clamp(s.p, 0.015, 1);
      const rn = rng(s.tr.h);
      for (let i = 0; i < 26; i++) {
        const a = rn() * TAU,
          q = 70 + rn() * 40;
        const sx = C + q * Math.cos(a),
          sy = C + q * Math.sin(a);
        if (Math.hypot(sx - x, sy - y) < r + 7 || sy > 158) continue;
        circ(g, sx, sy, 0.35 + rn() * 0.55);
        g.fillStyle = `rgba(255,255,255,${0.18 + rn() * 0.45})`;
        g.fill();
      }
      glow(g, x - r * 0.45, y, r * 1.75, P.m.a60, 0.1 + 0.22 * p);
      g.save();
      circ(g, x, y, r);
      g.clip();
      g.drawImage(s.tr.img, x - r, y - r, 2 * r, 2 * r);
      g.fillStyle = 'rgba(0,0,0,.84)';
      g.fillRect(x - r, y - r, 2 * r, 2 * r);
      g.restore();
      const k = g.k,
        [c, m] = scratch('moon', k);
      m.filter = `blur(${2.6 * k}px)`;
      const ex = r * (1 - 2 * p);
      m.beginPath();
      m.arc(x, y, r + 4, Math.PI / 2, -Math.PI / 2);
      m.ellipse(x, y, Math.abs(ex), r + 4, 0, -Math.PI / 2, Math.PI / 2, ex > 0);
      m.closePath();
      m.fill();
      m.filter = 'none';
      m.globalCompositeOperation = 'source-in';
      m.drawImage(s.tr.img, x - r, y - r, 2 * r, 2 * r);
      m.globalCompositeOperation = 'source-atop';
      const q = m.createRadialGradient(x - r * 0.35, y - r * 0.35, r * 0.1, x, y, r);
      q.addColorStop(0, 'rgba(255,255,255,.12)');
      q.addColorStop(0.55, 'rgba(0,0,0,0)');
      q.addColorStop(1, 'rgba(0,0,0,.55)');
      m.fillStyle = q;
      m.fillRect(x - r, y - r, 2 * r, 2 * r);
      g.save();
      circ(g, x, y, r);
      g.clip();
      g.setTransform(1, 0, 0, 1, 0, 0);
      g.drawImage(c, 0, 0);
      g.restore();
      g.save();
      circ(g, x, y, r);
      g.clip();
      circ(g, x, y, r);
      g.strokeStyle = rgba(P.m.a80, 0.22);
      g.lineWidth = 1.2;
      g.stroke();
      g.restore();
      if (s.e < 0.5) pausedOn(g, x, y, 21);
      clock(g, s, { f: 'Marcellus', s: 13, y: 19 });
      line(g, s.tr.title, C, 180, { f: 'Marcellus', s: 20, c: '#fff' }, 2 * half(178, 16), 13);
      line(g, s.tr.artist, C, 197, { f: 'Marcellus', s: 12.5, c: P.m.a80 }, 2 * half(197, 16));
    },
    alwaysOn: (g, s) => {
      const x = C,
        y = 91,
        r = 62,
        p = clamp(s.p, 0.02, 1),
        ex = r * (1 - 2 * p);
      g.strokeStyle = 'rgba(255,255,255,.20)';
      g.lineWidth = 1;
      circ(g, x, y, r);
      g.stroke();
      g.beginPath();
      g.arc(x, y, r, Math.PI / 2, -Math.PI / 2);
      g.ellipse(x, y, Math.abs(ex), r, 0, -Math.PI / 2, Math.PI / 2, ex > 0);
      g.closePath();
      g.strokeStyle = 'rgba(255,255,255,.75)';
      g.lineWidth = 1.3;
      g.stroke();
      T(g, s.clock, C, y + 11, { f: 'Marcellus', s: 32, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, 180, { f: 'Marcellus', s: 17, c: 'rgba(255,255,255,.66)' }, 170);
    },
  });
})();
