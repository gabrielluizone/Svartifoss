"""Synthetic wrist-IMU streams at 52 Hz for comparing pinch detectors.

A simulation, not a recording: every amplitude and spectrum here is an assumption, kept wide on
purpose so a detector has to work across the range rather than on one guess.
"""
import numpy as np

FS = 52.0
OS = 20                      # internal oversampling, 1040 Hz
FSI = FS * OS
G0 = 9.81


def _band_noise(rng, n, lo, hi, rms, fs=FSI):
    """Gaussian noise limited to [lo, hi] Hz with the given RMS, via FFT masking."""
    if rms <= 0:
        return np.zeros(n)
    spec = np.fft.rfft(rng.standard_normal(n))
    freqs = np.fft.rfftfreq(n, 1 / fs)
    spec[(freqs < lo) | (freqs > hi)] = 0
    out = np.fft.irfft(spec, n)
    sd = out.std()
    return out * (rms / sd) if sd > 0 else out


def _unit(rng):
    v = rng.standard_normal(3)
    return v / np.linalg.norm(v)


class User:
    """How one wrist responds to a thumb-index tap."""

    def __init__(self, rng, amp_a=0.8, amp_g=0.15, f_a=(18, 45), f_g=(8, 22), tau=(0.012, 0.035),
                 tendon=0.3):
        self.rng = rng
        self.amp_a = amp_a          # m/s2, before the sensor's own low-pass
        self.amp_g = amp_g          # rad/s
        self.f_a = f_a
        self.f_g = f_g
        self.tau = tau
        self.tendon = tendon        # slow hump as a fraction of amp_a
        self.dir_a = _unit(rng)     # anatomy: a tap pushes the watch along a consistent line
        self.dir_g = _unit(rng)

    def tap(self, t, t0, scale=1.0):
        """Acceleration (n,3) and rotation (n,3) contribution of one tap at t0."""
        rng = self.rng
        x = t - t0
        on = x >= 0
        xa = np.where(on, x, 0)
        a_amp = self.amp_a * scale * np.exp(rng.normal(0, 0.25))
        g_amp = self.amp_g * scale * np.exp(rng.normal(0, 0.25))
        fa = rng.uniform(*self.f_a)
        fg = rng.uniform(*self.f_g)
        tau_a = rng.uniform(*self.tau)
        tau_g = rng.uniform(*self.tau) * 1.5
        da = self.dir_a + 0.35 * _unit(rng)
        da /= np.linalg.norm(da)
        dg = self.dir_g + 0.35 * _unit(rng)
        dg /= np.linalg.norm(dg)
        wave_a = a_amp * np.exp(-xa / tau_a) * np.sin(2 * np.pi * fa * xa + rng.uniform(0, np.pi))
        # tendon tension: a slower one-sided hump
        hump = self.tendon * a_amp * np.exp(-((xa - 0.04) / 0.035) ** 2)
        wave_g = g_amp * np.exp(-xa / tau_g) * np.sin(2 * np.pi * fg * xa + rng.uniform(0, np.pi))
        acc = np.outer(np.where(on, wave_a + hump, 0), da)
        gyr = np.outer(np.where(on, wave_g, 0), dg)
        return acc, gyr


CONTEXTS = {
    # tilt band (Hz), tilt rms (rad), linear band (Hz), linear rms (m/s2), tremor accel, tremor gyro
    'still': dict(tilt=(0.05, 0.5, 0.008), lin=(0.2, 1.5, 0.03), tremor=(0.015, 0.006)),
    'hold': dict(tilt=(0.2, 1.5, 0.02), lin=(0.3, 2.0, 0.10), tremor=(0.02, 0.008)),
    'drift': dict(tilt=(0.2, 1.5, 0.06), lin=(0.3, 2.0, 0.30), tremor=(0.02, 0.008)),
    'active': dict(tilt=(0.3, 2.0, 0.15), lin=(0.3, 2.5, 0.8), tremor=(0.025, 0.01)),
    'move': dict(tilt=(0.3, 2.5, 0.40), lin=(0.3, 3.0, 2.0), tremor=(0.03, 0.012)),
}


