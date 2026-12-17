// Everything known about one day, plus the special days that fall on it.
import { jdnToGregorian, weekday, DAYS_ID, GREGORIAN_MONTHS } from './jdn.js';
import { jdnToHijri } from './hijri.js';
import { weton, wukuJawa, jdnToJawa } from './javanese.js';
import { baliDay, nyepi, tilemKasanga, SASIH_VALID_FROM } from './balinese.js';
import { moonPhasesBetween, jdUtToLocalTime } from './moon.js';

export const DEFAULT_SETTINGS = { hijriOffset: 0, kurup: 'asapon', utcOffset: 7 };

// Categories: holiday (red-letter day in Indonesia), islam, jawa, bali, moon.
const GREG_FIXED = {
  '1-1': 'Tahun Baru Masehi', '5-1': 'Hari Buruh', '6-1': 'Hari Lahir Pancasila',
  '8-17': 'Hari Kemerdekaan RI', '12-25': 'Hari Natal',
};
const HIJRI_DAYS = {
  '1-1': ['Tahun Baru Islam', 'holiday'], '1-10': ['Asyura', 'islam'],
  '3-12': ['Maulid Nabi Muhammad SAW', 'holiday'], '7-27': ["Isra Mi'raj", 'holiday'],
  "8-15": ["Nisfu Sya'ban", 'islam'], '9-1': ['Awal Ramadhan', 'islam'],
  '9-17': ["Nuzulul Qur'an", 'islam'], '10-1': ['Idul Fitri', 'holiday'],
  '10-2': ['Idul Fitri (hari ke-2)', 'holiday'], '12-9': ['Hari Arafah', 'islam'],
  '12-10': ['Idul Adha', 'holiday'],
};
const JAWA_DAYS = {
  '1-1': 'Satu Sura (Tahun Baru Jawa)', '3-12': 'Grebeg Mulud',
  '10-1': 'Grebeg Sawal', '12-10': 'Grebeg Besar',
};

const ev = (key, title, cat, extra = {}) => ({ key, title, cat, ...extra });

