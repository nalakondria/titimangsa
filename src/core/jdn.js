// Julian Day Number helpers. All calendars in this app convert through an
// integer JDN (the day count starting at noon on 1 Jan 4713 BC, Julian).

export const mod = (a, n) => ((a % n) + n) % n;

export function gregorianToJdn(y, m, d) {
  const a = Math.floor((14 - m) / 12);
  const Y = y + 4800 - a;
  const M = m + 12 * a - 3;
  return d + Math.floor((153 * M + 2) / 5) + 365 * Y + Math.floor(Y / 4)
    - Math.floor(Y / 100) + Math.floor(Y / 400) - 32045;
}

export function jdnToGregorian(j) {
  const a = j + 32044;
  const b = Math.floor((4 * a + 3) / 146097);
  const c = a - Math.floor((146097 * b) / 4);
  const d = Math.floor((4 * c + 3) / 1461);
  const e = c - Math.floor((1461 * d) / 4);
  const m = Math.floor((5 * e + 2) / 153);
  return {
    year: 100 * b + d - 4800 + Math.floor(m / 10),
    month: m + 3 - 12 * Math.floor(m / 10),
    day: e - Math.floor((153 * m + 2) / 5) + 1,
  };
}

// 0 = Sunday ... 6 = Saturday
export const weekday = (j) => mod(j + 1, 7);

export const dateToJdn = (dt) => gregorianToJdn(dt.getFullYear(), dt.getMonth() + 1, dt.getDate());

export function jdnToIso(j) {
  const { year, month, day } = jdnToGregorian(j);
  return `${String(year).padStart(4, '0')}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function isoToJdn(s) {
  const [y, m, d] = s.split('-').map(Number);
  return gregorianToJdn(y, m, d);
}

export const daysInGregorianMonth = (y, m) =>
  gregorianToJdn(m === 12 ? y + 1 : y, m === 12 ? 1 : m + 1, 1) - gregorianToJdn(y, m, 1);

export const GREGORIAN_MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July',
  'August', 'September', 'October', 'November', 'December'];
export const DAYS_ID = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'];
export const DAYS_EN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
