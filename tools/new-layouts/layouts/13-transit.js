(() => {
  const { pausedOn, C, lerp, clamp, half, rgba, mix, mmss, T, line, fitWrap, circ, rr, cover } = L;
  // Transit. The queue is a line. The train is the playhead and the next song is the next station.
  LAYOUTS.push({
    key: 'transit',
    name: 'Transit',
    draw: (g, s) => {
      const P = s.P,
        x = 56,
        y0 = 47,
        y1 = 94,
        y2 = 176,
        col = P.m.a60,
        yt = lerp(y1 + 24, y2 - 13, s.p);
      const seg = (pts, c, w) => {
        g.beginPath();
        pts.forEach(([a, b], i) => (i ? g.lineTo(a, b) : g.moveTo(a, b)));
        g.strokeStyle = c;
        g.lineWidth = w;
        g.lineJoin = 'round';
        g.lineCap = 'butt';
        g.stroke();
      };
      seg(
        [
          [x + 34, -2],
          [x + 34, 2],
          [x, 36],
          [x, y1],
        ],
        mix('#000000', col, 0.42),
        8,
      );
      seg(
        [
          [x, y2],
          [x, 192],
          [x + 36, 228],
        ],
        mix('#000000', col, 0.42),
        8,
      );
      seg(
        [
          [x, y1],
          [x, y2],
        ],
        mix('#000000', col, 0.42),
        8,
      );
      seg(
        [
          [x, y1],
          [x, yt],
        ],
        col,
        8,
      );
      const st = (y, r, c) => {
        circ(g, x, y, r);
        g.fillStyle = '#000';
        g.fill();
        g.strokeStyle = c;
        g.lineWidth = 2.4;
        g.stroke();
      };
      st(y0, 5, 'rgba(255,255,255,.55)');
      st(y2, 6.4, '#fff');
      const rr0 = 22;
      circ(g, x, y1, rr0 + 3.6);
      g.fillStyle = '#fff';
      g.fill();
      circ(g, x, y1, rr0 + 1);
      g.fillStyle = '#000';
      g.fill();
      g.save();
      circ(g, x, y1, rr0);
      g.clip();
      cover(g, s.tr.img, x - rr0, y1 - rr0, 2 * rr0, 2 * rr0);
      g.restore();
      if (s.e < 0.5) pausedOn(g, x, y1, rr0);
      rr(g, x - 6.6, yt - 10, 13.2, 20, 4.4);
      g.fillStyle = '#fff';
      g.fill();
      g.fillStyle = col;
      rr(g, x - 4.2, yt + 2.2, 8.4, 4.8, 1.4);
      g.fill();
      rr(g, x - 4.2, yt - 7.2, 8.4, 7, 1.4);
      g.fillStyle = 'rgba(0,0,0,.78)';
      g.fill();
      const tx = x + rr0 + 11;
      line(g, s.q(-1).title, x + 15, y0 + 4.4, { f: 'Inter', s: 12, w: 500, c: 'rgba(255,255,255,.5)', al: 'left' }, 118);
      const o = { f: 'Inter', s: 21, w: 750, c: '#fff', al: 'left', ls: -0.4 };
      const f = fitWrap(g, s.tr.title, o, (i, z) => C + half(y1 - 6 + i * z, 9) - tx, 2, 13);
      const lh = f.s * 1.1;
      const yb = y1 - ((f.l.length - 1) * lh + Math.max(17, lh - 1) + f.s * 0.8) / 2 + f.s * 0.8;
      f.l.forEach((l, i) => T(g, l, tx, yb + i * lh, { ...o, s: f.s }));
      line(
        g,
        s.tr.artist,
        tx,
        yb + (f.l.length - 1) * lh + Math.max(17, lh - 1),
        { f: 'Inter', s: 13, w: 500, c: P.m.a80, al: 'left' },
        112,
      );
      T(g, mmss(s.left), x + 15, clamp(yt + 4.4, yb + (f.l.length - 1) * lh + Math.max(17, lh - 1) + 16, y2 - 11), {
        f: 'Inter',
        s: 12,
        w: 600,
        c: 'rgba(255,255,255,.72)',
        al: 'left',
      });
      line(g, s.q(1).title, x + 15, y2 + 4.8, { f: 'Inter', s: 14, w: 600, c: 'rgba(255,255,255,.86)', al: 'left' }, 112);
      T(g, s.clock, C + 18, 22, { f: 'Inter', s: 12.5, w: 500, c: 'rgba(255,255,255,.72)' });
    },
    alwaysOn: (g, s) => {
      const x = 56,
        y1 = 94,
        y2 = 176;
      g.strokeStyle = 'rgba(255,255,255,.4)';
      g.lineWidth = 1.2;
      g.beginPath();
      g.moveTo(x, 30);
      g.lineTo(x, 196);
      g.stroke();
      for (const y of [y1, y2]) {
        circ(g, x, y, 7);
        g.fillStyle = '#000';
        g.fill();
        g.strokeStyle = 'rgba(255,255,255,.8)';
        g.lineWidth = 1.4;
        g.stroke();
      }
      const yt = lerp(y1 + 12, y2 - 12, s.p);
      circ(g, x, yt, 3);
      g.fillStyle = '#fff';
      g.fill();
      T(g, s.clock, x + 18, y1 - 16, { f: 'Inter', s: 32, w: 300, c: 'rgba(255,255,255,.9)', al: 'left' });
      line(g, s.tr.title, x + 18, y1 + 6, { f: 'Inter', s: 16, w: 600, c: 'rgba(255,255,255,.75)', al: 'left' }, 120);
      line(g, s.q(1).title, x + 18, y2 + 5, { f: 'Inter', s: 13, w: 500, c: 'rgba(255,255,255,.5)', al: 'left' }, 108);
    },
  });
})();
