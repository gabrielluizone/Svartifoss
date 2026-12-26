(() => {
  const { gray, C, TAU, clamp, half, rgba, mmss, T, line, circ, rr, memo, clock } = L;
  // Cassette. Two spools. The tape leaves one and fills the other with the real geometry of a cassette.
  LAYOUTS.push({
    key: 'cassette',
    name: 'Cassette',
    draw: (g, s) => {
      const P = s.P,
        y = 84,
        xl = C - 51,
        xr = C + 51,
        R1 = 54,
        r0 = 20,
        a = Math.sqrt(r0 * r0 + (R1 * R1 - r0 * r0) * (1 - s.p)),
        b = Math.sqrt(r0 * r0 + (R1 * R1 - r0 * r0) * s.p);
      const pack = (x, r, col, spin) => {
        g.save();
        circ(g, x, y, r);
        g.clip();
        if (col) g.drawImage(s.tr.img, x - R1, y - R1, 2 * R1, 2 * R1);
        else {
          const c = memo('gray' + s.tr.id, 120, 120, 2, (q) => {
            q.filter = 'grayscale(1) brightness(.42)';
            q.drawImage(s.tr.img, 0, 0, 120, 120);
          });
          g.drawImage(c, x - R1, y - R1, 2 * R1, 2 * R1);
        }
        for (let q = r0 + 1.5; q < r; q += 1.9) {
          circ(g, x, y, q);
          g.strokeStyle = 'rgba(0,0,0,.17)';
          g.lineWidth = 0.7;
          g.stroke();
        }
        const sh = g.createConicGradient(0.5, x, y);
        [
          [0, 0],
          [0.07, 0.2],
          [0.14, 0],
          [0.5, 0],
          [0.57, 0.16],
          [0.64, 0],
          [1, 0],
        ].forEach(([k, v]) => sh.addColorStop(k, `rgba(255,255,255,${v})`));
        g.fillStyle = sh;
        g.fillRect(x - r, y - r, 2 * r, 2 * r);
        g.restore();
        circ(g, x, y, r0);
        g.fillStyle = '#000';
        g.fill();
        circ(g, x, y, r0 - 3.2);
        g.strokeStyle = '#efece4';
        g.lineWidth = 2.6;
        g.stroke();
        g.save();
        g.translate(x, y);
        g.rotate(spin);
        g.fillStyle = '#efece4';
        for (let i = 0; i < 6; i++) {
          g.rotate(TAU / 6);
          g.beginPath();
          g.roundRect(-1.7, -r0 + 4, 3.4, 6.6, 1);
          g.fill();
        }
        g.restore();
      };
      const tx = (x, r, side) => [x + side * r * 0.72, y + r * 0.7];
      const w = s.t * 2.4;
      const tan = (px0, py0, x, r, sd) => {
        const dx = x - px0,
          dy = y - py0,
          L0 = Math.hypot(dx, dy),
          q = Math.asin(clamp(r / L0, -1, 1)),
          an = Math.atan2(dy, dx) + sd * q,
          len = Math.sqrt(Math.max(0, L0 * L0 - r * r));
        return [px0 + len * Math.cos(an), py0 + len * Math.sin(an)];
      };
      const tl = tan(33, 150, xl, a, -1),
        tr2 = tan(192, 150, xr, b, 1);
      g.strokeStyle = rgba(P.m.a70, 0.9);
      g.lineWidth = 1.4;
      g.beginPath();
      g.moveTo(...tl);
      g.lineTo(33, 150);
      g.stroke();
      g.beginPath();
      g.moveTo(33, 154);
      g.lineTo(192, 154);
      g.stroke();
      g.beginPath();
      g.moveTo(...tr2);
      g.lineTo(192, 150);
      g.stroke();
      pack(xl, a, false, (w * R1) / a);
      pack(xr, b, true, (w * R1) / b);
      for (const x of [35, 190]) {
        circ(g, x, 150, 4.4);
        g.fillStyle = '#efece4';
        g.fill();
        circ(g, x, 150, 1.6);
        g.fillStyle = '#000';
        g.fill();
      }
      const dg = (s.e < 0.5 ? '▶' : '') + mmss(s.pos),
        cw = 9.6;
      let x0 = C - (dg.length * cw) / 2;
      g.fillStyle = '#17171a';
      rr(g, x0 - 3.5, 144.5, dg.length * cw + 7, 18, 3);
      g.fill();
      g.strokeStyle = '#000';
      g.lineWidth = 2;
      g.stroke();
      [...dg].forEach((c, i) => {
        T(g, c, x0 + cw * (i + 0.5), 157.9, { f: 'FiraCode', s: 12, w: 500, c: '#efece4' });
        if (i) {
          g.fillStyle = '#000';
          g.fillRect(x0 + cw * i - 0.4, 144.5, 0.8, 18);
        }
      });
      clock(g, s, { y: 20 });
      line(g, s.tr.title, C, 184, { f: 'Caveat', s: 27, w: 700, c: '#fff' }, 2 * half(178, 14), 16);
      line(g, s.tr.artist, C, 201, { f: 'Caveat', s: 17, w: 500, c: P.m.a80 }, 2 * half(196, 14), 13);
    },
    alwaysOn: (g, s) => {
      const y = 92,
        xl = C - 51,
        xr = C + 51,
        R1 = 54,
        r0 = 20,
        a = Math.sqrt(r0 * r0 + (R1 * R1 - r0 * r0) * (1 - s.p)),
        b = Math.sqrt(r0 * r0 + (R1 * R1 - r0 * r0) * s.p);
      g.strokeStyle = 'rgba(255,255,255,.55)';
      g.lineWidth = 1.1;
      for (const [x, r] of [
        [xl, a],
        [xr, b],
      ]) {
        circ(g, x, y, r);
        g.stroke();
        circ(g, x, y, r0 - 4);
        g.stroke();
      }
      T(g, s.clock, C, 178, { f: 'Caveat', s: 32, w: 500, c: 'rgba(255,255,255,.88)' });
      line(g, s.tr.title, C, 199, { f: 'Caveat', s: 17, w: 500, c: 'rgba(255,255,255,.62)' }, 130);
    },
  });
})();
