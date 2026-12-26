# New layouts

The owner approved these 20 player layouts on 2026-12-26. `approved.webp` is the picture that was approved. How they get into the app is in `docs/new-layouts-plan.md`.

These are drawings for a browser, not app code. They stay here so that the layouts in the app can be compared with what was approved.

## What is here

- `layouts/` has one file per layout, numbered as in the picture. Each has `draw`, the player, and `alwaysOn`.
- `base.js` has what they share: text that fits, colours, pictures made once, the seed of a song. Every number is in dp of a 225 dp round screen.
- `covers.js` draws eight sample covers: a sunset, a black and white one, a pale one, a warm one, a loud one, a green one, a blue one and a violet one. The approved picture used other covers, so the colours differ from the ones drawn here.
- `render.mjs` turns them into images, with the fonts of the phone app.

## Draw them

It needs Node 20 or newer and Chrome. Set `CHROME` if it is not at `/usr/bin/google-chrome`.

```
npm install
mkdir -p out
node render.mjs sheet out/sheet.png                 # all 20
node render.mjs states out/states.png 1 5           # 1 to 5: start, near the end, paused, always on
node render.mjs one out/one.png lunar --track 1 --p .3 --size 384 --paused
node render.mjs one out/one.png lunar --on          # always on
node render.mjs covers out/covers                   # the sample covers, to push to a phone
```

`--songs file.json` uses other covers: `[{"id", "title", "artist", "durationMs", "cover": "file:///…"}]`.

## What the drawings read

`s.p` is the progress from 0 to 1, `s.t` the seconds since the screen opened, `s.e` 1 while playing and 0 when paused, `s.pos` and `s.left` the times in milliseconds, `s.q(1)` the next song and `s.q(-1)` the one before. `s.P.m`, `s.P.s` and `s.P.t` are three colours of the cover, each at the tones `a90` to `a6`.

## One known difference

A canvas in the browser cannot set the optical size of Google Sans Flex. Cutout and Encore were approved with it held at 144, so their letters come out slightly wider here than in `approved.webp`. The app has to set it.
