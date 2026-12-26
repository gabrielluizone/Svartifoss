(() => {
  const { scratch, block, tm, R, C, TAU, rgba, mmss, T, line, circ, pol } = L;
  // Kaleido. The cover through a kaleidoscope. Sixteen mirrored wedges, lit one by one.
  LAYOUTS.push({
    key: 'kaleido',
    name: 'Kaleido',
    draw: (g, s) => {
      const P = s.P,
        n = 16,
        w = TAU / n,
        k = g.k,
        rot = s.t * 0.05;
      const all = (x) => {
        for (let i = 0; i < n; i++) {
          x.save();
          x.translate(C, C);
          x.rotate(i * w - Math.PI / 2);
          if (i & 1) {
            x.rotate(w);
            x.scale(1, -1);
          }
          x.beginPath();
          x.moveTo(0, 0);
          x.arc(0, 0, R + 3, -0.004, w + 0.004);
          x.closePath();
          x.clip();
          x.rotate(-0.55 + rot);
          x.drawImage(s.tr.img, -46, -88, 205, 205);
          x.restore();
        }
      };
      const [c, x] = scratch('kaleido', k);
      all(x);
      g.drawImage(c, 0, 0, c.width / k, c.height / k);
      g.beginPath();
      g.moveTo(C, C);
      g.arc(C, C, R + 3, -Math.PI / 2 + TAU * s.p, -Math.PI / 2 + TAU);
      g.closePath();
      g.fillStyle = 'rgba(0,0,0,.72)';
      g.fill();
      const r = 62;
      circ(g, C, C, r + 2.4);
      g.fillStyle = '#000';
      g.fill();
      circ(g, C, C, r);
      g.strokeStyle = rgba(P.m.a80, 0.4);
      g.lineWidth = 1;
      g.stroke();
      T(g, s.clock, C, C - 39, { f: 'Outfit', s: 13, c: 'rgba(255,255,255,.7)' });
      block(g, s, C - 35, C + 37, 106, { f: 'Outfit', s: 21, w: 600, c: '#fff' }, { f: 'Outfit', s: 13, c: P.m.a80 }, 2, 14);
      tm(g, s, mmss(s.pos), C, C + 50, { f: 'Outfit', s: 11.5, c: 'rgba(255,255,255,.55)' });
    },
    alwaysOn: (g, s) => {
      for (let i = 0; i < 16; i++) {
        const a = (i / 16) * TAU - Math.PI / 2;
        const [x0, y0] = pol(68, a),
          [x1, y1] = pol(108, a),
          [x2, y2] = pol(88, a + TAU / 32);
        g.strokeStyle = `rgba(255,255,255,${i / 16 <= s.p ? 0.6 : 0.2})`;
        g.lineWidth = 1;
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x2, y2);
        g.lineTo(x1, y1);
        g.stroke();
      }
      T(g, s.clock, C, C + 6, { f: 'Outfit', s: 38, w: 300, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, C + 27, { f: 'Outfit', s: 13, c: 'rgba(255,255,255,.62)' }, 108);
    },
  });
})();
