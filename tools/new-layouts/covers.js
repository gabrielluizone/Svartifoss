// Sample songs with covers drawn here: a sunset, a black and white one, a pale one, a warm one, a
// loud one, a green one, a blue one and a violet one. Each is hard on some layout.
(() => {
  const N = 640,
    TAU = Math.PI * 2;
  const lin = (g, x0, y0, x1, y1, ...c) => {
    const q = g.createLinearGradient(x0, y0, x1, y1);
    c.forEach((v, i) => q.addColorStop(i / (c.length - 1), v));
    return q;
  };
  const orb = (g, x, y, r, ...c) => {
    const q = g.createRadialGradient(x - r * 0.35, y - r * 0.4, r * 0.05, x, y, r);
    c.forEach((v, i) => q.addColorStop(i / (c.length - 1), v));
    g.fillStyle = q;
    g.beginPath();
    g.arc(x, y, r, 0, TAU);
    g.fill();
  };
  const fill = (g, c) => {
    g.fillStyle = c;
    g.fillRect(0, 0, N, N);
  };
  const DRAW = {
    dusk(g) {
      fill(g, lin(g, 0, 0, 0, N, '#2b1055', '#c2336b', '#ff9a4d', '#ffd28a'));
      orb(g, 320, 350, 130, '#fff1c9', '#ffc46b', '#ff8f4a');
      g.fillStyle = lin(g, 0, 400, 0, N, '#7a1f4f', '#1c0b2c');
      g.fillRect(0, 400, N, 240);
      g.fillStyle = '#ffb870';
      for (let i = 0; i < 9; i++) {
        const w = 220 - i * 18;
        g.globalAlpha = 0.8 - i * 0.07;
        g.fillRect(320 - w / 2 + (i % 2) * 14, 414 + i * 22, w, 6);
      }
      g.globalAlpha = 1;
    },
    smoke(g) {
      fill(g, '#050505');
      g.lineCap = 'round';
      for (let i = 0; i < 90; i++) {
        const u = i / 89;
        g.strokeStyle = `rgba(255,255,255,${0.05 + 0.5 * Math.pow(1 - Math.abs(u - 0.5) * 2, 3)})`;
        g.lineWidth = 1.6;
        g.beginPath();
        for (let y = 0; y <= N; y += 8) {
          const v = y / N,
            x = 320 + Math.sin(v * 7 + u * 2.2) * 150 * v + (u - 0.5) * 210 * Math.sin(v * Math.PI + 0.4);
          y ? g.lineTo(x, y) : g.moveTo(x, y);
        }
        g.stroke();
      }
    },
    paper(g) {
      fill(g, lin(g, 0, 0, 0, N, '#f6efe6', '#efe0ea'));
      ['#e3d3ea', '#d3c4e6', '#bfb4de', '#a9a5d4'].forEach((c, i) => {
        g.fillStyle = c;
        g.beginPath();
        g.moveTo(0, N);
        for (let x = 0; x <= N; x += 10) g.lineTo(x, 360 + i * 66 + 34 * Math.sin(x / 90 + i * 1.8));
        g.lineTo(N, N);
        g.fill();
      });
      orb(g, 420, 190, 92, '#fffdf4', '#fbe9c0');
      g.fillStyle = '#f4eae8';
      g.beginPath();
      g.arc(458, 168, 82, 0, TAU);
      g.fill();
    },
    clay(g) {
      fill(g, lin(g, 0, 0, N, N, '#a64a24', '#6b2411'));
      [
        [210, '#c4623a'],
        [150, '#8d3a1c'],
        [92, '#d97f4e'],
      ].forEach(([r, c], i) => {
        g.strokeStyle = c;
        g.lineWidth = 50;
        g.beginPath();
        g.arc(320 + (i - 1) * 34, 420, r, Math.PI, 0);
        g.lineTo(320 + (i - 1) * 34 + r, N);
        g.moveTo(320 + (i - 1) * 34 - r, 420);
        g.lineTo(320 + (i - 1) * 34 - r, N);
        g.stroke();
      });
      orb(g, 318, 560, 56, '#f3b083', '#b4502a', '#5c1d0c');
    },
    citrus(g) {
      fill(g, '#ffe100');
      g.fillStyle = '#111';
      for (let y = 0; y < 17; y++)
        for (let x = 0; x < 17; x++) {
          const r = 15 * (1 - (x + y) / 26);
          if (r > 1) {
            g.beginPath();
            g.arc(x * 40 + (y % 2) * 20, y * 40, r, 0, TAU);
            g.fill();
          }
        }
      orb(g, 370, 370, 205, '#fff7b0', '#ffd000', '#f3a200');
      g.fillStyle = '#fffbe0';
      g.beginPath();
      g.arc(370, 370, 168, 0, TAU);
      g.fill();
      for (let i = 0; i < 9; i++) {
        g.save();
        g.translate(370, 370);
        g.rotate((i * TAU) / 9);
        g.fillStyle = '#ffc61a';
        g.beginPath();
        g.moveTo(0, -16);
        g.arc(0, 0, 152, -Math.PI / 2 - 0.28, -Math.PI / 2 + 0.28);
        g.closePath();
        g.fill();
        g.restore();
      }
    },
    fern(g) {
      fill(g, lin(g, 0, 0, 0, N, '#04211f', '#0b4a40'));
      for (let k = 0; k < 5; k++) {
        g.save();
        g.translate(320 + (k - 2) * 70, N);
        g.rotate((k - 2) * 0.24);
        for (let i = 1; i < 17; i++)
          for (const d of [-1, 1]) {
            g.fillStyle = `hsl(${158 + k * 6},${62 + i}%,${24 + i * 2.2}%)`;
            g.beginPath();
            g.ellipse(d * (66 - i * 3), -i * 31, 58 - i * 2.8, 11, d * -0.5, 0, TAU);
            g.fill();
          }
        g.restore();
      }
    },
    stairs(g) {
      fill(g, lin(g, 0, 0, N, 0, '#0a1f8f', '#2b5bff'));
      for (let i = 0; i < 8; i++) {
        const y = 210 + i * 54,
          x = 300 - i * 36;
        g.fillStyle = lin(g, x, 0, x + 260, 0, '#cfe0ff', '#7f9dff');
        g.fillRect(x, y, 300 + i * 30, 20);
        g.fillStyle = '#0c2ab0';
        g.fillRect(x, y + 20, 300 + i * 30, 34);
      }
      g.fillStyle = '#eef4ff';
      g.beginPath();
      g.arc(450, 110, 56, Math.PI, 0);
      g.lineTo(506, 210);
      g.lineTo(394, 210);
      g.fill();
    },
    prism(g) {
      fill(g, lin(g, 0, 0, N, N, '#3a0ca3', '#7209b7', '#4361ee'));
      g.globalCompositeOperation = 'screen';
      [
        [230, 260, 170, '#f72585'],
        [410, 300, 150, '#4cc9f0'],
        [310, 430, 140, '#b5179e'],
        [450, 460, 90, '#ffd6ff'],
        [190, 430, 80, '#80ffdb'],
      ].forEach(([x, y, r, c]) => orb(g, x, y, r, '#ffffff', c, '#12002b'));
      g.globalCompositeOperation = 'source-over';
    },
  };
  const SONGS = [
    ['dusk', 'Harbour Lights', 'The Long Weekend', 214000],
    ['smoke', 'Nine', 'Ada Fenn', 161000],
    ['paper', 'Paper Garden', 'Sol & Vera', 252000],
    ['clay', 'Everything We Left on the Table', 'Northbound Choir', 305000],
    ['citrus', 'Citrus', 'Tropical Static', 183000],
    ['fern', 'Saudade Elétrica', 'Irmãos Vidal', 232000],
    ['stairs', 'Midnight Blueprint', 'Cobalt Room', 198000],
    ['prism', 'Ultraviolet', 'Kite & Comet', 192000],
  ];
  window.drawnSongs = () =>
    SONGS.map(([id, title, artist, durationMs]) => {
      const img = new OffscreenCanvas(N, N);
      DRAW[id](img.getContext('2d'));
      return { id, title, artist, durationMs, img };
    });
})();
