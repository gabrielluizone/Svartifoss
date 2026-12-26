(() => {
  const { arcFit, D, C, clamp, rgba, mix, mmss, T, W, line, fitWrap, px, memo } = L;
  // 8-bit. The cover as a level of an old console, and the song speaks in the dialogue box.
  const pixel = (tr, n) =>
    memo('pixel' + tr.id + n, n, n, 1, (x) => {
      const d = px(tr, n),
        im = x.createImageData(n, n),
        B = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5];
      for (let y = 0; y < n; y++)
        for (let a = 0; a < n; a++) {
          const i = (y * n + a) * 4,
            t = (B[(y & 3) * 4 + (a & 3)] / 16 - 0.47) * 46;
          for (let c = 0; c < 3; c++) im.data[i + c] = clamp(Math.round((d[i + c] + t) / 51) * 51, 0, 255);
          im.data[i + 3] = 255;
        }
      x.putImageData(im, 0, 0);
    });
  LAYOUTS.push({
    key: 'eight_bit',
    name: '8-bit',
    draw: (g, s) => {
      const P = s.P,
        n = 54;
      g.save();
      g.imageSmoothingEnabled = false;
      g.drawImage(pixel(s.tr, n), 0, 0, D, D);
      g.restore();
      let q = g.createLinearGradient(0, 0, 0, 62);
      q.addColorStop(0, 'rgba(0,0,0,.82)');
      q.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, 62);
      g.fillStyle = 'rgba(0,0,0,.55)';
      g.fillRect(0, 186, D, 40);
      T(g, s.clock, C, 24, { f: 'PressStart', s: 10.5, c: '#fff' });
      const bx = 64,
        by = 33,
        bw = 108,
        seg = 14;
      T(g, 'HP', bx - 14, by + 9.4, { f: 'PressStart', s: 10, c: P.m.a80 });
      g.fillStyle = '#fff';
      g.fillRect(bx, by - 1.5, bw + 3, 11);
      g.fillStyle = '#000';
      g.fillRect(bx + 1.5, by, bw, 8);
      for (let i = 0; i < seg; i++) {
        if (i / seg < 1 - s.p) {
          g.fillStyle = 1 - s.p > 0.5 ? '#58d854' : 1 - s.p > 0.2 ? '#f8b800' : '#f83800';
          g.fillRect(bx + 2.5 + (i * (bw - 2)) / seg, by + 1.2, (bw - 2) / seg - 1.4, 5.6);
        }
      }
      const X = 22,
        Y = 121,
        Wd = 181,
        H = 54,
        u = 2.1;
      const box = (x, y, w, h, c) => {
        g.fillStyle = c;
        g.fillRect(x + u, y, w - 2 * u, h);
        g.fillRect(x, y + u, w, h - 2 * u);
      };
      box(X, Y, Wd, H, '#fff');
      box(X + u, Y + u, Wd - 2 * u, H - 2 * u, '#0a0a12');
      const nm = s.tr.artist.toUpperCase();
      const [nt, no] = arcFit(g, nm, { f: 'PressStart', s: 10, c: '#fff' }, 150, 10);
      const nw = W(g, nt, no) + 13;
      box(X + 9, Y - 11, nw, 18.5, '#fff');
      box(X + 9 + u, Y - 11 + u, nw - 2 * u, 18.5 - 2 * u, mix('#0a0a12', P.m.a40, 0.75));
      T(g, nt, X + 9 + nw / 2, Y + 3.2, no);
      const o = { f: 'PressStart', s: 12.5, c: '#fff', al: 'left' };
      const f = fitWrap(g, s.tr.title.toUpperCase(), o, () => Wd - 26, 2, 10);
      const lh = f.s * 1.5;
      const y0 = Y + 17 + (H - 20 - lh * f.l.length) / 2 + f.s * 1.1;
      f.l.forEach((l, i) => T(g, l, X + 13, y0 + i * lh, { ...o, s: f.s }));
      if (Math.floor(s.t * 2) % 2 === 0 || !s.playing) {
        g.fillStyle = '#fff';
        const ax = X + Wd - 15,
          ay = Y + H - 11;
        g.fillRect(ax - 4, ay - 2, 8, 2);
        g.fillRect(ax - 2.6, ay, 5.2, 2);
        g.fillRect(ax - 1.2, ay + 2, 2.4, 2);
      }
      T(g, mmss(s.pos), C, 203, { f: 'PressStart', s: 10.5, c: '#fff' });
      if (s.e < 0.5) {
        T(g, 'PAUSE', C + 1.6, 93.6, { f: 'PressStart', s: 17, c: '#000' });
        T(g, 'PAUSE', C, 92, { f: 'PressStart', s: 17, c: '#fff' });
      }
    },
    alwaysOn: (g, s) => {
      g.strokeStyle = 'rgba(255,255,255,.6)';
      g.lineWidth = 2;
      g.strokeRect(26, 134, 173, 44);
      T(g, s.clock, C, 98, { f: 'PressStart', s: 30, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title.toUpperCase(), C, 161, { f: 'PressStart', s: 11, c: 'rgba(255,255,255,.7)' }, 158, 7);
    },
  });
})();
