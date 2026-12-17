// Javanese calendar: pasaran, weton/neptu, wuku (pawukon) and the Sultan Agung
// lunar calendar (Anno Javanico) with its 8-year windu and 120-year kurup.
import { mod, weekday, gregorianToJdn } from './jdn.js';

export const PASARAN = ['Legi', 'Pahing', 'Pon', 'Wage', 'Kliwon'];
export const NEPTU_PASARAN = [5, 9, 7, 4, 8];
export const DINA_JAWA = ['Ahad', 'Senen', 'Selasa', 'Rebo', 'Kemis', 'Jemuwah', 'Setu'];
export const NEPTU_DINA = [5, 4, 3, 7, 8, 6, 9]; // Minggu..Sabtu

export const WUKU_JAWA = ['Sinta', 'Landep', 'Wukir', 'Kurantil', 'Tolu', 'Gumbreg', 'Warigalit',
  'Warigagung', 'Julungwangi', 'Sungsang', 'Galungan', 'Kuningan', 'Langkir', 'Mandasiya',
  'Julungpujut', 'Pahang', 'Kuruwelut', 'Marakeh', 'Tambir', 'Medangkungan', 'Maktal', 'Wuye',
  'Manahil', 'Prangbakat', 'Bala', 'Wugu', 'Wayang', 'Kulawu', 'Dukut', 'Watugunung'];

export const BULAN_JAWA = ['Sura', 'Sapar', 'Mulud', 'Bakda Mulud', 'Jumadil Awal', 'Jumadil Akhir',
  'Rejeb', 'Ruwah', 'Pasa', 'Sawal', 'Sela', 'Besar'];
export const TAHUN_WINDU = ['Alip', 'Ehe', 'Jimawal', 'Je', 'Dal', 'Be', 'Wawu', 'Jimakir'];
const YEAR_LEN = [354, 355, 354, 354, 355, 354, 354, 355]; // Ehe, Dal, Jimakir are wastu (355)
const WINDU_DAYS = 2835;
const KURUP_DAYS = 15 * WINDU_DAYS - 1; // 120 years minus the dropped day

// Reference: JDN 2431685 (17 Aug 1945) is Legi.
export const pasaranIndex = (j) => mod(j, 5);

// Pawukon day 0 = Minggu (Redite) Pahing, wuku Sinta. 9 Feb 2025 is such a day.
export const PAWUKON_EPOCH = gregorianToJdn(2025, 2, 9);
export const pawukonDay = (j) => mod(j - PAWUKON_EPOCH, 210);

export function weton(j) {
  const w = weekday(j);
  const p = pasaranIndex(j);
  return {
    weekday: w,
    pasaran: p,
    pasaranName: PASARAN[p],
    dina: DINA_JAWA[w],
    neptuDina: NEPTU_DINA[w],
    neptuPasaran: NEPTU_PASARAN[p],
    neptu: NEPTU_DINA[w] + NEPTU_PASARAN[p],
  };
}

export function wukuJawa(j) {
  const d = pawukonDay(j);
  const i = Math.floor(d / 7);
  return { index: i, name: WUKU_JAWA[i], dayOfWuku: d % 7 };
}

// Kurup: 1 Sura of year Alip falls on a fixed weekday+pasaran for 120 years.
const ASAPON_YEAR = 1867;
const ASAPON_JDN = gregorianToJdn(1936, 3, 24); // 1 Sura Alip 1867, Selasa Pon
const KURUP_NAMES = { '-1': 'Aboge (Alip Rebo Wage)', 0: 'Asapon (Alip Selasa Pon)', 1: 'Anenhing (Alip Senen Pahing)' };

function kurupFor(year, mode) {
  let k = Math.floor((year - ASAPON_YEAR) / 120);
  if (mode === 'aboge' && k >= -1) k = -1; // Aboge communities never dropped the 1867 day
  return k;
}

export function suraStart(year, mode = 'asapon') {
  const k = kurupFor(year, mode);
  const yy = year - ASAPON_YEAR - 120 * k;
  const w = Math.floor(yy / 8);
  const r = mod(yy, 8);
  let days = w * WINDU_DAYS;
  for (let i = 0; i < r; i++) days += YEAR_LEN[i];
  return ASAPON_JDN + k * KURUP_DAYS + days;
}

function monthStarts(year, mode) {
  const start = suraStart(year, mode);
  const yearLen = suraStart(year + 1, mode) - start;
  const lens = [30, 29, 30, 29, 30, 29, 30, 29, 30, 29, 30, yearLen - 325];
  const starts = [];
  let s = start;
  for (const l of lens) { starts.push(s); s += l; }
  return { starts, lens, yearLen };
}

export function jdnToJawa(j, mode = 'asapon') {
  let year = ASAPON_YEAR + Math.floor((j - ASAPON_JDN) / 354.3671);
  while (suraStart(year, mode) > j) year--;
  while (suraStart(year + 1, mode) <= j) year++;
  const { starts, lens, yearLen } = monthStarts(year, mode);
  let m = 11;
  while (starts[m] > j) m--;
  const k = kurupFor(year, mode);
  return {
    year,
    month: m + 1,
    day: j - starts[m] + 1,
    monthName: BULAN_JAWA[m],
    monthLength: lens[m],
    yearName: TAHUN_WINDU[mod(year - ASAPON_YEAR, 8)],
    yearLength: yearLen,
    kurup: KURUP_NAMES[k] || `Kurup ${k}`,
  };
}

export function jawaToJdn(year, month, day, mode = 'asapon') {
  return monthStarts(year, mode).starts[month - 1] + day - 1;
}
