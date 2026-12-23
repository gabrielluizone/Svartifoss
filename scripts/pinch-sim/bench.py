"""Benchmarks a detector implementation on the synthetic corpus.

A detector module provides:
  calibrate(session) -> profile or None   (session: dict of raw segments)
  run(profile, ts, acc, gyr, **settings) -> list of detection timestamps (ns)
"""
import sys
import numpy as np
import gen

LEAD = 0.6  # s of lead-in before anything that matters, for filter warm-up


def session(rng, user, cal_scale=1.0):
    """Raw calibration recording: rest, six attempts, arm movement."""
    rest = gen.make(rng, 4 + LEAD, 'hold')
    trials = []
    for _ in range(6):
        t0 = LEAD + rng.uniform(0.5, 1.6)
        trials.append(gen.make(rng, 3 + LEAD, 'hold', user, gen.pair_times(rng, t0),
                               tap_scale=cal_scale))
    move = gen.make(rng, 6 + LEAD, 'move', jerks=3)
    return dict(rest=rest, trials=trials, movement=move)


RECALL_CASES = [
    ('still 1.0x', dict(context='still'), 1.0),
    ('still 0.7x', dict(context='still'), 0.7),
    ('still 0.5x', dict(context='still'), 0.5),
    ('hold 1.0x', dict(context='hold'), 1.0),
    ('hold 0.7x', dict(context='hold'), 0.7),
    ('drift 1.0x', dict(context='drift'), 1.0),
    ('drift 0.7x', dict(context='drift'), 0.7),
    ('active 1.0x', dict(context='active'), 1.0),
    ('walk 1.0x', dict(context='hold', walk=True), 1.0),
]

FP_CASES = [
    ('still', dict(context='still')),
    ('hold', dict(context='hold')),
    ('drift', dict(context='drift')),
    ('active', dict(context='active')),
    ('move+jerks', dict(context='move', jerks=12)),
    ('walk', dict(context='hold', walk=True)),
    ('typing', dict(context='still', typing=True)),
]


def evaluate(det, rng, user, profile, n_pairs=12, fp_seconds=60, settings=None):
    settings = settings or {}
    res = {}
    for name, kw, scale in RECALL_CASES:
        hit = extra = 0
        for _ in range(n_pairs):
            t0 = LEAD + rng.uniform(1.2, 2.2)
            times = gen.pair_times(rng, t0)
            ts, acc, gyr = gen.make(rng, 4.5 + LEAD, user=user, taps=times, tap_scale=scale, **kw)
            d = [(x - ts[0]) / 1e9 for x in det.run(profile, ts, acc, gyr, **settings)]
            ok = [x for x in d if times[0] <= x <= times[1] + 0.9]
            hit += 1 if ok else 0
            extra += len(d) - (1 if ok else 0)
        res['R ' + name] = hit / n_pairs
        res['X ' + name] = extra
    for name, kw in FP_CASES:
        ts, acc, gyr = gen.make(rng, fp_seconds + LEAD, **kw)
        res['F ' + name] = len(det.run(profile, ts, acc, gyr, **settings)) * 60.0 / fp_seconds
    # single taps every 2 s, triple taps every 3 s: neither is a double pinch
    singles = [LEAD + 1 + 2 * k for k in range(int(fp_seconds / 2) - 1)]
    ts, acc, gyr = gen.make(rng, fp_seconds + LEAD, 'still', user, singles)
    res['F singles'] = len(det.run(profile, ts, acc, gyr, **settings)) * 60.0 / fp_seconds
    triples = []
    for k in range(int(fp_seconds / 3) - 1):
        b = LEAD + 1 + 3 * k
        triples += [b, b + 0.25, b + 0.5]
    ts, acc, gyr = gen.make(rng, fp_seconds + LEAD, 'still', user, triples)
    res['F triples'] = len(det.run(profile, ts, acc, gyr, **settings)) * 60.0 / fp_seconds
    return res


