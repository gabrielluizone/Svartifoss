(() => {
  const { tm, D, C, lerp, clamp, half, rgba, F, T, W, line } = L;
  // Encore. The title printed over and over, each band sliding the other way. The solid band is where the song is.
  LAYOUTS.push({
    key: 'encore',
    name: 'Encore',
    draw: (g, s) => {
      const P = s.P,
        n = 6,
        h = 26.8,
        y0 = C - (n * h) / 2 - 1.5,
        o = { f: 'FlexW126', s: 29, w: 900, ls: -0.3 };
      F(g, o);
      const t = s.tr.title.toUpperCase(),
        gapW = 22,
        w = W(g, t, o) + gapW,
        cur = Math.min(n - 1, Math.floor(s.p * n));
      for (let i = 0; i < n; i++) {
        const y = y0 + i * h + h * 0.5 + 10.3,
          dir = i & 1 ? 1 : -1,
          off = (((s.t * 7 * dir + i * w * 0.37) % w) + w) % w;
        const on = i === cur;
        if (on) {
          const ty = y0 + i * h - 0.2,
            bh = h - 1.4,
            L0 = C - half(y0 + (i + 0.5) * h),
            X = lerp(L0, D - L0, clamp(s.p * n - cur)),
            mw = 2 * Math.min(half(y0 + i * h, 7), half(y0 + (i + 1) * h, 7)),
            fit = () => {
              for (let z = 29; z >= 20; z -= 1.5)
                for (const v of [126, 113, 100, 88, 75, 62, 50, 40, 32, 25]) {
                  if (W(g, t, { ...o, f: 'FlexW' + v, s: z }) <= mw) return { ...o, f: 'FlexW' + v, s: z };
                }
              return { ...o, f: 'FlexW25', s: 20 };
            },
            fo = ((s.tr.fo ??= {})[t + i] ??= fit()),
            yb = y0 + i * h + h * 0.5 + fo.s * 0.355,
            say = (c) => line(g, t, C, yb, { ...fo, c }, mw, 17);
          say(P.m.a80);
          g.fillStyle = P.m.a80;
          g.fillRect(0, ty, D, 1.2);
          g.fillRect(0, ty + bh - 1.2, D, 1.2);
          g.save();
          g.beginPath();
          g.rect(0, ty, X, bh);
          g.clip();
          g.fillStyle = s.e < 0.5 ? '#c9c9cd' : P.m.a80;
          g.fillRect(0, ty, D, bh);
          say('#0b0b0c');
          g.restore();
          continue;
        }
        for (let x = -w + off - w * 0.25; x < D + w; x += w) {
          if (i < cur) T(g, t, x, y, { ...o, c: rgba(P.m.a80, 0.92 - 0.0 * i), al: 'left' });
          else T(g, t, x, y, { ...o, al: 'left', stroke: rgba(P.m.a80, 0.42), lw: 0.8 });
        }
      }
      g.fillStyle = '#000';
      g.fillRect(0, 0, D, y0 - 1.4);
      g.fillRect(0, y0 + n * h - 1.4, D, 40);
      tm(g, s, s.clock, C, y0 - 8, { f: 'Flex', s: 13, w: 600, c: 'rgba(255,255,255,.75)' });
      line(g, s.tr.artist, C, y0 + n * h + 15, { f: 'Flex', s: 14.5, w: 600, c: '#fff' }, 2 * half(y0 + n * h + 15, 5), 11);
    },
    alwaysOn: (g, s) => {
      const o = { f: 'FlexW126', s: 29, w: 900, ls: -0.3 },
        t = s.tr.title.toUpperCase();
      for (let i = 0; i < 4; i++) T(g, t, C, 86 + i * 28, { ...o, stroke: `rgba(255,255,255,${0.5 - 0.1 * i})`, lw: 0.8 });
      T(g, s.clock, C, 46, { f: 'Flex', s: 27, w: 400, c: 'rgba(255,255,255,.9)' });
    },
  });
})();
