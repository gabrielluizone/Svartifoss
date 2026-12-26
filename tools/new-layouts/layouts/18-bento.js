(() => {
  const { R, C, half, rgba, mix, mmss, T, line, rr, cover, play } = L;
  // Bento. Everything at a glance. The play tile is also the progress bar.
  LAYOUTS.push({
    key: 'bento',
    name: 'Bento',
    draw: (g, s) => {
      const P = s.P,
        G = 4,
        x1 = 127,
        y1 = 79,
        y2 = 150,
        q = 5;
      const tile = (x, y, w, h, c) => {
        rr(g, x, y, w, h, q);
        g.fillStyle = c;
        g.fill();
      };
      const dk = '#1b1b1d';
      g.save();
      rr(g, -4, -4, x1 + 4 - G / 2, y2 + 4 - G / 2, q);
      g.clip();
      cover(g, s.tr.img, -4, -4, x1 + 4, y2 + 4, 1, 0.5, 0.5);
      g.restore();
      const nx = x1 + G / 2;
      tile(nx, -6, 110, y1 + 6 - G / 2, dk);
      T(g, s.clock, nx + 36, 59, { f: 'GSans', s: 25, c: '#fff' });
      tile(nx, y1 + G / 2, 110, y2 - y1 - G, mix('#000000', P.m.a40, 0.55));
      g.save();
      rr(g, nx, y1 + G / 2, 110, y2 - y1 - G, q);
      g.clip();
      g.fillStyle = P.m.a80;
      g.fillRect(nx, y1, (R * 2 - nx - 2) * s.p, y2 - y1);
      g.restore();
      const cx = nx + 45,
        cy = (y1 + y2) / 2;
      const pg = (c) => play(g, cx, cy, 17, s.playing, c);
      pg(P.m.a90);
      g.save();
      g.beginPath();
      g.rect(nx, y1, (R * 2 - nx - 2) * s.p, y2 - y1);
      g.clip();
      pg(P.m.a12);
      g.restore();
      tile(-6, y2 + G / 2, 240, 90, dk);
      line(g, s.tr.title, C, 175, { f: 'GSansB', s: 19, w: 700, c: '#fff' }, 2 * half(176, 16), 13);
      line(g, s.tr.artist, C, 192, { f: 'GSans', s: 13.5, c: P.m.a80 }, 2 * half(193, 16), 10);
      T(g, '−' + mmss(s.left), C, 208, { f: 'GSans', s: 11.5, c: 'rgba(255,255,255,.6)' });
    },
    alwaysOn: (g, s) => {
      g.strokeStyle = 'rgba(255,255,255,.36)';
      g.lineWidth = 1.2;
      g.beginPath();
      g.moveTo(C, 14);
      g.moveTo(8, 151);
      g.lineTo(217, 151);
      g.stroke();
      T(g, s.clock, C, C + 8, { f: 'GSans', s: 54, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, 176, { f: 'GSans', s: 16, c: 'rgba(255,255,255,.66)' }, 170);
    },
  });
})();
