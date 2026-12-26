(() => {
  const { pausedOn, block, C, TAU, rad, rgba, mmss, T, line, circ, pol, cover, px, at } = L;
  // Satellite. The cover itself is the playhead. It goes once around the screen per song, dragging a ribbon of its own colours.
  LAYOUTS.push({
    key: 'satellite',
    name: 'Satellite',
    draw: (g, s) => {
      const P = s.P,
        ro = 87,
        rd = 22,
        a0 = -Math.PI / 2,
        a = a0 + TAU * s.p,
        n = 44,
        d = px(s.tr, n);
      g.lineWidth = 1;
      g.strokeStyle = 'rgba(255,255,255,.16)';
      circ(g, C, C, ro);
      g.stroke();
      const [nx, ny] = pol(ro, a0);
      const nt = s.q(1);
      circ(g, nx, ny, 10.5);
      g.fillStyle = '#000';
      g.fill();
      g.save();
      circ(g, nx, ny, 8.5);
      g.clip();
      cover(g, nt.img, nx - 9, ny - 9, 18, 18);
      g.restore();
      const len = TAU * s.p;
      for (let j = 0; j < n; j++) {
        const off = ((j + 0.5) / n) * 2 - 1,
          r = ro - off * rd * 0.97;
        const edge = Math.sqrt(1 - off * off);
        const c = at(d, n, 0.1, (j + 0.5) / n),
          b = at(d, n, 0.24, (j + 0.5) / n);
        const m = [0, 1, 2].map((i) => ((c[i] + b[i]) / 2) | 0);
        const l = Math.min(len, rad(205)) * (0.5 + 0.5 * edge);
        const q = g.createConicGradient(a - l, C, C);
        const f = l / TAU;
        q.addColorStop(0, `rgba(${m},0)`);
        q.addColorStop(f * 0.55, `rgba(${m},.34)`);
        q.addColorStop(Math.min(1, f), `rgba(${m},.96)`);
        q.addColorStop(Math.min(1, f + 0.0001), `rgba(${m},0)`);
        q.addColorStop(1, `rgba(${m},0)`);
        g.strokeStyle = q;
        g.lineWidth = (2 * rd) / n + 0.35;
        g.beginPath();
        g.arc(C, C, r, a - l, a - 0.02);
        g.stroke();
      }
      const [x, y] = pol(ro, a);
      circ(g, x, y, rd + 2.2);
      g.fillStyle = '#000';
      g.fill();
      g.save();
      circ(g, x, y, rd);
      g.clip();
      cover(g, s.tr.img, x - rd, y - rd, 2 * rd, 2 * rd);
      g.restore();
      if (s.e < 0.5) pausedOn(g, x, y, rd);
      T(g, s.clock, C, C - 39, { f: 'Outfit', s: 13, w: 400, c: 'rgba(255,255,255,.66)' });
      block(g, s, C - 35, C + 37, 110, { f: 'Outfit', s: 23, w: 600, c: '#fff' }, { f: 'Outfit', s: 13.5, w: 400, c: P.m.a80 }, 2, 14);
      T(g, '−' + mmss(s.left), C, C + 50, { f: 'Outfit', s: 11.5, w: 400, c: 'rgba(255,255,255,.55)' });
    },
    alwaysOn: (g, s) => {
      const ro = 87,
        a = -Math.PI / 2 + TAU * s.p;
      g.strokeStyle = 'rgba(255,255,255,.22)';
      g.lineWidth = 1;
      circ(g, C, C, ro);
      g.stroke();
      const [x, y] = pol(ro, a);
      circ(g, x, y, 22);
      g.fillStyle = '#000';
      g.fill();
      g.strokeStyle = 'rgba(255,255,255,.7)';
      g.lineWidth = 1.3;
      g.stroke();
      T(g, s.clock, C, C + 4, { f: 'Outfit', s: 38, w: 300, c: 'rgba(255,255,255,.86)' });
      line(g, s.tr.title, C, C + 26, { f: 'Outfit', s: 12.5, w: 400, c: 'rgba(255,255,255,.6)' }, 112);
    },
  });
})();
