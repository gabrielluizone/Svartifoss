#!/usr/bin/env python3
"""Turns a recording into the rules that ship:

make-rules.py watch <recording> > wear/src/main/baseline-prof.txt
make-rules.py phone <recording> > mobile/src/main/baseline-prof.txt
"""
import re
import sys

# Only in debug builds, so they would match nothing in a release.
DEBUG_ONLY = re.compile(r"L(com/svartifoss/snfell/(watch/)?debug/|androidx/compose/ui/tooling/)")
# A recording shows the one layout that was chosen. The others get the same treatment, and so does the
# glass, whose first picture takes many times as long while its code is not translated.
GLASS = "HPLcom/svartifoss/snfell/common/glass/**->**(**)**"
SCENES = "HPLcom/svartifoss/snfell/common/scene/**->**(**)**"
WHOLE = {
    "watch": ["HPLcom/svartifoss/snfell/watch/view/face/**->**(**)**", "Lcom/svartifoss/snfell/watch/view/face/**;", GLASS, SCENES],
    "phone": ["HPLcom/svartifoss/snfell/view/watchface/WatchPreviewView;->**(**)**", GLASS, SCENES],
}
PRIMITIVES = dict(void="V", boolean="Z", byte="B", char="C", short="S", int="I", long="J", float="F", double="D")
OLD_METHOD = re.compile(r"(\S+) ([^(]+)\.([^.(]+)\(([^)]*)\)")


def descriptor(name):
    """java.lang.String[] as [Ljava/lang/String;"""
    element = name.rstrip("[]")
    return "[" * name.count("[]") + (PRIMITIVES.get(element) or f"L{element.replace('.', '/')};")


def recorded(lines):
    """The rules of a recording. Android 13 writes rules, older versions a list for each flag."""
    if not lines[0].startswith("=== "):
        yield from lines
        return
    flags, kind = {}, None
    for line in lines:
        heading = re.match(r"(hot methods|startup methods|post startup methods|classes):(.*)", line)
        if heading:
            kind, line = {"h": "H", "s": "S", "p": "P", "c": ""}[line[0]], heading[2].strip()
        elif line.startswith(("=== ", "base.apk", "ProfileInfo")):
            kind = None
        if kind is None or not line:
            continue
        method = OLD_METHOD.match(line)
        if kind and method:
            returns, owner, name, takes = method.groups()
            takes = "".join(descriptor(one) for one in takes.split(", ") if one)
            flags.setdefault(f"{descriptor(owner)}->{name}({takes}){descriptor(returns)}", set()).add(kind)
        elif not kind:
            flags[descriptor(line.rstrip(","))] = set()
    for rule, kinds in flags.items():
        yield "".join(flag for flag in "HSP" if flag in kinds) + rule


device, recording = sys.argv[1:]
without_flags = lambda rule: re.sub(r"^[HSP]*(?=\[*L)", "", rule)
rules = {rule for rule in recorded([line.strip() for line in open(recording)])
         if without_flags(rule).startswith("L") and not DEBUG_ONLY.match(without_flags(rule))}
print(f"# Recorded on a {device} with tools/baseline-profile, see docs/baseline-profile.md. Do not edit by hand.")
print("\n".join(WHOLE[device] + sorted(rules, key=lambda rule: (without_flags(rule), rule))))
