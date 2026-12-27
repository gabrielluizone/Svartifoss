#!/usr/bin/env python3
"""Which fonts of the picker are too wide for the track time in the footer of a layout.

Adds up the advance widths in the font files, so it needs no device. Layouts give the time a fixed
width and one line (`TrackFooter` in CuratedPlayerFaces.kt), and what does not fit is cut.
Needs fontTools. Run from anywhere: python3 tools/claude-review/largura_do_tempo.py
"""
from pathlib import Path

from fontTools.ttLib import TTFont

FONTS = Path(__file__).resolve().parents[2] / "mobile/src/main/res/font"
SIZE_SP = 13  # FaceGeometry.CuratedText.FOOTER_TIME_SP
ROOM = {"Aurora": .60, "Eclipse": .61, "Spectrum": .64, "Vinyl, Halo": .68}
TIMES = ("3:12 / 4:05", "13:12 / 14:05", "1:03:10 / 1:20:05")


def width_dp(font, text):
    glyphs, advances = font.getBestCmap(), font["hmtx"]
    return sum(advances[glyphs[ord(c)]][0] for c in text) / font["head"].unitsPerEm * SIZE_SP


fonts = {p.stem: TTFont(p, lazy=True) for p in sorted(FONTS.glob("*.[to]tf"))}
for screen in (192, 225):
    for time in TIMES:
        widths = {name: width_dp(font, time) for name, font in fonts.items()}
        for layout, share in ROOM.items():
            wide = [f"{n} {w:.0f}" for n, w in sorted(widths.items(), key=lambda i: -i[1]) if w > share * screen]
            if wide:
                print(f"{screen} dp, {time!r}, {layout} ({share * screen:.0f} dp): {', '.join(wide)}")
