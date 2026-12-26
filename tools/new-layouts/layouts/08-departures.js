(() => {
  const { C, half, rgba, mix, mmss, T, rr } = L;
  // Departures. A departure board. The letters turn one by one when the track changes.
  LAYOUTS.push({
    key: 'departures',
    name: 'Departures',
    draw: (g, s) => {
      const P = s.P;
      const row = (y, h, cw, str, o = {}) => {
        const gap = 1.5,
          w = 2 * Math.min(half(y - 1, 6), half(y + h + 1, 6)),
          n = Math.floor((w + gap) / (cw + gap));
        const x0 = C - (n * (cw + gap) - gap) / 2;
        let t = [...str];
        if (t.length > n) t = t.slice(0, n);
        const st = o.left ? 0 : Math.floor((n - t.length) / 2);
        for (let i = 0; i < n; i++) {
          const x = x0 + i * (cw + gap);
          let q = g.createLinearGradient(0, y, 0, y + h);
          q.addColorStop(0, '#2c2c30');
          q.addColorStop(0.495, '#232327');
          q.addColorStop(0.505, '#19191c');
          q.addColorStop(1, '#1f1f22');
          g.fillStyle = q;
          rr(g, x, y, cw, h, 1.7);
          g.fill();
          let c = t[i - st];
          if (s.since != null && s.since < 0.28 + i * 0.028 + y * 0.0022 && c)
            c = 'ABCDEFGHIKLMNOPRSTUVY0123456789'[(i * 7 + y * 3 + Math.floor(s.since * 26)) % 31];
          if (o.fill && o.fill(i, n)) {
            const v = o.fill(i, n);
            g.fillStyle = v;
            rr(g, x + 1.2, y + 1.2, cw - 2.4, h - 2.4, 1);
            g.fill();
          }
          if (c && c !== ' ') {
            g.save();
            g.beginPath();
            g.rect(x, y, cw, h);
            g.clip();
            T(g, c, x + cw / 2, y + h * 0.5 + o.s * 0.355, { f: 'Saira', st: 'condensed', s: o.s, w: o.w || 600, c: o.c || '#f3efe2' });
            g.restore();
          }
          g.fillStyle = '#000';
          g.fillRect(x - 0.2, y + h / 2 - 0.45, cw + 0.4, 0.9);
          g.fillStyle = '#48484e';
          g.fillRect(x, y + h / 2 - 1.6, 1, 3.2);
          g.fillRect(x + cw - 1, y + h / 2 - 1.6, 1, 3.2);
        }
        return n;
      };
      const cap = (y, h, cw) => {
        const w = 2 * Math.min(half(y - 1, 6), half(y + h + 1, 6));
        return Math.floor((w + 1.5) / (cw + 1.5));
      };
      const ws = s.tr.title.toUpperCase().split(' ');
      const n1 = cap(47, 27, 15.6),
        n2 = cap(77, 27, 15.6);
      let a = '',
        b = [];
      for (let i = 0; i < ws.length; i++) {
        const t = a ? a + ' ' + ws[i] : ws[i];
        if (t.length <= n1 && (i < ws.length - 1 || ws.length === 1)) a = t;
        else {
          b = ws.slice(i);
          break;
        }
      }
      b = b.join(' ');
      const fitRow = (y, h, cw, min, t) => {
        let z = cw;
        while (z > min && cap(y, h, z) < t.length) z -= 0.2;
        const n = cap(y, h, z);
        if (t.length > n) {
          const cut = t.slice(0, n + 1).lastIndexOf(' ');
          t = t.slice(0, cut > n * 0.45 ? cut : n);
        }
        return [z, t];
      };
      row(24, 20, 12.2, s.clock, { s: 16.5, c: 'rgba(243,239,226,.72)' });
      row(47, 27, 15.6, a, { s: 25 });
      row(77, 27, 15.6, b, { s: 25 });
      const [za, ta] = fitRow(107, 21, 12.2, 10.6, s.tr.artist.toUpperCase());
      row(107, 21, za, ta, { s: (17.5 * za) / 12.2, c: P.m.a80 });
      row(131, 13, 12.2, '', {
        s: 10,
        fill: (i, n) => {
          const v = s.p * n - i,
            c = s.e < 0.5 ? '#77777d' : P.m.a60;
          return v >= 1 ? c : v > 0 ? mix('#232327', c, 0.25 + 0.75 * v) : null;
        },
      });
      row(147, 20, 12.2, (s.e < 0.5 ? '▶ ' : '') + mmss(s.pos) + ' ' + mmss(s.tr.durationMs), { s: 16.5, c: 'rgba(243,239,226,.72)' });
      const [zn, tn] = fitRow(171, 18, 10.3, 8.6, s.q(1).title.toUpperCase());
      row(171, 18, zn, tn, { s: 13.5 * Math.max(0.9, zn / 10.3), c: 'rgba(243,239,226,.5)' });
    },
    alwaysOn: (g, s) => {
      const row = (y, str, sz, cw, c) => {
        const t = [...str],
          x0 = C - (t.length * cw) / 2;
        t.forEach((ch, i) => {
          if (ch === ' ') return;
          rr(g, x0 + i * cw + 0.8, y, cw - 1.6, sz * 1.12, 1.6);
          g.strokeStyle = 'rgba(255,255,255,.24)';
          g.lineWidth = 0.8;
          g.stroke();
          T(g, ch, x0 + (i + 0.5) * cw, y + sz * 0.92, { f: 'Saira', st: 'condensed', s: sz, w: 500, c });
        });
      };
      row(54, s.clock, 40, 29, 'rgba(255,255,255,.9)');
      const t = s.tr.title.toUpperCase().slice(0, 15);
      row(118, t, 18, 13, 'rgba(255,255,255,.66)');
    },
  });
})();
