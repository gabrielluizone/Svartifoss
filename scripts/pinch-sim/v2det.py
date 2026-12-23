"""Candidate redesign of the calibrated pinch detector, prototyped for the benchmark.

Pipeline: per-axis two-stage high-pass on accel and gyro (cut-off chosen by the fit) -> magnitudes
u, v -> score s^2 = w*(u/A)^2 + (1-w)*(v/G)^2 -> envelope e = RMS of s over 3 samples -> pulses
against max(theta, k * background median) -> an isolated pair of pulses of similar strength ->
confirmed after a short quiet.
"""
import math
import numpy as np

MAX_GAP_NS = 250_000_000
WARMUP_NS = 400_000_000
CUTOFFS = (4.0, 6.0, 9.0)

ENV = 3                 # samples in the envelope, ~58 ms
ACTIVITY = 0.5          # fraction of the trigger that still counts as "something happened"
BG_WINDOW = 44          # samples of background, ~0.85 s
BG_LAG = 8              # newest samples left out of the background, ~150 ms
BG_FACTOR = 3.0
MAX_PULSE_NS = 260_000_000
MIN_GAP_NS = 120_000_000
MAX_RATIO = 4.0
ISOLATION = 1.25
MIN_QUIET_NS = 150_000_000
MAX_POST_QUIET_NS = 350_000_000
NOISE_GUARD = 2.0

P = dict(env=ENV, activity=ACTIVITY, bg_factor=BG_FACTOR, max_pulse=MAX_PULSE_NS,
         max_ratio=MAX_RATIO, isolation=ISOLATION, min_quiet=MIN_QUIET_NS,
         max_post=MAX_POST_QUIET_NS, guard=NOISE_GUARD, end_peak=0.0, floor_thr=0.0, soft=1.0)


def hp2(x, ts, fc):
    """Two cascaded one-pole high-passes per axis, coefficient from the real sample interval."""
    tau = 1.0 / (2 * math.pi * fc)
    dt = np.diff(ts) / 1e9
    a = tau / (tau + dt)
    y1 = np.zeros_like(x, dtype=float)
    y2 = np.zeros_like(x, dtype=float)
    for i in range(1, len(x)):
        y1[i] = a[i - 1] * (y1[i - 1] + x[i] - x[i - 1])
        y2[i] = a[i - 1] * (y2[i - 1] + y1[i] - y1[i - 1])
    return y2


SWAY_FAST = 0.08
SWAY_SLOW = 0.8
SWAY_HOLD = 0.4
SWAY_WEIGHT = 0.35      # 1 m/s2 of carried-about wrist counts like 0.35 rad/s of turning


def vectors(ts, acc, gyr, fc):
    """High-passed accel and gyro vectors, sustained motion, after the warm-up."""
    a = hp2(acc, ts, fc)
    g = hp2(gyr, ts, fc)
    mag = np.linalg.norm(gyr, axis=1)
    rot = np.zeros(len(ts))
    sway = np.zeros(len(ts))
    fast = acc[0].astype(float).copy()
    slow = acc[0].astype(float).copy()
    for i in range(1, len(ts)):
        dt = (ts[i] - ts[i - 1]) / 1e9
        k = dt / (0.15 + dt)
        rot[i] = rot[i - 1] + k * (mag[i] - rot[i - 1])
        fast += dt / (SWAY_FAST + dt) * (acc[i] - fast)
        slow += dt / (SWAY_SLOW + dt) * (acc[i] - slow)
        band = float(np.linalg.norm(fast - slow))
        sway[i] = sway[i - 1] + dt / (SWAY_HOLD + dt) * (band - sway[i - 1])
    keep = (ts - ts[0]) >= WARMUP_NS
    # one "sustained motion" number: turning, or being carried about
    return ts[keep], a[keep], g[keep], rot[keep], sway[keep]


def channel(vec, direction):
    """Magnitude, or the part along a learned direction when one is given."""
    if direction is None:
        return np.linalg.norm(vec, axis=1)
    return np.abs(vec @ direction)


SWAY_LIMIT = 0.5        # m/s2 of sustained low-band acceleration: walking, a gesturing arm


def features(ts, acc, gyr, fc, da=None, dg=None):
    t, a, g, rot, sway = vectors(ts, acc, gyr, fc)
    return t, channel(a, da), channel(g, dg), rot, sway


