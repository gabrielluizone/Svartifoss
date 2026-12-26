(() => {
  const { pausedOn, D, C, rad, clamp, rgba, mix, T, W, circ, rr, arcText, skip } = L;
  // Side A. What is printed round a record's label is the progress. Letters light up in reading order.
  LAYOUTS.push({
    key: 'side_a',
    name: 'Side A',
    draw: (g, s) => {
      const P = s.P,
        r = 68;
      g.save();
      circ(g, C, C, r);
      g.clip();
      g.drawImage(s.tr.img, C - r, C - r, 2 * r, 2 * r);
      const q = g.createLinearGradient(0, C - r, 0, C - r + 44);
      q.addColorStop(0, 'rgba(0,0,0,.62)');
      q.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      g.restore();
      g.lineWidth = 0.9;
      g.strokeStyle = 'rgba(255,255,255,.22)';
      circ(g, C, C, r + 4.5);
      g.stroke();
      const t = s.tr.title.toUpperCase(),
        b = s.tr.artist.toUpperCase();
      const o = { f: 'Jost', s: 21, w: 600, ls: 3.2 },
        o2 = { f: 'Jost', s: 17, w: 400, ls: 3 };
      const fitA = (str, o, rr, max) => {
        let z = { ...o };
        while (W(g, str, z) / rr > max && z.s > 10) {
          z.s -= 0.5;
          z.ls *= 0.95;
        }
        return z;
      };
      const A = fitA(t, o, 86, rad(158)),
        B = fitA(b, o2, 98, rad(146));
      const n = [...t].length,
        m = [...b].length,
        lit = s.p * (n + m);
      const ink = (base, i, c) => {
        const u = clamp(lit - base - i);
        return u >= 1 ? c : u <= 0 ? 'rgba(255,255,255,.36)' : mix('#5c5c5c', c, u);
      };
      arcText(g, t, 83.5, -Math.PI / 2, 1, A, (i) => ink(0, i, '#ffffff'));
      arcText(g, b, 97, Math.PI / 2, -1, B, (i) => ink(n, i, P.m.a80));
      skip(g, C - 91, C, 6.4, false, 'rgba(255,255,255,.8)');
      skip(g, C + 91, C, 6.4, true, 'rgba(255,255,255,.8)');
      T(g, s.clock, C, C - r + 17, { f: 'Jost', s: 13, w: 500, c: '#fff' });
      if (s.e < 0.5) pausedOn(g, C, C, 21);
    },
    alwaysOn: (g, s) => {
      const t = s.tr.title.toUpperCase(),
        b = s.tr.artist.toUpperCase();
      circ(g, C, C, 68);
      g.strokeStyle = 'rgba(255,255,255,.3)';
      g.lineWidth = 1;
      g.stroke();
      arcText(g, t, 83.5, -Math.PI / 2, 1, { f: 'Jost', s: 18, w: 400, ls: 3 }, () => 'rgba(255,255,255,.75)');
      arcText(g, b, 97, Math.PI / 2, -1, { f: 'Jost', s: 15, w: 300, ls: 3 }, () => 'rgba(255,255,255,.5)');
      T(g, s.clock, C, C + 13, { f: 'Jost', s: 40, w: 300, c: 'rgba(255,255,255,.88)' });
    },
  });
})();