def users(rng, n, strength=1.0):
    out = []
    for _ in range(n):
        amp_a = strength * float(np.exp(rng.uniform(np.log(0.5), np.log(1.4))))
        amp_g = strength * float(np.exp(rng.uniform(np.log(0.06), np.log(0.3))))
        lo = rng.uniform(10, 35)
        f_a = (lo, lo * rng.uniform(1.5, 2.5))
        glo = rng.uniform(6, 14)
        f_g = (glo, glo * rng.uniform(1.4, 2.0))
        tendon = rng.uniform(0.1, 0.6)
        out.append(gen.User(rng, amp_a, amp_g, f_a, f_g, tendon=tendon))
    return out


def benchmark(det, seed=7, n_users=16, cal_scale=1.0, verbose=False, settings=None, strength=1.0):
    rng = np.random.default_rng(seed)
    rows = []
    failed = {}
    for u in users(rng, n_users, strength):
        s = session(rng, u, cal_scale)
        profile, reason = det.calibrate(s)
        if profile is None:
            failed[reason] = failed.get(reason, 0) + 1
            if verbose:
                print(f'  user a={u.amp_a:.2f} g={u.amp_g:.2f} f={u.f_a[0]:.0f}-{u.f_a[1]:.0f}: calibration failed ({reason})')
            continue
        r = evaluate(det, rng, u, profile, settings=settings)
        rows.append(r)
        if verbose:
            print(f'  user a={u.amp_a:.2f} g={u.amp_g:.2f} f={u.f_a[0]:.0f}-{u.f_a[1]:.0f}: '
                  + ' '.join(f'{k[2:]}={v:.2f}' for k, v in r.items() if k.startswith('R ')))
    return rows, failed


def summarize(name, rows, failed, n_users):
    print(f'== {name}: calibrated {len(rows)}/{n_users} users; failures {failed}')
    if not rows:
        return
    keys = list(rows[0].keys())
    for prefix, title in (('R ', 'recall'), ('F ', 'false triggers / min'), ('X ', 'extra detections near pairs')):
        print(f'  {title}:')
        for k in keys:
            if k.startswith(prefix):
                v = [r[k] for r in rows]
                print(f'    {k[2:]:<14} mean {np.mean(v):6.2f}   min {np.min(v):5.2f}   max {np.max(v):6.2f}')


def table(results):
    """results: {label: (rows, failed, n)} -> one compact comparison table."""
    labels = list(results)
    keys = []
    for rows, _, _ in results.values():
        if rows:
            keys = list(rows[0].keys())
            break
    print(f'{"":<22}' + ''.join(f'{l:>16}' for l in labels))
    print(f'{"calibrated":<22}' + ''.join(f'{len(results[l][0]):>13}/{results[l][2]:<2}' for l in labels))
    for k in keys:
        if k.startswith('X '):
            continue
        row = f'{("recall " if k[0]=="R" else "false/min ") + k[2:]:<22}'
        for l in labels:
            rows = results[l][0]
            row += f'{np.mean([r[k] for r in rows]):>16.2f}' if rows else f'{"-":>16}'
        print(row)
    row = f'{"extra near pairs":<22}'
    for l in labels:
        rows = results[l][0]
        row += f'{np.sum([v for r in rows for kk, v in r.items() if kk.startswith("X ")]):>16.0f}' if rows else f'{"-":>16}'
    print(row)


if __name__ == '__main__':
    import importlib
    names = [a for a in sys.argv[1:] if not a.isdigit() and not a.startswith('-')] or ['v1det']
    nums = [int(a) for a in sys.argv[1:] if a.isdigit()]
    n = nums[0] if nums else 10
    for strength, label in ((0.6, 'weak pinches'), (1.0, 'medium pinches'), (2.0, 'firm pinches')):
        results = {}
        for name in names:
            det = importlib.import_module(name.split(':')[0])
            if ':' in name:
                det = getattr(det, name.split(':')[1])
            rows, failed = benchmark(det, n_users=n, strength=strength, verbose='-v' in sys.argv)
            results[name] = (rows, failed, n)
        print(f'=== {label} (x{strength}) ===')
        table(results)
        for name in names:
            if results[name][1]:
                print(f'   {name} calibration failures: {results[name][1]}')
