"""Compares what the watch does with each setting of each layout with what the phone offers.

The phone's test (`LayoutPiecesTest`) writes, for each layout and piece, whether the Watch tab has it,
how many points of its preview change and the reason where it cannot; the watch's
(`LayoutPiecesDeviceTest`) how many points of the player do. A piece that is offered has to change both.
"""
import glob
import sys

SEEN = 15
FINE = 2


def rows(pattern):
    found = {}
    for path in glob.glob(pattern, recursive=True):
        for line in open(path, encoding="utf-8"):
            cells = line.rstrip("\n").split("\t")
            found[cells[0], cells[1]] = cells[2:]
    return found


phone = rows(f"{sys.argv[1]}/**/pieces_phone_*.tsv")
watch = rows(f"{sys.argv[1]}/**/pieces_watch_*.tsv")
problems = []
if not phone:
    problems.append("the phone measured nothing")
for face in dict.fromkeys(face for face, _ in phone):
    if not any(asked == face for asked, _ in watch):
        problems.append(f"{face}: the watch did not draw it")
for (face, piece), (_, changed, *_) in watch.items():
    if not changed.lstrip("-").isdigit():
        problems.append(f"{face}: {piece} {changed}")
        continue
    offered, drawn, reason = (phone.get((face, piece)) or ["false", "0", ""])[:3]
    if offered == "true" and not reason and int(changed) < (FINE if piece.endswith(".roundness") else SEEN):
        problems.append(f"{face}: {piece} is offered and changes nothing on the watch (phone {drawn})")
print(f"{len(watch)} settings of {len({face for face, _ in watch})} layouts")
if problems:
    print("\n".join(problems))
    sys.exit(1)