export function describeDay(j, settings = DEFAULT_SETTINGS) {
  const s = { ...DEFAULT_SETTINGS, ...settings };
  const g = jdnToGregorian(j);
  const h = jdnToHijri(j, s.hijriOffset);
  const jw = jdnToJawa(j, s.kurup);
  const wt = weton(j);
  const wk = wukuJawa(j);
  const bali = baliDay(j);
  const events = [];

  const gk = `${g.month}-${g.day}`;
  if (GREG_FIXED[gk]) events.push(ev(`greg-${gk}`, GREG_FIXED[gk], 'holiday'));

  const hk = `${h.month}-${h.day}`;
  if (HIJRI_DAYS[hk]) events.push(ev(`hijri-${hk}`, HIJRI_DAYS[hk][0], HIJRI_DAYS[hk][1]));
  if (h.day >= 13 && h.day <= 15) events.push(ev('ayyamul-bidh', `Ayyamul Bidh (${h.day})`, 'islam', { first: h.day === 13 }));

  const jk = `${jw.month}-${jw.day}`;
  if (JAWA_DAYS[jk]) events.push(ev(`jawa-${jk}`, JAWA_DAYS[jk], 'jawa'));
  if (jw.day >= 13 && jw.day <= 15) {
    events.push(ev('jawa-purnama', `Purnama Jawa (${jw.day} ${jw.monthName})`, 'jawa', { first: jw.day === 13 }));
  }
  const fromEnd = jw.monthLength - jw.day; // 0 on the last day
  if (fromEnd <= 2) {
    events.push(ev('jawa-tilem', `Tilem Jawa (${jw.day} ${jw.monthName})`, 'jawa', { first: fromEnd === 2 }));
  }
  if (wt.weekday === 2 && wt.pasaran === 4) events.push(ev('selasa-kliwon', 'Selasa Kliwon', 'jawa'));
  if (wt.weekday === 5 && wt.pasaran === 4) events.push(ev('jumat-kliwon', 'Jumat Kliwon', 'jawa'));
  if (wt.weekday === 5 && wt.pasaran === 0) events.push(ev('jumat-legi', 'Jumat Legi', 'jawa'));

  if (bali.lunar.purnama) events.push(ev('bali-purnama', `Purnama ${bali.sasih.name}`, 'bali'));
  if (bali.lunar.tilem) events.push(ev('bali-tilem', `Tilem ${bali.sasih.name}`, 'bali'));
  if (bali.sasih.name === 'Kapitu' && bali.lunar.phase === 'Pangelong' && bali.lunar.day === 14) {
    events.push(ev('bali-siwaratri', 'Siwaratri', 'bali'));
  }
  const ny = nyepi(g.year);
  if (j === tilemKasanga(g.year)) events.push(ev('bali-pengerupukan', 'Pengerupukan', 'bali'));
  if (j === ny) events.push(ev('bali-nyepi', `Hari Raya Nyepi (Saka ${g.year - 78})`, 'holiday'));
  if (j === ny + 1) events.push(ev('bali-ngembak-geni', 'Ngembak Geni', 'bali'));
  for (const name of bali.holyDays) {
    events.push(ev(`bali-${name.toLowerCase().replace(/[^a-z]+/g, '-')}`, name, 'bali'));
  }

  const moon = moonPhasesBetween(j, j, s.utcOffset).map((m) => ({
    type: m.type, time: jdUtToLocalTime(m.jdUt, s.utcOffset),
  }));
  for (const m of moon) {
    events.push(ev(`moon-${m.type}`, `${m.type === 'full' ? 'Full moon' : 'New moon'} ${m.time}`, 'moon'));
  }

  return {
    jdn: j,
    gregorian: { ...g, weekday: weekday(j), dayName: DAYS_ID[weekday(j)], monthName: GREGORIAN_MONTHS[g.month - 1] },
    hijri: h,
    jawa: { ...jw, weton: wt, wuku: wk },
    bali: { ...bali, sasihApprox: j < SASIH_VALID_FROM },
    moon,
    events,
  };
}

// Special-day keys a reminder can follow ("every Purnama Bali", "every Galungan").
export const SPECIAL_KEYS = [
  ['jawa-purnama', 'Purnama Jawa (days 13-15)', true],
  ['jawa-tilem', 'Tilem Jawa (last 3 days)', true],
  ['ayyamul-bidh', 'Ayyamul Bidh (Hijri 13-15)', true],
  ['bali-purnama', 'Purnama Bali'],
  ['bali-tilem', 'Tilem Bali'],
  ['bali-kajeng-kliwon', 'Kajeng Kliwon'],
  ['bali-anggara-kasih', 'Anggara Kasih'],
  ['bali-buda-cemeng', 'Buda Cemeng'],
  ['bali-buda-kliwon', 'Buda Kliwon'],
  ['bali-galungan', 'Galungan'],
  ['bali-kuningan', 'Kuningan'],
  ['bali-saraswati', 'Saraswati'],
  ['bali-pagerwesi', 'Pagerwesi'],
  ['bali-tumpek-landep', 'Tumpek Landep'],
  ['bali-tumpek-wayang', 'Tumpek Wayang'],
  ['bali-nyepi', 'Nyepi'],
  ['bali-siwaratri', 'Siwaratri'],
  ['selasa-kliwon', 'Selasa Kliwon'],
  ['jumat-kliwon', 'Jumat Kliwon'],
  ['jumat-legi', 'Jumat Legi'],
  ['jawa-1-1', 'Satu Sura'],
  ['hijri-1-1', 'Tahun Baru Islam'],
  ['hijri-9-1', 'Awal Ramadhan'],
  ['hijri-10-1', 'Idul Fitri'],
  ['hijri-12-10', 'Idul Adha'],
  ['hijri-3-12', 'Maulid Nabi'],
  ['hijri-7-27', "Isra Mi'raj"],
  ['moon-full', 'Astronomical full moon'],
  ['moon-new', 'Astronomical new moon'],
];
