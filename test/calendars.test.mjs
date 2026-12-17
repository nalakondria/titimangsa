import test from 'node:test';
import assert from 'node:assert/strict';
import { gregorianToJdn as g, jdnToGregorian, jdnToIso, weekday } from '../src/core/jdn.js';
import { jdnToHijri, hijriToJdn } from '../src/core/hijri.js';
import { weton, wukuJawa, jdnToJawa, jawaToJdn, suraStart } from '../src/core/javanese.js';
import { wewaran, pawukonHolyDays, nyepi, lunarDay, sasih } from '../src/core/balinese.js';
import { describeDay } from '../src/core/day.js';
import { moonPhasesBetween } from '../src/core/moon.js';

test('gregorian <-> JDN round trip', () => {
  assert.equal(g(2000, 1, 1), 2451545);
  for (let j = 2400000; j < 2500000; j += 997) {
    const d = jdnToGregorian(j);
    assert.equal(g(d.year, d.month, d.day), j);
  }
});

test('pasaran and weton references', () => {
  // Proclamation of Independence: Jumat Legi, 17 Aug 1945
  const w = weton(g(1945, 8, 17));
  assert.equal(w.dina, 'Jemuwah');
  assert.equal(w.pasaranName, 'Legi');
  assert.equal(w.neptu, 11);
  // Kamis Pon -> neptu 8 + 7
  assert.equal(weton(g(2026, 12, 17)).neptu, 15);
});

test('wuku and Balinese holy days', () => {
  const galungan = ['2023-01-04', '2023-08-02', '2024-02-28', '2024-09-25', '2025-04-23', '2025-11-19'];
  for (const s of galungan) {
    const [y, m, d] = s.split('-').map(Number);
    const j = g(y, m, d);
    assert.ok(pawukonHolyDays(j).includes('Galungan'), s);
    assert.ok(pawukonHolyDays(j + 10).includes('Kuningan'), `Kuningan after ${s}`);
    assert.equal(wukuJawa(j).name, 'Galungan');
    assert.equal(wewaran(j).wuku, 'Dungulan');
  }
  assert.equal(weekday(g(2025, 2, 9)), 0);
  assert.equal(wewaran(g(2025, 2, 9)).wuku, 'Sinta');
});

test('wewaran cycles fit the 210-day pawukon', () => {
  const j0 = g(2025, 2, 9);
  const day1 = wewaran(j0);
  assert.equal(day1.sangawara, 'Dangu');
  assert.equal(day1.caturwara, 'Sri');
  assert.equal(day1.astawara, 'Sri');
  assert.equal(wewaran(j0 + 70).astawara, 'Kala');
  assert.equal(wewaran(j0 + 72).astawara, 'Kala');
  assert.equal(wewaran(j0 + 73).astawara, 'Uma');
  assert.deepEqual(wewaran(j0 + 210), day1);
});

test('Nyepi 2006-2026 (pengalantaka fit)', () => {
  const known = ['2006-03-30', '2007-03-19', '2008-03-07', '2009-03-26', '2010-03-16', '2011-03-05',
    '2012-03-23', '2013-03-12', '2014-03-31', '2015-03-21', '2016-03-09', '2017-03-28', '2018-03-17',
    '2019-03-07', '2020-03-25', '2021-03-14', '2022-03-03', '2023-03-22', '2024-03-11', '2025-03-29',
    '2026-03-19'];
  for (const s of known) assert.equal(jdnToIso(nyepi(Number(s.slice(0, 4)))), s);
});

test('Balinese lunar day: Tilem before Nyepi, Purnama 15 days later', () => {
  const ny = nyepi(2026);
  assert.ok(lunarDay(ny - 1).tilem);
  assert.equal(lunarDay(ny).phase, 'Penanggal');
  assert.equal(lunarDay(ny).day, 1);
  assert.equal(sasih(ny).name, 'Kadasa');
  assert.equal(sasih(ny - 1).name, 'Kasanga');
  assert.equal(sasih(ny).saka, 1948);
  let p = ny; while (!lunarDay(p).purnama) p++;
  assert.ok(p - ny >= 13 && p - ny <= 15);
});

