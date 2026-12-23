"""Adapter: the shipping detector behind the benchmark interface."""
import v1


def calibrate(session):
    rest = v1.features(*session['rest'])
    trials = [v1.features(*t) for t in session['trials']]
    movement = v1.features(*session['movement'])
    return v1.fit(rest, trials, movement)


def run(profile, ts, acc, gyr, **settings):
    return v1.detections(profile, v1.features(ts, acc, gyr), **settings)
