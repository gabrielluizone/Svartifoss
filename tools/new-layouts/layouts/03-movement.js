(() => {
  const { pausedOn, D, R, C, TAU, rgba, mix, line, circ, rr, pol, poly } = L;
  // Movement. A real watch dial for the music. The coloured hand goes round once per song, the small dials count its minutes and seconds.
  LAYOUTS.push({
    key: 'movement',
    name: 'Movement',
    draw: (g, s) => {
      const P = s.P;
      let q = g.createConicGradient(-Math.PI / 2 + 0.5, C, C);
      const A = mix('#000000', P.m.a30, 0.78),
        B = mix('#000000', P.m.a20, 0.42);
      [0, 0.13, 0.25, 0.38, 0.5, 0.63, 0.75, 0.88, 1].forEach((k, i) => q.addColorStop(k, i % 2 ? B : A));
      circ(g, C, C, R);
      g.fillStyle = q;
      g.fill();
      q = g.createRadialGradient(C, C, 30, C, C, R);
      q.addColorStop(0, 'rgba(0,0,0,0)');
      q.addColorStop(0.72, 'rgba(0,0,0,.16)');
      q.addColorStop(1, 'rgba(0,0,0,.72)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      for (let i = 0; i < 60; i++) {
        const a = (i / 60) * TAU - Math.PI / 2,
          five = i % 5 === 0;
        const [x0, y0] = pol(109, a),
          [x1, y1] = pol(five ? 103.5 : 105.5, a);
        g.strokeStyle = five ? 'rgba(255,255,255,.85)' : 'rgba(255,255,255,.4)';
        g.lineWidth = five ? 1.2 : 0.7;
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
      }
      for (let i = 0; i < 12; i++) {
        if ([3, 6, 9].includes(i)) continue;
        const a = (i / 12) * TAU;
        g.save();
        g.translate(C, C);
        g.rotate(a);
        const tw = i === 0;
        for (const dx of tw ? [-3.4, 3.4] : [0]) {
          g.fillStyle = 'rgba(0,0,0,.45)';
          g.fillRect(dx - 2.1, -99.4, 4.6, 13.6);
          g.fillStyle = '#f4f4f4';
          g.fillRect(dx - 2, -100, 2, 13);
          g.fillStyle = '#b9bcc2';
          g.fillRect(dx, -100, 2, 13);
        }
        g.restore();
      }
      const sub = (x, y, r, n, v, big) => {
        circ(g, x, y, r);
        g.fillStyle = 'rgba(0,0,0,.46)';
        g.fill();
        for (let k = r - 1; k > 3; k -= 1.7) {
          circ(g, x, y, k);
          g.strokeStyle = 'rgba(255,255,255,.035)';
          g.lineWidth = 0.6;
          g.stroke();
        }
        circ(g, x, y, r);
        g.strokeStyle = 'rgba(255,255,255,.30)';
        g.lineWidth = 0.8;
        g.stroke();
        for (let i = 0; i < n; i++) {
          const a = (i / n) * TAU - Math.PI / 2,
            b = i % big === 0;
          const [u, w] = pol(r - 1.6, a, x, y),
            [u2, w2] = pol(r - (b ? 5 : 3.2), a, x, y);
          g.strokeStyle = b ? 'rgba(255,255,255,.85)' : 'rgba(255,255,255,.38)';
          g.lineWidth = b ? 1 : 0.6;
          g.beginPath();
          g.moveTo(u, w);
          g.lineTo(u2, w2);
          g.stroke();
        }
        const a = v * TAU - Math.PI / 2;
        const [ex, ey] = pol(r - 4.5, a, x, y),
          [bx, by] = pol(-4, a, x, y);
        g.strokeStyle = '#fff';
        g.lineWidth = 1.3;
        g.lineCap = 'round';
        g.beginPath();
        g.moveTo(bx, by);
        g.lineTo(ex, ey);
        g.stroke();
        g.lineCap = 'butt';
        circ(g, x, y, 1.8);
        g.fillStyle = '#fff';
        g.fill();
      };
      const sec = (s.pos / 1000) % 60,
        min = s.pos / 60000;
      sub(C - 56, C, 23, 12, sec / 60, 3);
      sub(C + 56, C, 23, 10, min / 10, 1);
      const cy = C + 55,
        cr = 27;
      circ(g, C, cy, cr + 1.6);
      g.fillStyle = 'rgba(0,0,0,.6)';
      g.fill();
      g.save();
      circ(g, C, cy, cr);
      g.clip();
      g.drawImage(s.tr.img, C - cr, cy - cr, 2 * cr, 2 * cr);
      g.restore();
      circ(g, C, cy, cr + 0.6);
      g.strokeStyle = 'rgba(255,255,255,.5)';
      g.lineWidth = 1;
      g.stroke();
      line(g, s.tr.title, C, 56, { f: 'Marcellus', s: 17, c: '#fff' }, 104, 11.5);
      line(g, s.tr.artist, C, 69.5, { f: 'Marcellus', s: 11.5, c: P.m.a80 }, 84, 10);
      if (s.e < 0.5) pausedOn(g, C, cy, cr);
      const hand = (a, l, w, tail) => {
        g.save();
        g.translate(C, C);
        g.rotate(a);
        g.shadowColor = 'rgba(0,0,0,.6)';
        g.shadowBlur = 3 * g.k;
        g.shadowOffsetY = 1.2 * g.k;
        poly(g, [
          [-w, tail],
          [-w * 0.72, -l + 5],
          [0, -l],
          [w * 0.72, -l + 5],
          [w, tail],
        ]);
        g.fillStyle = '#f6f6f6';
        g.fill();
        g.shadowColor = 'transparent';
        poly(g, [
          [0, tail],
          [0, -l],
          [w * 0.72, -l + 5],
          [w, tail],
        ]);
        g.fillStyle = '#c3c6cc';
        g.fill();
        g.restore();
      };
      hand((((s.h % 12) + s.m / 60) / 12) * TAU, 54, 3.4, 9);
      hand((s.m / 60) * TAU, 83, 2.7, 10);
      g.save();
      g.translate(C, C);
      g.rotate(s.p * TAU);
      g.shadowColor = 'rgba(0,0,0,.6)';
      g.shadowBlur = 2.5 * g.k;
      g.shadowOffsetY = 1.4 * g.k;
      g.strokeStyle = P.m.a60;
      g.lineWidth = 1.5;
      g.beginPath();
      g.moveTo(0, 20);
      g.lineTo(0, -103);
      g.stroke();
      circ(g, 0, 20, 3.2);
      g.fillStyle = P.m.a60;
      g.fill();
      g.restore();
      circ(g, C, C, 4.6);
      g.fillStyle = P.m.a60;
      g.fill();
      circ(g, C, C, 1.7);
      g.fillStyle = '#111';
      g.fill();
    },
    alwaysOn: (g, s) => {
      for (let i = 0; i < 12; i++) {
        const a = (i / 12) * TAU - Math.PI / 2;
        const [x0, y0] = pol(103, a),
          [x1, y1] = pol(i % 3 ? 95 : 88, a);
        g.strokeStyle = 'rgba(255,255,255,.55)';
        g.lineWidth = 1.2;
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
      }
      const hand = (a, l, w) => {
        g.save();
        g.translate(C, C);
        g.rotate(a);
        rr(g, -w, -l, 2 * w, l + 8, w);
        g.fillStyle = '#000';
        g.fill();
        g.strokeStyle = 'rgba(255,255,255,.9)';
        g.lineWidth = 1.2;
        g.stroke();
        g.restore();
      };
      line(g, s.tr.title, C, 60, { f: 'Marcellus', s: 16, c: 'rgba(255,255,255,.66)' }, 110);
      hand((((s.h % 12) + s.m / 60) / 12) * TAU, 54, 2.8);
      hand((s.m / 60) * TAU, 83, 2.2);
      g.save();
      g.translate(C, C);
      g.rotate(s.p * TAU);
      g.strokeStyle = 'rgba(255,255,255,.6)';
      g.lineWidth = 1;
      g.beginPath();
      g.moveTo(0, 16);
      g.lineTo(0, -101);
      g.stroke();
      g.restore();
      circ(g, C, C, 3);
      g.fillStyle = '#fff';
      g.fill();
    },
  });
})();