test('Siwaratri known dates', () => {
  for (const s of ['2023-01-20', '2025-01-27']) {
    const [y, m, d] = s.split('-').map(Number);
    assert.ok(describeDay(g(y, m, d)).events.some((e) => e.key === 'bali-siwaratri'), s);
  }
});

test('Javanese lunar calendar', () => {
  // Kurup Asapon epoch: 1 Sura Alip 1867 = Selasa Pon, 24 Mar 1936
  const e = suraStart(1867);
  assert.equal(jdnToIso(e), '1936-03-24');
  assert.equal(weton(e).dina, 'Selasa');
  assert.equal(weton(e).pasaranName, 'Pon');
  // Aboge: Alip starts on Rebo Wage
  const a = suraStart(1747);
  assert.equal(weton(a).dina, 'Rebo');
  assert.equal(weton(a).pasaranName, 'Wage');
  assert.equal(jdnToJawa(g(2025, 6, 1)).yearName, 'Je'); // 1958, before 1 Sura 1959
  assert.equal(jdnToJawa(g(2025, 7, 1)).yearName, 'Dal'); // 1959 Dal
  const d = jdnToJawa(g(2026, 6, 17));
  assert.deepEqual([d.year, d.month, d.day, d.yearName], [1960, 1, 1, 'Be']);
  assert.equal(suraStart(1960, 'aboge') - suraStart(1960), 1);
  // windu = 2835 days, round trip
  assert.equal(suraStart(1875) - suraStart(1867), 2835);
  for (let j = g(1990, 1, 1); j < g(2030, 1, 1); j += 37) {
    const x = jdnToJawa(j);
    assert.equal(jawaToJdn(x.year, x.month, x.day), j);
  }
});

test('Hijri tabular calendar', () => {
  assert.deepEqual(Object.values(jdnToHijri(g(2026, 6, 17))).slice(0, 3), [1448, 1, 1]);
  assert.equal(jdnToIso(hijriToJdn(1447, 9, 1)), '2026-02-18');
  // offset +1 shifts the Hijri date one day later (Kemenag set 1 Ramadan 1447 on 19 Feb 2026)
  assert.equal(jdnToHijri(g(2026, 2, 19), -1).day, 1);
  for (let j = g(1990, 1, 1); j < g(2030, 1, 1); j += 13) {
    const h = jdnToHijri(j);
    assert.equal(hijriToJdn(h.year, h.month, h.day), j);
  }
});

test('Javanese Purnama (13-15) and Tilem (last 3 days)', () => {
  const start = suraStart(1960);
  const keys = (j) => describeDay(j).events.map((e) => e.key);
  assert.ok(keys(start + 12).includes('jawa-purnama'));
  assert.ok(keys(start + 14).includes('jawa-purnama'));
  assert.ok(!keys(start + 15).includes('jawa-purnama'));
  // Sura has 30 days: days 28, 29, 30 are Tilem
  assert.ok(keys(start + 27).includes('jawa-tilem'));
  assert.ok(keys(start + 29).includes('jawa-tilem'));
  assert.ok(!keys(start + 26).includes('jawa-tilem'));
});

test('astronomical moon phases', () => {
  // New moon 2026-03-19 01:23 UTC -> 08:23 WIB; full moon 2026-03-03 11:38 UTC (total eclipse)
  const p = moonPhasesBetween(g(2026, 3, 1), g(2026, 3, 31), 7);
  const full = p.find((x) => x.type === 'full');
  const nw = p.find((x) => x.type === 'new');
  assert.equal(jdnToIso(full.jdn), '2026-03-03');
  assert.equal(jdnToIso(nw.jdn), '2026-03-19');
});
