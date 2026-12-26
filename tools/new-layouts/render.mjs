// Draws the approved layouts to a PNG. See README.md.
import { chromium } from 'playwright-core';
// The package's own index does not load in Node, its files do.
import { Hct } from './node_modules/@material/material-color-utilities/hct/hct.js';
import { QuantizerCelebi } from './node_modules/@material/material-color-utilities/quantize/quantizer_celebi.js';
import { Score } from './node_modules/@material/material-color-utilities/score/score.js';
import { argbFromRgb } from './node_modules/@material/material-color-utilities/utils/color_utils.js';
import { hexFromArgb } from './node_modules/@material/material-color-utilities/utils/string_utils.js';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const FONTS = path.join(HERE, '../../mobile/src/main/res/font');
const args = process.argv.slice(2), options = {}, words = [];
for (let i = 0; i < args.length; i++) {
  if (!args[i].startsWith('--')) words.push(args[i]);
  else options[args[i].slice(2)] = args[i + 1] === undefined || args[i + 1].startsWith('--') ? true : args[++i];
}
const [mode, out, ...rest] = words;
if (!['sheet', 'states', 'one', 'covers'].includes(mode) || !out) {
  console.error('node render.mjs sheet out.png | states out.png 1 5 | one out.png basalt [--track 3] [--p .5] [--size 450] [--paused] [--on] | covers folder');
  process.exit(1);
}

// family in the drawings, file, weights it has, widths it has
const families = [
  ['GSans', 'google_sans_regular', '400'], ['GSansB', 'google_sans_bold', '700'], ['Flex', 'google_sans_flex', '1 1000', '25% 151%'],
  ['SpaceG', 'space_grotesk_regular', '300 700'], ['Outfit', 'outfit_regular', '100 900'], ['Marcellus', 'marcellus_regular', '400'],
  ['Urbanist', 'urbanist_regular', '100 900'], ['Caveat', 'caveat_regular', '400 700'], ['FiraCode', 'fira_code_regular', '300 700'],
  ['Fraunces', 'fraunces_regular', '100 900'], ['Saira', 'saira_regular', '100 900', '50% 125%'], ['Bebas', 'bebas_neue_regular', '400'],
  ['Inter', 'inter_regular', '100 900'], ['Jost', 'jost_regular', '100 900'], ['PressStart', 'press_start_2p_regular', '400'],
  // Canvas knows widths by name only, and none as narrow as this font goes. A face declared at one
  // width is always drawn at it.
  ...[25, 32, 40, 50, 62, 75, 88, 100, 113, 126, 151].map((w) => ['FlexW' + w, 'google_sans_flex', '900', w + '%']),
].map(([family, file, weight, stretch]) => ({ family, url: pathToFileURL(path.join(FONTS, file + '.ttf')).href, weight, stretch }));

// Three colours that are really on the cover, each at the tones the drawings ask for. The app takes
// its accents instead, moved to the same tones.
const palette = (bytes) => {
  const pixels = [];
  for (let i = 0; i < bytes.length; i += 4) pixels.push(argbFromRgb(bytes[i], bytes[i + 1], bytes[i + 2]));
  const counts = QuantizerCelebi.quantize(pixels, 128);
  const seed = Hct.fromInt(Score.score(counts, { desired: 6, filter: false, fallbackColorARGB: 0xff888888 })[0]);
  const total = pixels.length, apart = (a, b) => { const d = Math.abs(a - b) % 360; return d > 180 ? 360 - d : d; };
  const lively = [...counts].map(([c, n]) => ({ h: Hct.fromInt(c), n: n / total }))
    .filter((s) => s.h.chroma > 18 && s.h.tone > 18 && s.n > .004)
    .map((s) => ({ ...s, v: s.h.chroma * Math.pow(s.n, .32) * (1 - Math.abs(s.h.tone - 62) / 120) }))
    .sort((a, b) => b.v - a.v);
  const main = (lively[0] || { h: seed }).h;
  const second = (lively.find((s) => apart(s.h.hue, main.hue) > 28) || { h: Hct.from((main.hue + (main.chroma < 8 ? 0 : 38)) % 360, main.chroma * .8, main.tone) }).h;
  const third = (lively.find((s) => apart(s.h.hue, main.hue) > 28 && apart(s.h.hue, second.hue) > 28) || { h: Hct.from((main.hue + 320) % 360, main.chroma * .7, main.tone) }).h;
  const tones = (h) => {
    const c = h.chroma, floor = (v) => c < 6 ? c : Math.max(c, v), hex = (ch, t) => hexFromArgb(Hct.from(h.hue, ch, t).toInt());
    return { a90: hex(Math.min(c, 34), 90), a80: hex(Math.max(Math.min(c, 64), c < 6 ? c : 28), 80), a70: hex(floor(48), 70), a60: hex(floor(56), 60),
      a50: hex(floor(60), 50), a40: hex(floor(44), 40), a30: hex(Math.min(c, 40), 30), a20: hex(Math.min(c, 30), 20), a12: hex(Math.min(c, 22), 12), a6: hex(Math.min(c, 14), 6) };
  };
  return { m: tones(main), s: tones(second), t: tones(third) };
};

