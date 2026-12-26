(() => {
  const { tm, D, C, TAU, smooth, half, rgba, mix, mmss, F, T, line, circ, rr, pol, blurred, clock } = L;
  // Tuner. The scale moves, the needle stands still. The next song is the next station on the band.
  LAYOUTS.push({
    key: 'tuner',
    name: 'Tuner',
    draw: (g, s) => {
      const P = s.P,
        cy = 252,
        ro = 214,
        ri = 151,
        sec = s.pos / 1000,
        dur = s.tr.durationMs / 1000,
        k = 0.0068;
      g.save();
      g.beginPath();
      g.arc(C, cy, ro, 0, TAU);
      g.arc(C, cy, ri, 0, TAU, true);
      g.clip('evenodd');
      g.drawImage(blurred(s.tr, 11), 0, -34, D, D);
      if (s.e < 0.5) {
        g.fillStyle = 'rgba(0,0,0,.6)';
        g.fillRect(0, 0, D, D);
      }
      let q = g.createLinearGradient(0, 30, 0, 110);
      q.addColorStop(0, 'rgba(0,0,0,.34)');
      q.addColorStop(0.6, 'rgba(0,0,0,.5)');
      q.addColorStop(1, 'rgba(0,0,0,.8)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      q = g.createLinearGradient(0, 0, D, 0);
      q.addColorStop(0, 'rgba(0,0,0,.94)');
      q.addColorStop(0.3, 'rgba(0,0,0,.12)');
      q.addColorStop(0.7, 'rgba(0,0,0,.12)');
      q.addColorStop(1, 'rgba(0,0,0,.94)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      g.restore();
      circ(g, C, cy, ro);
      g.strokeStyle = rgba(P.m.a80, 0.55);
      g.lineWidth = 1;
      g.stroke();
      circ(g, C, cy, ri);
      g.strokeStyle = rgba(P.m.a80, 0.28);
      g.stroke();
      const mark = (t, lab, o) => {
        const a = -Math.PI / 2 + (t - sec) * k;
        if (Math.abs(t - sec) > 92) return;
        const fd = 1 - smooth(52, 88, Math.abs(t - sec));
        const ln = (r0, r1, w, al) => {
          const [x0, y0] = pol(r0, a, C, cy),
            [x1, y1] = pol(r1, a, C, cy);
          g.strokeStyle = `rgba(255,250,238,${al * fd})`;
          g.lineWidth = w;
          g.beginPath();
          g.moveTo(x0, y0);
          g.lineTo(x1, y1);
          g.stroke();
        };
        o === 'S' ? ln(ro - 4, ro - 17, 1.6, 1) : o === 'M' ? ln(ro - 4, ro - 12, 1.1, 0.8) : ln(ro - 4, ro - 8.5, 0.8, 0.55);
        if (lab) {
          const near = smooth(3, 15, Math.abs(t - sec));
          g.save();
          const [x, y] = pol(ro - 30, a, C, cy);
          g.translate(x, y);
          g.rotate(a + Math.PI / 2);
          T(g, lab, 0, 3, { f: 'Saira', s: 14, w: 600, st: 'semi-condensed', c: `rgba(255,250,238,${0.95 * fd * near})` });
          g.restore();
        }
      };
      const lo = Math.floor((sec - 95) / 2.5) * 2.5;
      for (let t = lo; t < sec + 95; t += 2.5) {
        if (t < 0 || t > dur) {
          continue;
        }
        const r = Math.round(t * 10) / 10;
        mark(r, r % 30 === 0 ? mmss(r * 1000) : null, r % 30 === 0 ? 'S' : r % 10 === 0 ? 'M' : '');
      }
      const stn = (t0, txt, c, al) => {
        const a = -Math.PI / 2 + (t0 - sec) * k;
        if (a > -Math.PI / 2 + 0.62 || a < -Math.PI / 2 - 1.6) return;
        const o = { f: 'Saira', s: 12.5, w: 600, st: 'semi-condensed', ls: 0.7 };
        F(g, o);
        let x = a;
        g.save();
        g.beginPath();
        g.arc(C, cy, ro, 0, TAU);
        g.clip();
        for (const ch of txt) {
          const w = g.measureText(ch).width;
          const m = x + w / 2 / (ri + 7);
          const fd = 1 - smooth(0.36, 0.6, Math.abs(m + Math.PI / 2));
          if (fd > 0) {
            g.save();
            g.translate(C + (ri + 7) * Math.cos(m), cy + (ri + 7) * Math.sin(m));
            g.rotate(m + Math.PI / 2);
            g.fillStyle = rgba(c, al * fd);
            g.textAlign = 'center';
            g.fillText(ch, 0, 0);
            g.restore();
          }
          x += w / (ri + 7);
        }
        g.restore();
      };
      stn(0, s.tr.title.toUpperCase(), '#ffffff', 0.75);
      stn(dur + 3, s.q(1).title.toUpperCase(), P.m.a80, 0.95);
      g.save();
      g.shadowColor = P.m.a60;
      g.shadowBlur = 8 * g.k;
      g.fillStyle = mix(P.m.a60, '#ffffff', 0.12);
      rr(g, C - 1.3, 30, 2.6, 82, 1.3);
      g.fill();
      g.restore();
      clock(g, s, { f: 'Saira', s: 13, w: 500, y: 21 });
      const t = s.tr.title;
      line(g, t, C, 147, { f: 'Saira', s: 27, w: 600, st: 'semi-condensed', c: '#fff' }, 2 * half(140, 13), 15);
      line(g, s.tr.artist, C, 166, { f: 'Saira', s: 14.5, w: 400, c: P.m.a80 }, 180);
      tm(g, s, mmss(s.pos) + '  /  ' + mmss(s.tr.durationMs), C, 187, { f: 'Saira', s: 12.5, w: 400, c: 'rgba(255,255,255,.62)' });
    },
    alwaysOn: (g, s) => {
      const cy = 252,
        ro = 214,
        sec = s.pos / 1000,
        k = 0.0068;
      for (let t = Math.floor((sec - 90) / 10) * 10; t < sec + 90; t += 10) {
        if (t < 0 || t > s.tr.durationMs / 1000) continue;
        const a = -Math.PI / 2 + (t - sec) * k;
        const S = t % 30 === 0;
        const [x0, y0] = pol(ro - 4, a, C, cy),
          [x1, y1] = pol(ro - (S ? 16 : 9), a, C, cy);
        g.strokeStyle = `rgba(255,255,255,${S ? 0.7 : 0.4})`;
        g.lineWidth = 1;
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
      }
      g.fillStyle = 'rgba(255,255,255,.9)';
      g.fillRect(C - 0.6, 38, 1.2, 34);
      T(g, s.clock, C, 120, { f: 'Saira', s: 42, w: 300, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, 146, { f: 'Saira', s: 17, w: 500, c: 'rgba(255,255,255,.66)' }, 180);
    },
  });
})();
