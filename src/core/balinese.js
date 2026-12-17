// Balinese calendar: pawukon wewaran, special days, and the lunar sasih
// (penanggal / pangelong, Purnama, Tilem) per pengalantaka Eka Sungsang ke Pahing.
import { mod, weekday, gregorianToJdn } from './jdn.js';
import { pasaranIndex, pawukonDay } from './javanese.js';

export const WUKU_BALI = ['Sinta', 'Landep', 'Ukir', 'Kulantir', 'Tolu', 'Gumbreg', 'Wariga',
  'Warigadean', 'Julungwangi', 'Sungsang', 'Dungulan', 'Kuningan', 'Langkir', 'Medangsia', 'Pujut',
  'Pahang', 'Krulut', 'Merakih', 'Tambir', 'Medangkungan', 'Matal', 'Uye', 'Menail', 'Prangbakat',
  'Bala', 'Ugu', 'Wayang', 'Klawu', 'Dukut', 'Watugunung'];
export const SAPTAWARA = ['Redite', 'Soma', 'Anggara', 'Buda', 'Wraspati', 'Sukra', 'Saniscara'];
export const PANCAWARA = ['Umanis', 'Paing', 'Pon', 'Wage', 'Kliwon'];
export const TRIWARA = ['Pasah', 'Beteng', 'Kajeng'];
export const CATURWARA = ['Sri', 'Laba', 'Jaya', 'Menala'];
export const SADWARA = ['Tungleh', 'Aryang', 'Urukung', 'Paniron', 'Was', 'Maulu'];
export const ASTAWARA = ['Sri', 'Indra', 'Guru', 'Yama', 'Ludra', 'Brahma', 'Kala', 'Uma'];
export const SANGAWARA = ['Dangu', 'Jangur', 'Gigis', 'Nohan', 'Ogan', 'Erangan', 'Urungan', 'Tulus', 'Dadi'];
export const SASIH = ['Kasa', 'Karo', 'Katiga', 'Kapat', 'Kalima', 'Kanem', 'Kapitu', 'Kawolu',
  'Kasanga', 'Kadasa', 'Destha', 'Sadha'];

export function wewaran(j) {
  const d = pawukonDay(j);
  const n = d + 1; // 1-based day of the 210-day cycle
  return {
    pawukonDay: n,
    wuku: WUKU_BALI[Math.floor(d / 7)],
    wukuIndex: Math.floor(d / 7),
    saptawara: SAPTAWARA[weekday(j)],
    pancawara: PANCAWARA[pasaranIndex(j)],
    triwara: TRIWARA[d % 3],
    sadwara: SADWARA[d % 6],
    // Jaya / Kala repeat on days 71-73 and Dangu on days 1-4 so that 4, 8
    // and 9 fit into 210.
    caturwara: CATURWARA[n >= 71 && n <= 73 ? 2 : n < 71 ? (n - 1) % 4 : (n - 3) % 4],
    astawara: ASTAWARA[n >= 71 && n <= 73 ? 6 : n < 71 ? (n - 1) % 8 : (n - 3) % 8],
    sangawara: SANGAWARA[n <= 4 ? 0 : (n - 4) % 9],
  };
}

// Pawukon holy days, keyed on wuku index, saptawara (0=Redite) and pancawara (0=Umanis).
const PAWUKON_DAYS = [
  [0, 0, 1, 'Banyu Pinaruh'],
  [0, 3, 4, 'Pagerwesi'],
  [1, 6, 4, 'Tumpek Landep'],
  [6, 6, 4, 'Tumpek Wariga (Tumpek Bubuh)'],
  [9, 3, 3, 'Sugihan Jawa'],
  [9, 5, 0, 'Sugihan Bali'],
  [10, 0, 1, 'Penyekeban'],
  [10, 1, 2, 'Penyajaan Galungan'],
  [10, 2, 3, 'Penampahan Galungan'],
  [10, 3, 4, 'Galungan'],
  [10, 4, 0, 'Umanis Galungan'],
  [11, 5, 4, 'Penampahan Kuningan'],
  [11, 6, 4, 'Kuningan'],
  [16, 6, 4, 'Tumpek Krulut'],
  [21, 6, 4, 'Tumpek Kandang (Tumpek Uye)'],
  [26, 6, 4, 'Tumpek Wayang'],
  [29, 6, 0, 'Saraswati'],
];

