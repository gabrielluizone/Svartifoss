"""Python port of the shipping detector (ExperimentalPinch.kt), for a baseline."""
import math
import numpy as np

MAX_GAP = 250_000_000
REF = 0.6


def features(ts, acc, gyr):
    """PinchMotionFilter: one-pole gravity tracker (tau 0.12 s), 400 ms warm-up."""
    out = []
    g = None
    first = last = 0
    for i in range(len(ts)):
        t = int(ts[i])
        rot = float(np.linalg.norm(gyr[i]))
        if last == 0 or t - last > MAX_GAP:
            first = last = t
            g = acc[i].astype(float).copy()
            continue
        sec = (t - last) / 1e9
        alpha = sec / (0.12 + sec)
        g += alpha * (acc[i] - g)
        last = t
        a = float(np.linalg.norm(acc[i] - g))
        if t - first < 400_000_000:
            continue
        out.append((t, a, rot))
    return out


def noise_guard(noise):
    return noise * 2.5 + 0.03


class Detector:
    def __init__(self, cal, sens=100, max_gap_ms=800, cooldown_ms=1000):
        noise, peak, rot = cal
        self.thr = max(noise_guard(noise), peak * REF / (sens / 100.0))
        self.rel = self.thr * 0.55
        self.rot = rot
        self.max_gap = max_gap_ms * 1_000_000
        self.cool = cooldown_ms * 1_000_000
        self.reset()

    def reset(self):
        self.last = self.first = self.rise = self.det = 0
        self.above = False

    def add(self, f):
        t, a, r = f
        if self.last and t - self.last > MAX_GAP:
            self.reset()
            self.last = t
            return False
        self.last = t
        if r > self.rot:
            self.first = self.rise = 0
            self.above = True
            return False
        if self.det and t - self.det < self.cool:
            self.first = self.rise = 0
            self.above = a > self.rel
            return False
        if self.first and t - self.first > self.max_gap:
            self.first = 0
        if a <= self.rel:
            self.above = False
            return False
        if self.above or a < self.thr:
            return False
        self.above = True
        since = t - self.rise
        had = self.rise != 0
        self.rise = t
        if had and since < 120_000_000:
            return False
        if self.first == 0:
            self.first = t
            return False
        self.first = 0
        self.det = t
        return True


def detections(cal, feats, **kw):
    d = Detector(cal, **kw)
    return [f[0] for f in feats if d.add(f)]


def quantile(v, q):
    s = sorted(v)
    idx = (len(s) - 1) * q
    lo = int(idx)
    hi = min(lo + 1, len(s) - 1)
    return s[lo] + (s[hi] - s[lo]) * (idx - lo)


def fit(rest, trials, movement):
    """PinchCalibrationFitter.evaluate; returns (cal or None, reason)."""
    usable = [t for t in trials if len(t) >= 10]
    if len(rest) < 20 or len(movement) < 20 or len(usable) < 4:
        return None, 'incomplete'
    noise = quantile([f[1] for f in rest], 0.95)
    peaks = [max(f[1] for f in t) for t in usable]
    peak = quantile(peaks, 0.5)
    min_peak = max(noise * 3.5, noise + 0.06)
    required = max(3, math.ceil(len(usable) * 2 / 3))
    if peak <= min_peak or sum(p > min_peak for p in peaks) < required:
        return None, 'weak'
    guard = noise_guard(noise)
    if guard >= peak * 0.9:
        return None, 'weak'
    pulse_rot = [max(f[2] for f in t if f[1] >= peaks[i] * 0.5) for i, t in enumerate(usable)]
    base = max(0.15, quantile(pulse_rot, 0.75) * 1.5 + 0.05)
    best = None
    most = None
    for frac in (0.6, 0.5, 0.4, 0.3):
        thr = max(guard, peak * frac)
        for factor in (1.0, 0.8, 0.65, 1.6, 2.5):
            cal = (noise, thr / REF, max(0.15, base * factor))
            rec = sum(1 for t in usable if len(detections(cal, t)) >= 1)
            fp = len(detections(cal, movement)) + len(detections(cal, rest))
            if most is None or rec > most[1]:
                most = (cal, rec, fp)
            if rec >= required and fp == 0 and (best is None or rec > best[1]):
                best = (cal, rec, fp)
    if best:
        return best[0], 'ok'
    return None, ('movement' if most and most[1] >= required else 'unrecognized')
