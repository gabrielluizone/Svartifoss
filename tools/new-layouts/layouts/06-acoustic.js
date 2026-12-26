(() => {
  const { tm, D, R, C, TAU, half, rgba, mix, mmss, T, line, circ, pol, poly } = L;
  // Acoustic. The round screen is the mouth of a guitar. The rosette is the progress, and each string gap holds one line.
  LAYOUTS.push({
    key: 'acoustic',
    name: 'Acoustic',
    draw: (g, s) => {
      const P = s.P,
        rh = 87;
      g.save();
      circ(g, C, C, rh);
      g.clip();
      g.drawImage(s.tr.img, C - rh, C - rh, 2 * rh, 2 * rh);
      let q = g.createRadialGradient(C, C - 4, rh * 0.2, C, C, rh);
      q.addColorStop(0, 'rgba(0,0,0,.50)');
      q.addColorStop(0.72, 'rgba(0,0,0,.60)');
      q.addColorStop(1, 'rgba(0,0,0,.93)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      g.restore();
      const ring = (r, c, w) => {
        circ(g, C, C, r);
        g.strokeStyle = c;
        g.lineWidth = w;
        g.stroke();
      };
      ring(88.6, rgba(P.m.a80, 0.5), 0.8);
      ring(91.2, rgba(P.m.a80, 0.26), 0.7);
      ring(107.4, rgba(P.m.a80, 0.26), 0.7);
      ring(110, rgba(P.m.a80, 0.5), 0.8);
      const n = 60,
        r1 = 93.2,
        r2 = 105.4,
        rm = (r1 + r2) / 2;
      for (let i = 0; i < n; i++) {
        const a0 = -Math.PI / 2 + (i / n) * TAU,
          a1 = a0 + TAU / n,
          m = (a0 + a1) / 2,
          on = (i + 0.5) / n <= s.p,
          k = on ? 1 : 0.2;
        const P4 = (r, a) => pol(r, a);
        poly(g, [P4(r1, m), P4(rm, a1 - 0.006), P4(r2, m), P4(rm, a0 + 0.006)]);
        g.fillStyle = rgba(i % 2 ? P.m.a70 : P.s.a80, on ? 1 : 0.17);
        g.fill();
        for (const [ra, rb] of [
          [r1, rm],
          [r2, rm],
        ]) {
          poly(g, [P4(ra, a1 - 0.05), P4(ra, a1 + 0.05), P4(rb + (ra < rb ? -1.6 : 1.6), a1)]);
          g.fillStyle = rgba(P.t.a70, on ? 0.8 : 0.11);
          g.fill();
        }
      }
      const ys = [50.5, 75.5, 100, 125, 149.5, 174],
        wd = [2.5, 2.05, 1.65, 1.25, 1, 0.8];
      ys.forEach((y, i) => {
        const h = half(y, 0),
          amp = s.e * [2.6, 2.3, 2.0, 1.7, 1.4, 1.1][i] * (0.55 + 0.45 * Math.sin(s.t * 0.8 + i * 1.9));
        const col = i < 3 ? mix('#cfa66b', P.m.a80, 0.35) : mix('#e9ebee', P.m.a80, 0.18);
        const str = (o, al, w) => {
          g.beginPath();
          for (let x = C - h; x <= C + h + 0.1; x += h / 24) {
            const u = (x - C + h) / (2 * h),
              yy = y + o * Math.sin(Math.PI * u);
            x === C - h ? g.moveTo(x, yy) : g.lineTo(x, yy);
          }
          g.strokeStyle = rgba(col, al);
          g.lineWidth = w;
          g.stroke();
        };
        g.save();
        g.translate(0, 1.8);
        g.beginPath();
        g.moveTo(C - h, y);
        g.lineTo(C + h, y);
        g.strokeStyle = 'rgba(0,0,0,.55)';
        g.lineWidth = wd[i] + 0.8;
        g.stroke();
        g.restore();
        if (amp > 0.2) {
          for (const f of [-1, -0.6, 0.6, 1]) str(amp * f, 0.3, wd[i] * 0.75);
          str(amp * Math.sin(s.t * 31 + i * 2), 0.95, wd[i]);
        } else str(0, 0.95, wd[i]);
        if (i < 3) {
          g.save();
          g.setLineDash([0.7, 1.1]);
          str(amp > 0.2 ? amp * Math.sin(s.t * 31 + i * 2) : 0, 0.0, wd[i]);
          g.restore();
        }
      });
      T(g, s.clock, C, 68, { f: 'Fraunces', s: 13.5, w: 500, c: 'rgba(255,255,255,.82)' });
      g.save();
      g.shadowColor = 'rgba(0,0,0,.8)';
      g.shadowBlur = 6 * g.k;
      line(g, s.tr.title, C, 119.5, { f: 'Fraunces', s: 21, w: 600, c: '#fff' }, 156, 12);
      line(g, s.tr.artist, C, 142, { f: 'Fraunces', s: 14, w: 400, c: P.m.a80 }, 146);
      g.restore();
      tm(g, s, mmss(s.pos), C, 166.5, { f: 'Fraunces', s: 12, w: 400, c: 'rgba(255,255,255,.7)' });
    },
    alwaysOn: (g, s) => {
      const ys = [50.5, 75.5, 100, 125, 149.5, 174],
        wd = [1.6, 1.4, 1.2, 1, 0.9, 0.8];
      ys.forEach((y, i) => {
        const h = half(y, 24);
        g.beginPath();
        g.moveTo(C - h, y);
        g.lineTo(C + h, y);
        g.strokeStyle = 'rgba(255,255,255,.4)';
        g.lineWidth = wd[i];
        g.stroke();
      });
      circ(g, C, C, R - 14);
      g.strokeStyle = 'rgba(255,255,255,.25)';
      g.lineWidth = 1;
      g.stroke();
      T(g, s.clock, C, 95, { f: 'Fraunces', s: 23, w: 400, c: 'rgba(255,255,255,.92)' });
      line(g, s.tr.title, C, 119, { f: 'Fraunces', s: 16, w: 500, c: 'rgba(255,255,255,.7)' }, 150);
    },
  });
})();
