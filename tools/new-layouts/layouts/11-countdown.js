(() => {
  const { scratch, arcFit, tm, gray, D, C, lerp, rgba, T, line, arcText } = L;
  // Countdown. The time left, as big as the glass allows, drained from the top like a tank.
  LAYOUTS.push({
    key: 'countdown',
    name: 'Countdown',
    draw: (g, s) => {
      const P = s.P,
        k = g.k,
        sec = Math.ceil(s.left / 1000),
        a = String(Math.floor(sec / 60)).padStart(2, '0'),
        b = String(sec % 60).padStart(2, '0');
      const mk = (x) => {
        x.fillStyle = '#fff';
        const o = { f: 'FlexW88', s: 112, w: 900, ls: -2.4 };
        T(x, a, C, 102, { ...o, c: '#fff' });
        T(x, b, C, 186.5, { ...o, c: '#fff' });
        x.globalCompositeOperation = 'source-in';
        x.drawImage(s.e < 0.5 ? gray(s.tr, 0.8) : s.tr.img, 0, 0, D, D);
        x.globalCompositeOperation = 'source-atop';
        x.fillStyle = s.e < 0.5 ? 'rgba(255,255,255,.18)' : rgba(P.m.a80, 0.22);
        x.fillRect(0, 0, D, D);
      };
      const [c, x] = scratch('count', k);
      mk(x);
      const y = lerp(21, 187, s.p);
      g.save();
      g.globalAlpha = 0.27;
      g.drawImage(c, 0, 0, D, D);
      g.restore();
      g.save();
      g.beginPath();
      g.rect(0, y, D, D);
      g.clip();
      g.drawImage(c, 0, 0, D, D);
      g.restore();
      const [ta, oa] = arcFit(g, s.tr.title, { f: 'Flex', s: 17, w: 700, ls: 0.3, c: '#fff' }, 148, 11.5),
        [tb, ob] = arcFit(g, s.tr.artist, { f: 'Flex', s: 15, w: 500, ls: 0.3, c: P.m.a80 }, 148, 11);
      arcText(g, ta, 95, Math.PI, 1, oa);
      arcText(g, tb, 95, 0, 1, ob);
      tm(g, s, s.clock, C, 209, { f: 'Flex', s: 13, w: 500, c: 'rgba(255,255,255,.75)' });
    },
    alwaysOn: (g, s) => {
      const sec = Math.ceil(s.left / 1000);
      T(g, s.clock, C, C + 14, { f: 'FlexW50', s: 80, w: 900, ls: 3, stroke: 'rgba(255,255,255,.75)', lw: 1.1 });
      line(g, s.tr.title, C, C + 42, { f: 'Flex', s: 15, w: 500, c: 'rgba(255,255,255,.6)' }, 160);
    },
  });
})();