// layout, song and place in it for the sheet: a file with [["basalt",0,.56],…], or these
const pick = options.pick ? JSON.parse(fs.readFileSync(options.pick)) : [['basalt', 5, .56], ['satellite', 7, .4], ['movement', 6, .58], ['swell', 0, .52],
  ['cassette', 3, .45], ['acoustic', 3, .62], ['lunar', 2, .6], ['departures', 4, .48], ['cutout', 0, .55], ['tuner', 6, .47], ['countdown', 7, .34],
  ['ticket', 0, .52], ['transit', 2, .45], ['side_a', 5, .58], ['wheel', 6, .38], ['stars', 1, .6], ['encore', 0, .59], ['bento', 4, .55],
  ['eight_bit', 0, .42], ['kaleido', 7, .62]];

const browser = await chromium.launch({ executablePath: process.env.CHROME || '/usr/bin/google-chrome', args: ['--allow-file-access-from-files', '--disable-gpu'] });
const page = await browser.newPage(), problems = [];
page.on('pageerror', (e) => problems.push(e.message));
await page.goto(pathToFileURL(path.join(HERE, 'page.html')).href);
for (const f of ['base.js', 'covers.js', ...fs.readdirSync(path.join(HERE, 'layouts')).sort().map((f) => 'layouts/' + f)]) await page.addScriptTag({ path: path.join(HERE, f) });

// --songs file.json: [{id, title, artist, durationMs, cover: "file:///…"}] in place of the drawn ones
const pixels = await page.evaluate(async ({ families, songs }) => {
  await Promise.all(families.map(async (f) => {
    const face = new FontFace(f.family, `url(${f.url})`, { weight: f.weight, ...(f.stretch ? { stretch: f.stretch } : {}) });
    document.fonts.add(await face.load());
  }));
  window.TRACKS = songs ? await Promise.all(songs.map(async (s) => {
    const i = new Image(); i.src = s.cover; await i.decode();
    const img = new OffscreenCanvas(640, 640); img.getContext('2d').drawImage(i, 0, 0, 640, 640);
    return { ...s, img };
  })) : drawnSongs();
  return TRACKS.map((t) => { t.h = L.hash(t.title + t.artist); const x = new OffscreenCanvas(112, 112).getContext('2d'); x.imageSmoothingQuality = 'high'; x.drawImage(t.img, 0, 0, 112, 112); return [...x.getImageData(0, 0, 112, 112).data]; });
}, { families, songs: options.songs ? JSON.parse(fs.readFileSync(options.songs)) : null });
await page.evaluate((pals) => pals.forEach((p, i) => { TRACKS[i].pal = p; }), pixels.map(palette));

const png = async (fn, arg) => Buffer.from((await page.evaluate(fn, arg)).split(',')[1], 'base64');
if (mode === 'covers') {
  fs.mkdirSync(out, { recursive: true });
  const ids = await page.evaluate(() => TRACKS.map((t) => t.id));
  for (const [i, id] of ids.entries()) fs.writeFileSync(path.join(out, id + '.png'), await png(async (i) => { const c = document.createElement('canvas'); c.width = c.height = 640; c.getContext('2d').drawImage(TRACKS[i].img, 0, 0); return c.toDataURL(); }, i));
} else if (mode === 'one') {
  const state = { i: +(options.track ?? 0), p: +(options.p ?? .5), t: +(options.t ?? 2.1), playing: !options.paused, on: !!options.on };
  fs.writeFileSync(out, await png(({ key, state, size }) => { const c = document.createElement('canvas'); c.width = c.height = size; paint(c.getContext('2d'), LAYOUTS.find((l) => l.key === key), state, size); return c.toDataURL(); }, { key: rest[0], state, size: +(options.size ?? 450) }));
} else {
  fs.writeFileSync(out, await png(({ mode, pick, from, size }) => {
    const states = mode === 'states', S = size, gap = 18, label = 34, cols = states ? 4 : 5, cells = [];
    for (const [k, [key, i, p]] of pick.entries()) {
      const j = (n) => (i + n) % TRACKS.length;
      if (!states) cells.push([key, { i, p, t: 2.1 }, `${from + k}  ${LAYOUTS.find((l) => l.key === key).name}`]);
      else [[{ i: j(3), p: .18, t: 3.4 }, 'start'], [{ i: j(6), p: .84, t: 5.2 }, 'near the end'], [{ i: j(1), p: .5, playing: false }, 'paused'], [{ i, p: .5, on: true }, 'always on']]
        .forEach(([s, what], n) => cells.push([key, s, n ? what : `${from + k}  ${LAYOUTS.find((l) => l.key === key).name}: ${what}`]));
    }
    const c = document.createElement('canvas'), g = c.getContext('2d');
    c.width = gap + cols * (S + gap); c.height = gap + Math.ceil(cells.length / cols) * (S + gap + label);
    g.fillStyle = '#232428'; g.fillRect(0, 0, c.width, c.height);
    cells.forEach(([key, state, text], n) => {
      const x = gap + (n % cols) * (S + gap), y = gap + Math.floor(n / cols) * (S + gap + label), o = new OffscreenCanvas(S, S);
      paint(o.getContext('2d'), LAYOUTS.find((l) => l.key === key), state, S);
      g.drawImage(o, x, y); g.fillStyle = '#e6e6e6'; g.font = '18px GSans'; g.textAlign = 'center'; g.fillText(text, x + S / 2, y + S + 24);
    });
    return c.toDataURL();
  }, { mode, pick: mode === 'states' ? pick.slice(+(rest[0] ?? 1) - 1, +(rest[1] ?? pick.length)) : pick, from: mode === 'states' ? +(rest[0] ?? 1) : 1, size: +(options.size ?? 300) }));
}
await browser.close();
console.log(problems.join('\n') || 'ok', out);