def make(rng, seconds, context='still', user=None, taps=(), walk=False, jerks=0, typing=False,
         tap_scale=1.0, noise_a=0.012, noise_g=0.003):
    """Returns (t_ns, acc[n,3], gyro[n,3]) sampled at 52 Hz. taps: times (s) of single taps."""
    n = int(seconds * FSI)
    t = np.arange(n) / FSI
    c = CONTEXTS[context]
    base = _unit(rng)
    lo, hi, rms = c['tilt']
    theta = np.stack([_band_noise(rng, n, lo, hi, rms) for _ in range(3)], axis=1)
    omega = np.gradient(theta, 1 / FSI, axis=0)
    grav = G0 * (base + np.cross(theta, base))
    lo, hi, rms = c['lin']
    lin = np.stack([_band_noise(rng, n, lo, hi, rms) for _ in range(3)], axis=1)
    ta, tg = c['tremor']
    lin += np.stack([_band_noise(rng, n, 8, 12, ta) for _ in range(3)], axis=1)
    omega += np.stack([_band_noise(rng, n, 8, 12, tg) for _ in range(3)], axis=1)

    if walk:
        step = rng.uniform(0.48, 0.62)
        phase = rng.uniform(0, step)
        vert = _unit(rng)
        bounce = rng.uniform(1.5, 3.0)
        lin += np.outer(bounce * np.sin(2 * np.pi * t / step)
                        + 0.35 * bounce * np.sin(4 * np.pi * t / step), vert)
        sway = _unit(rng)
        omega += np.outer(0.5 * np.sin(np.pi * t / step + 1.0), sway)
        k = 0
        while phase + k * step < seconds:
            t0 = phase + k * step
            x = np.where(t >= t0, t - t0, 0)
            amp = rng.uniform(0.4, 1.2)
            f0 = rng.uniform(8, 14)
            w = amp * np.exp(-x / 0.04) * np.sin(2 * np.pi * f0 * x)
            lin += np.outer(np.where(t >= t0, w, 0), vert + 0.3 * _unit(rng))
            k += 1

    for _ in range(jerks):
        t0 = rng.uniform(0.3, seconds - 0.3)
        width = rng.uniform(0.06, 0.12)
        amp = rng.uniform(1.0, 4.0)
        x = (t - t0) / width
        pulse = np.where((x >= 0) & (x <= 1), np.sin(np.pi * x), 0)
        lin += np.outer(amp * pulse, _unit(rng))
        omega += np.outer(rng.uniform(0.5, 2.0) * pulse, _unit(rng))

    if typing:
        t0 = rng.uniform(0.2, 0.5)
        d = _unit(rng)
        while t0 < seconds - 0.1:
            x = np.where(t >= t0, t - t0, 0)
            amp = rng.uniform(0.1, 0.5)
            f0 = rng.uniform(20, 40)
            w = amp * np.exp(-x / 0.015) * np.sin(2 * np.pi * f0 * x)
            lin += np.outer(np.where(t >= t0, w, 0), d + 0.4 * _unit(rng))
            t0 += rng.exponential(0.22) + 0.08
            if rng.random() < 0.15:
                t0 += rng.uniform(0.5, 1.5)

    if user is not None:
        for t0 in taps:
            a, g = user.tap(t, t0, tap_scale)
            lin += a
            omega += g

    acc = grav + lin
    # sensor: average over each output period (integrate and dump), then decimate
    m = (n // OS) * OS
    acc_s = acc[:m].reshape(-1, OS, 3).mean(axis=1)
    gyr_s = omega[:m].reshape(-1, OS, 3).mean(axis=1)
    acc_s += rng.normal(0, noise_a, acc_s.shape)
    gyr_s += rng.normal(0, noise_g, gyr_s.shape)
    ts = (1_000_000_000 + (np.arange(len(acc_s)) * 1e9 / FS)).astype(np.int64)
    return ts, acc_s, gyr_s


def pair_times(rng, t0, gap=None):
    gap = gap if gap is not None else rng.uniform(0.18, 0.42)
    return (t0, t0 + gap)
