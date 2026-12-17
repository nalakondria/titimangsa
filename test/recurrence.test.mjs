import test from 'node:test';
import assert from 'node:assert/strict';
import { gregorianToJdn as g, jdnToIso, weekday } from '../src/core/jdn.js';
import { occurrences, nextOccurrences, toIcs } from '../src/core/recurrence.js';
import { pasaranIndex } from '../src/core/javanese.js';

const base = { id: 'x', title: 'Test', start: '2026-01-01', time: '08:00', lead: 10 };
const from = g(2026, 1, 1);

test('weton repeats every 35 days', () => {
  const o = nextOccurrences({ ...base, rule: { type: 'weton', weekday: 5, pasaran: 4 } }, from, 4);
  assert.equal(o.length, 4);
  for (const j of o) { assert.equal(weekday(j), 5); assert.equal(pasaranIndex(j), 4); }
  assert.deepEqual([o[1] - o[0], o[2] - o[1]], [35, 35]);
});

test('monthly on the 31st falls back to the last day', () => {
  const o = nextOccurrences({ ...base, rule: { type: 'monthly', day: 31 } }, from, 3).map(jdnToIso);
  assert.deepEqual(o, ['2026-01-31', '2026-02-28', '2026-03-31']);
});

test('weekly with interval and multiple days', () => {
  const o = nextOccurrences({ ...base, rule: { type: 'weekly', weekdays: [1, 4], interval: 2 } }, from, 4).map(jdnToIso);
  // 1 Jan 2026 is a Thursday
  assert.deepEqual(o, ['2026-01-01', '2026-01-12', '2026-01-15', '2026-01-26']);
});

test('count and until limit occurrences', () => {
  const r = { ...base, count: 3, rule: { type: 'daily', interval: 2 } };
  assert.deepEqual(occurrences(r, from, from + 100).map(jdnToIso), ['2026-01-01', '2026-01-03', '2026-01-05']);
  // count is measured from the start, not from the query window
  assert.equal(occurrences(r, from + 3, from + 100).length, 1);
  const u = { ...base, until: '2026-01-04', rule: { type: 'daily', interval: 1 } };
  assert.equal(occurrences(u, from, from + 100).length, 4);
});

test('special day: first day only of Purnama Jawa', () => {
  const all = nextOccurrences({ ...base, rule: { type: 'special', key: 'jawa-purnama' } }, from, 6);
  const first = nextOccurrences({ ...base, rule: { type: 'special', key: 'jawa-purnama', firstDayOnly: true } }, from, 2);
  assert.deepEqual([all[1] - all[0], all[2] - all[1]], [1, 1]);
  assert.equal(first[0], all[0]);
  assert.ok(first[1] - first[0] >= 29);
});

test('hijri yearly reminder lands on 1 Ramadan each year', () => {
  const o = nextOccurrences({ ...base, rule: { type: 'hijriYearly', month: 9, day: 1 } }, from, 2).map(jdnToIso);
  assert.deepEqual(o, ['2026-02-18', '2027-02-08']);
});

test('ICS: RRULE for fixed cycles, expanded events for lunar rules', () => {
  const ics = toIcs([
    { ...base, id: 'a', rule: { type: 'wuku', wuku: 10, weekday: 3 } },
    { ...base, id: 'b', rule: { type: 'special', key: 'bali-purnama' } },
  ], from, {}, 1);
  assert.match(ics, /RRULE:FREQ=DAILY;INTERVAL=210/);
  assert.match(ics, /DTSTART:20260617T080000/); // first Galungan of 2026
  assert.ok((ics.match(/UID:b-/g) || []).length >= 12);
  assert.match(ics, /TRIGGER:-PT10M/);
});