def main_direction(samples):
    """Top principal direction of the vectors and the share of energy along it."""
    c = samples.T @ samples
    w, v = np.linalg.eigh(c)
    return v[:, -1], float(w[-1] / max(1e-18, w.sum()))


def envelope(u, v, A, G, w, n=ENV):
    s2 = w * (u / A) ** 2 + (1 - w) * (v / G) ** 2
    c = np.cumsum(np.insert(s2, 0, 0.0))
    out = np.empty(len(s2))
    for i in range(len(s2)):
        lo = max(0, i - n + 1)
        out[i] = math.sqrt((c[i + 1] - c[lo]) / (i + 1 - lo))
    return out


def background(e):
    n = len(e)
    out = np.zeros(n)
    for i in range(n):
        lo = max(0, i - BG_LAG - BG_WINDOW)
        hi = max(0, i - BG_LAG)
        out[i] = np.median(e[lo:hi]) if hi - lo >= 8 else 0.0
    return out


def detect(t, e, rot, bg, theta, rot_limit, noise, sens=100, max_gap_ms=800, cooldown_ms=1000,
           confirm=True, p=P, trace=None, sway=None):
    """Pair logic over the envelope. Returns detection timestamps."""
    base = max(p['guard'] * noise, theta / (sens / 100.0))
    max_gap = max_gap_ms * 1_000_000
    cooldown = cooldown_ms * 1_000_000
    out = []
    in_pulse = False
    p_start = 0
    p_peak = 0.0
    p_valid = True
    p_level = 0.0
    first = None            # (start, end, peak, trigger at its start)
    pending = None          # (fire time, floor)
    p_thr = 0.0
    last_det = 0
    prev_t = 0
    n = len(t)

    def quiet_before(i_start, t_start, need, floor):
        """No sample at or above floor in [t_start - need, t_start - 30 ms]."""
        j = i_start - 1
        while j >= 0 and t_start - int(t[j]) <= need:
            if t_start - int(t[j]) >= 30_000_000 and float(e[j]) >= floor:
                return False
            j -= 1
        return True

    first_i = 0
    p_i = 0
    if sway is not None and p.get('sway_limit'):
        # one veto signal: turning past its limit, or being carried about past the sway limit
        rot = np.maximum(rot, np.where(sway > p['sway_limit'], rot_limit * 2 + 1, 0.0))
    for i in range(n):
        ti = int(t[i])
        ei = float(e[i])
        if prev_t and ti - prev_t > MAX_GAP_NS:
            in_pulse = False
            first = pending = None
        prev_t = ti
        thr = max(base, p['bg_factor'] * float(bg[i]))
        if pending is not None and not in_pulse and ei >= pending[1]:
            if trace is not None: trace.append((ti, 'cancel: activity in the confirmation quiet'))
            pending = None
            first = None
        if in_pulse:
            if ei > p_peak:
                p_peak = ei
            if float(rot[i]) > rot_limit or ti - p_start > p['max_pulse']:
                p_valid = False
            if ei <= max(p_level, p['end_peak'] * p_peak):
                in_pulse = False
                if not p_valid:
                    if trace is not None: trace.append((ti, 'pulse invalid (rotation or too long)'))
                    first = pending = None
                elif first is None:
                    first = (p_start, ti, p_peak, p_thr)
                    first_i = p_i
                else:
                    gap = p_start - first[0]
                    if gap < MIN_GAP_NS:
                        first = (first[0], ti, max(first[2], p_peak), first[3])   # ringing: same tap
                    elif gap > max_gap:
                        first = (p_start, ti, p_peak, p_thr)
                        first_i = p_i
                    else:
                        lo = min(p_peak, first[2])
                        ratio = max(p_peak, first[2]) / max(1e-9, lo)
                        line = max(first[3], p_thr)
                        floor = max(p['activity'] * lo, p['floor_thr'] * line)
                        need = max(p['min_quiet'], p['isolation'] * gap)
                        # the pair as a whole has to reach the line; either tap may fall a
                        # little short of it when the other makes up for it
                        ok_ratio = ratio <= p['max_ratio'] and math.sqrt(p_peak * first[2]) >= line
                        ok_pre = quiet_before(first_i, first[0], need, floor)
                        ok_cool = last_det == 0 or first[0] - last_det >= cooldown
                        if ok_ratio and ok_pre and ok_cool:
                            post = min(p['max_post'], need) if confirm else 0
                            pending = (ti + post, floor)
                            first = None
                        else:
                            if trace is not None:
                                trace.append((ti, f'pair refused ratio={ok_ratio} pre={ok_pre} cool={ok_cool}'))
                            first = (p_start, ti, p_peak, p_thr)
                            first_i = p_i
        elif ei >= thr * p['soft']:
            in_pulse = True
            p_start = ti
            p_i = i
            p_peak = ei
            p_thr = thr
            p_level = thr * 0.5 * p['soft']
            p_valid = float(rot[i]) <= rot_limit
        elif first is not None and ti - first[0] > max_gap:
            first = None
        if pending is not None and not in_pulse and ti >= pending[0]:
            out.append(ti)
            last_det = ti
            pending = None
            first = None
    return out


