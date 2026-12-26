(() => {
  const { tm, C, rgba, rng, mmss, T, W, line, fitWrap, rr, cover, clock } = L;
  // Ticket. A stub for the show you are at. The barcode is inked as the song goes by.
  LAYOUTS.push({
    key: 'ticket',
    name: 'Ticket',
    draw: (g, s) => {
      const P = s.P,
        w = 198,
        h = 116,
        k = g.k;
      g.save();
      g.translate(C, C + 4);
      g.rotate(-0.105);
      const x = -w / 2,
        y = -h / 2,
        nr = 8,
        px0 = x + w * 0.735;
      const shape = () => {
        g.beginPath();
        g.moveTo(x + 5, y);
        g.lineTo(px0 - nr, y);
        g.arc(px0, y, nr, Math.PI, 0, true);
        g.lineTo(x + w - 5, y);
        g.arcTo(x + w, y, x + w, y + 5, 5);
        g.lineTo(x + w, y + h - 5);
        g.arcTo(x + w, y + h, x + w - 5, y + h, 5);
        g.lineTo(px0 + nr, y + h);
        g.arc(px0, y + h, nr, 0, Math.PI, true);
        g.lineTo(x + 5, y + h);
        g.arcTo(x, y + h, x, y + h - 5, 5);
        g.lineTo(x, y + 5);
        g.arcTo(x, y, x + 5, y, 5);
        g.closePath();
      };
      shape();
      g.fillStyle = P.m.a80;
      g.fill();
      g.save();
      shape();
      g.clip();
      g.beginPath();
      g.rect(px0, y, w, h);
      g.clip();
      cover(g, s.tr.img, px0, y, x + w - px0, h, 1.1, 0.5, 0.5);
      g.restore();
      g.save();
      g.setLineDash([2.6, 3]);
      g.strokeStyle = '#000';
      g.lineWidth = 1.6;
      g.beginPath();
      g.moveTo(px0, y + nr + 2);
      g.lineTo(px0, y + h - nr - 2);
      g.stroke();
      g.restore();
      const ink = P.m.a12,
        mw = px0 - x - 22;
      line(g, s.tr.artist.toUpperCase(), x + 13, y + 19, { f: 'Bebas', s: 15, c: rgba(ink, 0.8), al: 'left', ls: 0.8 }, mw - 34);
      T(g, mmss(s.tr.durationMs), px0 - 11, y + 19, { f: 'Bebas', s: 15, c: rgba(ink, 0.8), al: 'right', ls: 0.4 });
      g.fillStyle = rgba(ink, 0.35);
      g.fillRect(x + 13, y + 24.5, mw, 0.9);
      const o = { f: 'Bebas', s: 42, c: ink, al: 'left', ls: 0.2 };
      const f =
        fitWrap(g, s.tr.title.toUpperCase(), { ...o, s: 42 }, () => mw, 1, 30.5).l.length === 1 &&
        W(g, s.tr.title.toUpperCase(), { ...o, s: 30.5 }) <= mw
          ? fitWrap(g, s.tr.title.toUpperCase(), { ...o, s: 42 }, () => mw, 1, 30.5)
          : fitWrap(g, s.tr.title.toUpperCase(), { ...o, s: 31 }, () => mw, 2, 17);
      const lh = f.s * 0.86;
      const yb = y + 26 + (53 - lh * f.l.length) / 2 + f.s * 0.74;
      f.l.forEach((l, i) => T(g, l, x + 13, yb + i * lh, { ...o, s: f.s }));
      const r = rng(s.tr.h),
        by = y + h - 27,
        bh = 17;
      let bx = x + 13;
      while (bx < x + 13 + mw - 1) {
        const bw = 0.8 + Math.floor(r() * 3) * 0.9,
          on = (bx - (x + 13)) / mw <= s.p;
        g.fillStyle = on ? ink : rgba(ink, 0.22);
        g.fillRect(bx, by, Math.min(bw, x + 13 + mw - bx), bh);
        bx += bw + 1 + Math.floor(r() * 2) * 0.9;
      }
      g.restore();
      clock(g, s, { f: 'Bebas', s: 17, y: 27, ls: 0.6, c: '#fff' });
      tm(g, s, mmss(s.pos), C, 207, { f: 'Bebas', s: 16, c: 'rgba(255,255,255,.7)', ls: 0.5 });
    },
    alwaysOn: (g, s) => {
      g.save();
      g.translate(C, C + 20);
      g.rotate(-0.105);
      rr(g, -88, -34, 176, 68, 5);
      g.strokeStyle = 'rgba(255,255,255,.5)';
      g.lineWidth = 1.2;
      g.stroke();
      line(g, s.tr.title.toUpperCase(), 0, 10, { f: 'Bebas', s: 30, c: 'rgba(255,255,255,.7)' }, 160, 14);
      g.restore();
      T(g, s.clock, C, 66, { f: 'Bebas', s: 42, c: 'rgba(255,255,255,.9)', ls: 1 });
    },
  });
})();
