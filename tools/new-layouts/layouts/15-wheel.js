(() => {
  const { pausedOn, D, R, C, TAU, rgba, mix, T, line, circ, pol } = L;
  // Wheel. The four touch zones become a ring of buttons, and the ring fills as the song plays.
  const IC = {
    queue:
      'M640-160q-50 0-85-35t-35-85q0-50 35-85t85-35q11 0 21 1.5t19 6.5v-328h200v80H760v360q0 50-35 85t-85 35ZM120-320v-80h320v80H120Zm0-160v-80h480v80H120Zm0-160v-80h480v80H120Z',
    next: 'M660-240v-480h80v480h-80Zm-440 0v-480l360 240-360 240Z',
    prev: 'M220-240v-480h80v480h-80Zm520 0L380-480l360-240v480Z',
    vol: 'M560-131v-82q90-26 145-100t55-168q0-94-55-168T560-749v-82q124 28 202 125.5T840-481q0 127-78 224.5T560-131ZM120-360v-240h160l200-200v640L280-360H120Zm440 40v-322q47 22 73.5 66t26.5 96q0 51-26.5 94.5T560-320Z',
  };
  const icon = (g, n, x, y, sz, c) => {
    g.save();
    g.translate(x - sz / 2, y - sz / 2);
    g.scale(sz / 960, sz / 960);
    g.translate(0, 960);
    g.fillStyle = c;
    g.fill(new Path2D(IC[n]));
    g.restore();
  };
  const ringSeg = (g, r0, r1, a0, a1, q) => {
    const d1 = q / r1,
      d0 = q / r0;
    g.beginPath();
    g.arc(C, C, r1, a0 + d1, a1 - d1);
    let p = pol(r1, a1),
      e = pol(r1 - q, a1);
    g.quadraticCurveTo(p[0], p[1], e[0], e[1]);
    p = pol(r0 + q, a1);
    g.lineTo(p[0], p[1]);
    let m = pol(r0, a1);
    let z = pol(r0, a1 - d0);
    g.quadraticCurveTo(m[0], m[1], z[0], z[1]);
    g.arc(C, C, r0, a1 - d0, a0 + d0, true);
    m = pol(r0, a0);
    z = pol(r0 + q, a0);
    g.quadraticCurveTo(m[0], m[1], z[0], z[1]);
    p = pol(r1 - q, a0);
    g.lineTo(p[0], p[1]);
    m = pol(r1, a0);
    z = pol(r1, a0 + d1);
    g.quadraticCurveTo(m[0], m[1], z[0], z[1]);
    g.closePath();
  };
  LAYOUTS.push({
    key: 'wheel',
    name: 'Wheel',
    draw: (g, s) => {
      const P = s.P,
        r0 = 76,
        r1 = 110.5,
        gp = 0.028;
      const seg = [
        ['queue', -Math.PI / 2],
        ['next', 0],
        ['vol', Math.PI / 2],
        ['prev', Math.PI],
      ];
      const pie = () => {
        g.beginPath();
        g.moveTo(C, C);
        g.arc(C, C, R + 4, -Math.PI / 2, -Math.PI / 2 + TAU * s.p);
        g.closePath();
      };
      for (const [n, a] of seg) {
        ringSeg(g, r0, r1, a - Math.PI / 4 + gp, a + Math.PI / 4 - gp, 6);
        g.fillStyle = mix('#000000', P.m.a20, 0.78);
        g.fill();
        g.save();
        g.clip();
        pie();
        g.fillStyle = mix('#000000', P.m.a40, 0.92);
        g.fill();
        g.restore();
      }
      if (s.p > 0) {
        const a = -Math.PI / 2 + TAU * s.p,
          [x0, y0] = pol(r0 + 3, a),
          [x1, y1] = pol(r1 - 3, a);
        g.strokeStyle = P.m.a80;
        g.lineWidth = 2.4;
        g.lineCap = 'round';
        g.beginPath();
        g.moveTo(x0, y0);
        g.lineTo(x1, y1);
        g.stroke();
        g.lineCap = 'butt';
      }
      for (const [n, a] of seg) {
        const [x, y] = pol((r0 + r1) / 2, a);
        const sz = 25;
        icon(g, n, x, y, sz, P.m.a90);
      }
      const r = 71;
      g.save();
      circ(g, C, C, r);
      g.clip();
      g.drawImage(s.tr.img, C - r, C - r, 2 * r, 2 * r);
      let q = g.createLinearGradient(0, C - 6, 0, C + r);
      q.addColorStop(0, 'rgba(0,0,0,0)');
      q.addColorStop(0.45, 'rgba(0,0,0,.66)');
      q.addColorStop(1, 'rgba(0,0,0,.92)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      q = g.createLinearGradient(0, C - r, 0, C - r + 38);
      q.addColorStop(0, 'rgba(0,0,0,.6)');
      q.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = q;
      g.fillRect(0, 0, D, D);
      g.restore();
      T(g, s.clock, C, C - 51, { f: 'GSans', s: 13, c: '#fff' });
      if (s.e < 0.5) pausedOn(g, C, C - 9, 21);
      line(g, s.tr.title, C, C + 37, { f: 'GSansB', s: 17, w: 700, c: '#fff' }, 112, 12);
      line(g, s.tr.artist, C, C + 53, { f: 'GSans', s: 12.5, c: P.m.a80 }, 88, 10);
    },
    alwaysOn: (g, s) => {
      for (const [n, a] of [
        ['queue', -Math.PI / 2],
        ['next', 0],
        ['vol', Math.PI / 2],
        ['prev', Math.PI],
      ]) {
        ringSeg(g, 76, 110.5, a - Math.PI / 4 + 0.03, a + Math.PI / 4 - 0.03, 6);
        g.strokeStyle = 'rgba(255,255,255,.4)';
        g.lineWidth = 1;
        g.stroke();
        const [x, y] = pol(93, a);
        icon(g, n, x, y, 20, 'rgba(255,255,255,.6)');
      }
      T(g, s.clock, C, C + 6, { f: 'GSans', s: 42, c: 'rgba(255,255,255,.9)' });
      line(g, s.tr.title, C, C + 30, { f: 'GSans', s: 14, c: 'rgba(255,255,255,.65)' }, 118);
    },
  });
})();
