// Astronomical new / full moon instants (Meeus, Astronomical Algorithms, ch. 49).
// Accuracy is a few minutes, which is ample for deciding the calendar date.
import { mod } from './jdn.js';

const rad = Math.PI / 180;

// phase: 0 = new moon, 0.5 = full moon. Returns Julian Ephemeris Day (TT).
function phaseJde(k) {
  const T = k / 1236.85;
  let jde = 2451550.09766 + 29.530588861 * k + 0.00015437 * T * T
    - 0.00000015 * T ** 3 + 0.00000000073 * T ** 4;
  const E = 1 - 0.002516 * T - 0.0000074 * T * T;
  const M = (2.5534 + 29.1053567 * k - 0.0000014 * T * T) * rad;
  const Mp = (201.5643 + 385.81693528 * k + 0.0107582 * T * T + 0.00001238 * T ** 3) * rad;
  const F = (160.7108 + 390.67050284 * k - 0.0016118 * T * T - 0.00000227 * T ** 3) * rad;
  const O = (124.7746 - 1.56375588 * k + 0.0020672 * T * T) * rad;
  const s = Math.sin;
  const full = mod(k, 1) !== 0;
  const c = full
    ? [-0.40614, 0.17302, 0.01614, 0.01043, 0.00734, -0.00515, 0.00209]
    : [-0.4072, 0.17241, 0.01608, 0.01039, 0.00739, -0.00514, 0.00208];
  jde += c[0] * s(Mp) + c[1] * E * s(M) + c[2] * s(2 * Mp) + c[3] * s(2 * F)
    + c[4] * E * s(Mp - M) + c[5] * E * s(Mp + M) + c[6] * E * E * s(2 * M)
    - 0.00111 * s(Mp - 2 * F) - 0.00057 * s(Mp + 2 * F) + 0.00056 * E * s(2 * Mp + M)
    - 0.00042 * s(3 * Mp) + 0.00042 * E * s(M + 2 * F) + 0.00038 * E * s(M - 2 * F)
    - 0.00024 * E * s(2 * Mp - M) - 0.00017 * s(O) - 0.00007 * s(Mp + 2 * M)
    + 0.00004 * s(2 * Mp - 2 * F) + 0.00004 * s(3 * M) + 0.00003 * s(Mp + M - 2 * F)
    + 0.00003 * s(2 * Mp + 2 * F) - 0.00003 * s(Mp + M + 2 * F) + 0.00003 * s(Mp - M + 2 * F)
    - 0.00002 * s(Mp - M - 2 * F) - 0.00002 * s(3 * Mp + M) + 0.00002 * s(4 * Mp);
  return jde;
}

const DELTA_T_DAYS = 69 / 86400; // TT - UT, ~69 s around 2000-2030

// Local calendar JDN of a phase instant for a UTC offset in hours.
function phaseLocalJdn(k, utcOffset) {
  const jdUt = phaseJde(k) - DELTA_T_DAYS;
  return { jdn: Math.floor(jdUt + 0.5 + utcOffset / 24), jdUt };
}

// All new (type 'new') and full (type 'full') moons whose local date is in [j0, j1].
export function moonPhasesBetween(j0, j1, utcOffset = 7) {
  const out = [];
  const k0 = Math.floor((j0 - 2451550.1) / 29.530588861) - 1;
  const k1 = Math.ceil((j1 - 2451550.1) / 29.530588861) + 1;
  for (let k = k0; k <= k1; k++) {
    for (const f of [0, 0.5]) {
      const { jdn, jdUt } = phaseLocalJdn(k + f, utcOffset);
      if (jdn >= j0 && jdn <= j1) out.push({ jdn, jdUt, type: f ? 'full' : 'new' });
    }
  }
  return out.sort((a, b) => a.jdUt - b.jdUt);
}

// Local clock time (HH:MM) of a UT Julian date at a UTC offset.
export function jdUtToLocalTime(jdUt, utcOffset = 7) {
  const frac = mod(jdUt + 0.5 + utcOffset / 24, 1);
  const mins = Math.round(frac * 1440) % 1440;
  return `${String(Math.floor(mins / 60)).padStart(2, '0')}:${String(mins % 60).padStart(2, '0')}`;
}