def quantile(v, q):
    s = sorted(v)
    idx = (len(s) - 1) * q
    lo = int(idx)
    hi = min(lo + 1, len(s) - 1)
    return s[lo] + (s[hi] - s[lo]) * (idx - lo)


def second_peak(t, x):
    """The weaker of the two strongest separated peaks: both taps have to clear the line."""
    order = np.argsort(x)[::-1]
    best = int(order[0])
    for j in order[1:]:
        if abs(int(t[j]) - int(t[best])) >= MIN_GAP_NS:
            return float(x[j]), best, int(j)
    return 0.0, best, best


THETAS = [0.10 * (1.15 ** k) for k in range(24)]      # 0.10 .. 2.5
ROT_FACTORS = (3.0, 2.0, 1.4, 1.0)


def tap_indices(t, x):
    _, i1, i2 = second_peak(t, x)
    return i1, i2


class Variant:
    def __init__(self, project=False, bg_factor=BG_FACTOR, guard=NOISE_GUARD, low_bias=0.5,
                 cutoffs=CUTOFFS, env=ENV, **more):
        self.project = project
        self.low_bias = low_bias
        self.cutoffs = cutoffs
        self.p = dict(P, bg_factor=bg_factor, guard=guard, env=env, **more)

    def calibrate(self, session, verbose=False):
        best = None
        reasons = []
        p = self.p
        for fc in self.cutoffs:
            rest_v = vectors(*session['rest'], fc)
            trials_v = [vectors(*tr, fc) for tr in session['trials']]
            move_v = vectors(*session['movement'], fc)
            trials_v = [tr for tr in trials_v if len(tr[0]) >= 10]
            if len(rest_v[0]) < 20 or len(move_v[0]) < 20 or len(trials_v) < 4:
                return None, 'incomplete'
            options = [(None, None)]
            if self.project:
                # the two taps of each attempt, found on the plain magnitude
                acc_s, gyr_s = [], []
                for tr in trials_v:
                    m = np.linalg.norm(tr[1], axis=1)
                    for i in tap_indices(tr[0], m):
                        lo, hi = max(0, i - 2), min(len(m), i + 3)
                        acc_s.append(tr[1][lo:hi])
                        gyr_s.append(tr[2][lo:hi])
                da, share_a = main_direction(np.vstack(acc_s))
                dg, share_g = main_direction(np.vstack(gyr_s))
                options.append((da if share_a >= 0.55 else None, dg if share_g >= 0.55 else None))
            for da, dg in options:
                def feat(seg):
                    return seg[0], channel(seg[1], da), channel(seg[2], dg), seg[3], seg[4]
                rest = feat(rest_v)
                trials = [feat(tr) for tr in trials_v]
                move = feat(move_v)
                su = quantile(rest[1], 0.95)
                sv = quantile(rest[2], 0.95)
                A = quantile([second_peak(tr[0], tr[1])[0] for tr in trials], 0.5)
                G = quantile([second_peak(tr[0], tr[2])[0] for tr in trials], 0.5)
                snr_u = A / max(su, 1e-9)
                snr_v = G / max(sv, 1e-9)
                if snr_u < 3 and snr_v < 3:
                    reasons.append('weak')
                    continue
                A = max(A, 3 * su)
                G = max(G, 3 * sv)
                w = snr_u ** 2 / (snr_u ** 2 + snr_v ** 2)
                e_rest = envelope(rest[1], rest[2], A, G, w, p['env'])
                noise = quantile(e_rest, 0.95)
                e_tr = [envelope(tr[1], tr[2], A, G, w, p['env']) for tr in trials]
                e_mv = envelope(move[1], move[2], A, G, w, p['env'])
                bg_rest = background(e_rest)
                bg_tr = [background(x) for x in e_tr]
                bg_mv = background(e_mv)
                rots = []
                for tr, et in zip(trials, e_tr):
                    i1, i2 = tap_indices(tr[0], et)
                    rots.append(max(float(tr[3][i1]), float(tr[3][i2])))
                base_rot = max(0.35, quantile(rots, 0.75) * 1.5 + 0.1)
                required = max(3, math.ceil(len(trials) * 2 / 3))
                for factor in ROT_FACTORS:
                    limit = base_rot * factor
                    rows = []
                    for th in THETAS:
                        if th < p['guard'] * noise:
                            rows.append((th, -1, 99))
                            continue
                        rec = sum(1 for tr, et, bt in zip(trials, e_tr, bg_tr)
                                  if len(detect(tr[0], et, tr[3], bt, th, limit, noise, p=p, sway=tr[4])) >= 1)
                        fp = (len(detect(move[0], e_mv, move[3], bg_mv, th, limit, noise, p=p, sway=move[4]))
                              + len(detect(rest[0], e_rest, rest[3], bg_rest, th, limit, noise, p=p, sway=rest[4])))
                        rows.append((th, rec, fp))
                    run = best_run = []
                    for r in rows:
                        if r[2] == 0 and r[1] >= required:
                            run = run + [r]
                            if len(run) > len(best_run):
                                best_run = run
                        else:
                            run = []
                    if not best_run:
                        top = max((r[1] for r in rows), default=0)
                        reasons.append('movement' if top >= required else 'unrecognized')
                        continue
                    lo, hi = best_run[0][0], best_run[-1][0]
                    margin = hi / lo
                    theta = lo ** (1 - self.low_bias) * hi ** self.low_bias
                    top = max(r[1] for r in best_run)
                    # separation: how far the usable thresholds sit above the resting wrist
                    quality = hi / max(noise, 1e-9)
                    cand = (top, quality, margin,
                            dict(fc=fc, A=A, G=G, w=w, theta=theta, rot=limit, noise=noise,
                                 da=da, dg=dg))
                    if verbose:
                        print(f'   fc={fc} proj={da is not None},{dg is not None} w={w:.2f} rot x{factor}: '
                              f'run {lo:.2f}..{hi:.2f} theta {theta:.2f} top {top} noise {noise:.3f} '
                              f'snr u {snr_u:.1f} v {snr_v:.1f} quality {quality:.1f}')
                    if (best is None or cand[0] > best[0]
                            or (cand[0] == best[0] and cand[1] > best[1] * 1.1)):
                        best = cand
        if best is None:
            order = ['weak', 'unrecognized', 'movement']
            reason = max(reasons, key=order.index) if reasons else 'weak'
            return None, reason
        return best[3], 'ok'

    def run(self, profile, ts, acc, gyr, **settings):
        t, u, v, rot, sway = features(ts, acc, gyr, profile['fc'], profile['da'], profile['dg'])
        e = envelope(u, v, profile['A'], profile['G'], profile['w'], self.p['env'])
        return detect(t, e, rot, background(e), profile['theta'], profile['rot'],
                      profile['noise'], p=self.p, sway=sway, **settings)


mag = Variant(project=False)
proj = Variant(project=True, bg_factor=2.2)
f1 = Variant(project=True, bg_factor=2.2, end_peak=0.4, floor_thr=0.8, sway_limit=SWAY_LIMIT)
f2 = Variant(project=True, bg_factor=2.2, end_peak=0.4, floor_thr=0.8, sway_limit=SWAY_LIMIT, low_bias=0.3)
f3 = Variant(project=True, bg_factor=2.2, end_peak=0.4, floor_thr=0.8, sway_limit=SWAY_LIMIT, low_bias=0.3, soft=0.75)
f4 = Variant(project=False, bg_factor=2.2, end_peak=0.4, floor_thr=0.8, sway_limit=SWAY_LIMIT, low_bias=0.3, soft=0.75)
calibrate = mag.calibrate
run = mag.run
