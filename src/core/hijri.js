// Tabular (arithmetic) Islamic calendar, 30-year cycle with leap years
// 2,5,7,10,13,16,18,21,24,26,29. Epoch: 1 Muharram 1 AH = 16 July 622 (Julian).
// Indonesia fixes Ramadan / Syawal / Dzulhijjah by rukyat + hisab (MABIMS), so
// the official date can differ by 1 day; `offset` lets the user correct that.

export const HIJRI_MONTHS = ['Muharram', 'Safar', "Rabi'ul Awal", "Rabi'ul Akhir", 'Jumadil Awal',
  'Jumadil Akhir', 'Rajab', "Sya'ban", 'Ramadhan', 'Syawal', "Dzulqa'dah", 'Dzulhijjah'];

const EPOCH = 1948440;

export function hijriToJdn(y, m, d, offset = 0) {
  return d + Math.ceil(29.5 * (m - 1)) + (y - 1) * 354 + Math.floor((3 + 11 * y) / 30) + EPOCH - 1 - offset;
}

export function jdnToHijri(j, offset = 0) {
  const jj = j + offset;
  const year = Math.floor((30 * (jj - EPOCH) + 10646) / 10631);
  const month = Math.min(12, Math.ceil((jj - (29 + hijriToJdn(year, 1, 1))) / 29.5) + 1);
  const day = jj - hijriToJdn(year, month, 1) + 1;
  const monthLength = hijriToJdn(month === 12 ? year + 1 : year, month === 12 ? 1 : month + 1, 1) - hijriToJdn(year, month, 1);
  return { year, month, day, monthName: HIJRI_MONTHS[month - 1], monthLength };
}