export function pawukonHolyDays(j) {
  const d = pawukonDay(j);
  const wk = Math.floor(d / 7);
  const sw = weekday(j);
  const pw = pasaranIndex(j);
  const out = PAWUKON_DAYS.filter(([w, s, p]) => w === wk && s === sw && p === pw).map((x) => x[3]);
  if (d % 3 === 2 && pw === 4) out.push('Kajeng Kliwon');
  if (sw === 2 && pw === 4) out.push('Anggara Kasih');
  if (sw === 3 && pw === 3) out.push('Buda Cemeng');
  if (sw === 3 && pw === 4 && wk !== 10 && wk !== 0) out.push('Buda Kliwon');
  return out;
}

// --- Sasih -----------------------------------------------------------------
// One lunar month has 30 tithi in ~29.53 days, so every 63 days one day holds
// two tithi (ngunaratri). Phase constants were fitted to the Nyepi dates of
// 2006-2026 (all 21 match) and agree with penanggal 1 falling on Anggara
// Pahing Sungsang, which is what "Eka Sungsang ke Pahing" names. That
// pengalantaka has been in use since about 2000; earlier dates are less certain.
const NG_PHASE = 17;
const TITHI_PHASE = 16;
const tithiEnd = (j) => j + Math.floor((j + NG_PHASE) / 63) + TITHI_PHASE;
export const SASIH_VALID_FROM = gregorianToJdn(2000, 1, 1);

export function lunarDay(j) {
  const e = tithiEnd(j);
  const ngunaratri = e - tithiEnd(j - 1) === 2;
  const t = mod(e, 30);
  const tithis = ngunaratri ? [mod(e - 1, 30), t] : [t];
  const label = (x) => (x < 15 ? { phase: 'Penanggal', day: x + 1 } : { phase: 'Pangelong', day: x - 14 });
  return {
    ...label(t),
    ngunaratri,
    previous: ngunaratri ? label(tithis[0]) : null,
    purnama: tithis.includes(14),
    tilem: tithis.includes(29),
  };
}

const isTilem = (j) => lunarDay(j).tilem;

export function nextTilem(j) { let x = j; while (!isTilem(x)) x++; return x; }
export function prevTilem(j) { let x = j; while (!isTilem(x)) x--; return x; }

// Tilem Kasanga is the first Tilem on or after 2 March; Nyepi is the next day.
// This reproduces every Nyepi from 2006 to 2026.
export const tilemKasanga = (year) => nextTilem(gregorianToJdn(year, 3, 2));
export const nyepi = (year) => tilemKasanga(year) + 1;

export function sasih(j) {
  const year = gregorianYear(j);
  const tk = tilemKasanga(year);
  // A sasih cycle runs from the day after one Tilem Kasanga to the next.
  const start = j > tk ? tk : tilemKasanga(year - 1);
  const end = j > tk ? tilemKasanga(year + 1) : tk;
  const tilems = [];
  for (let x = start; x < end;) { x = nextTilem(x + 1); tilems.push(x); }
  const names = ['Kadasa', 'Destha', 'Sadha'];
  // 13 lunations: one intercalary month. Its exact position (nampih Destha or
  // nampih Sadha) follows rules not modelled here; it is shown after Sadha.
  if (tilems.length === 13) names.push('Sadha (nampih)');
  names.push('Kasa', 'Karo', 'Katiga', 'Kapat', 'Kalima', 'Kanem', 'Kapitu', 'Kawolu', 'Kasanga');
  const i = tilems.findIndex((t) => j <= t);
  return { name: names[i], nampih: tilems.length === 13 && i === 3, saka: (j > tk ? year : year - 1) - 78 };
}

function gregorianYear(j) {
  let y = Math.floor((j - 1721426) / 365.2425) + 1;
  while (gregorianToJdn(y, 1, 1) > j) y--;
  while (gregorianToJdn(y + 1, 1, 1) <= j) y++;
  return y;
}

export function baliDay(j) {
  return { ...wewaran(j), lunar: lunarDay(j), sasih: sasih(j), holyDays: pawukonHolyDays(j) };
}
