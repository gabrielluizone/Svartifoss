(() => {
  const { tm, gray, D, C, clamp, half, rgba, F, line, memo, clock } = L;
  // Cutout. The title is the window. Every line is stretched to the glass with the font's own width axis, and the cover shows through.
  const WD = [25, 32, 40, 50, 62, 75, 88, 100, 113, 126, 151];
  // Every way of breaking the title into lines is tried; the one that covers most glass wins. Widths are measured once and scaled.
  const lockup = (g, title) => {
    const ws = title.toUpperCase().split(' '),
      n = ws.length,
      T0 = 27,
      B0 = 193,
      mid = (T0 + B0) / 2,
      gap = 4.2,
      seen = {};
    const wide = (str, v) =>
      (seen[str + v] ??= (() => {
        F(g, { f: 'FlexW' + v, s: 100, w: 900 });
        const m = g.measureText(str);
        return [(m.actualBoundingBoxLeft + m.actualBoundingBoxRight) / 100, m.actualBoundingBoxLeft / 100];
      })());
    const at = (ls, H, strict) => {
      const k = ls.length,
        lh = (H - gap * (k - 1)) / k,
        z = lh / 0.7,
        rows = [];
      let area = 0;
      for (let i = 0; i < k; i++) {
        const y0 = mid - H / 2 + i * (lh + gap),
          y1 = y0 + lh,
          w = 2 * Math.min(half(y0, 8), half(y1, 8));
        let pick = null;
        for (const v of WD) {
          const [u, l] = wide(ls[i], v),
            iw = u * z,
            q = w / iw;
          if (!pick || Math.abs(Math.log(q)) < Math.abs(Math.log(pick.q))) pick = { f: 'FlexW' + v, q, iw, l: l * z, z };
        }
        if (strict && pick.q < 0.8) return null;
        const q = Math.min(pick.q, 1.22);
        area += pick.iw * q * lh;
        rows.push({ str: ls[i], y0, y1, w, ...pick, q });
      }
      return { area, rows };
    };
    let best = null;
    const splits = [];
    for (let m = 0; m < 1 << Math.min(n - 1, 9); m++) {
      const ls = [[ws[0]]];
      for (let i = 1; i < n; i++) (m >> (i - 1)) & 1 ? ls.push([ws[i]]) : ls[ls.length - 1].push(ws[i]);
      if (ls.length <= 5) splits.push(ls.map((l) => l.join(' ')));
    }
    for (const ls of splits)
      for (let H = B0 - T0; H >= 26; H -= 3) {
        const r = at(ls, H, true);
        if (r && (!best || r.area > best.area)) best = r;
      }
    return best || at(splits.at(-1), 110, false);
  };
  LAYOUTS.push({
    key: 'cutout',
    name: 'Cutout',
    draw: (g, s) => {
      const key = s.tr.title;
      s.tr.lk ??= lockup(g, key);
      const L1 = s.tr.lk,
        P = s.P;
      const k = g.k;
      const c = memo('cut' + s.tr.id + (s.e < 0.5 ? 'z' : ''), D, D, k, (x) => {
        x.fillStyle = '#fff';
        for (const r of L1.rows) {
          F(x, { f: r.f, s: r.z, w: 900 });
          x.save();
          x.translate(C - r.w / 2, r.y1);
          const q = r.q;
          x.translate((r.w - r.iw * q) / 2, 0);
          x.scale(q, 1);
          x.textAlign = 'left';
          x.fillText(r.str, r.l, 0);
          x.restore();
        }
        x.globalCompositeOperation = 'source-in';
        x.drawImage(s.e < 0.5 ? gray(s.tr, 0.8) : s.tr.img, 0, 0, D, D);
        x.globalCompositeOperation = 'source-atop';
        x.fillStyle = s.e < 0.5 ? 'rgba(255,255,255,.16)' : rgba(P.m.a80, 0.2);
        x.fillRect(0, 0, D, D);
        x.fillStyle = 'rgba(255,255,255,.05)';
        x.fillRect(0, 0, D, D);
      });
      const dim = (a) => {
        g.save();
        g.globalAlpha = a;
        g.drawImage(c, 0, 0, D, D);
        g.restore();
      };
      dim(0.36);
      const tot = L1.rows.reduce((a, r) => a + r.w, 0);
      let done = tot * s.p;
      for (const r of L1.rows) {
        const u = clamp(done / r.w);
        done -= r.w;
        if (u <= 0) break;
        g.save();
        g.beginPath();
        g.rect(C - r.w / 2 - 1, r.y0 - 3, (r.w + 2) * u, r.y1 - r.y0 + 6);
        g.clip();
        g.drawImage(c, 0, 0, D, D);
        g.restore();
      }
      const top = L1.rows[0].y0,
        bot = L1.rows.at(-1).y1;
      tm(g, s, s.clock, C, Math.min(20, top - 7), { f: 'Flex', w: 500, s: 12.5, c: 'rgba(255,255,255,.72)' });
      const ya = Math.min(209, bot + 16);
      line(g, s.tr.artist, C, ya, { f: 'Flex', s: 14, w: 600, c: P.m.a80 }, 2 * half(ya, 10));
    },
    alwaysOn: (g, s) => {
      s.tr.lk ??= lockup(g, s.tr.title);
      const m = memo('cutol' + s.tr.id, D, D, g.k, (x) => {
        const rows = (fn) => {
          for (const r of s.tr.lk.rows) {
            F(x, { f: r.f, s: r.z, w: 900 });
            x.save();
            x.translate(C - r.w / 2, r.y1);
            const q = r.q;
            x.translate((r.w - r.iw * q) / 2, 0);
            x.scale(q, 1);
            x.textAlign = 'left';
            fn(r);
            x.restore();
          }
        };
        x.strokeStyle = 'rgba(255,255,255,.55)';
        x.lineWidth = 1.9;
        x.lineJoin = 'round';
        rows((r) => x.strokeText(r.str, r.l, 0));
        x.globalCompositeOperation = 'destination-out';
        x.fillStyle = '#000';
        rows((r) => x.fillText(r.str, r.l, 0));
      });
      g.drawImage(m, 0, 0, m.width / g.k, m.height / g.k);
      clock(g, s, { f: 'Flex', w: 500, s: 16, y: 22, c: 'rgba(255,255,255,.88)' });
    },
  });
})();
