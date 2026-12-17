// Reminder rules and their occurrences. A rule is matched day by day, so any
// calendar (Gregorian, Hijri, Javanese, Balinese, special days) can drive it.
import { mod, weekday, jdnToGregorian, daysInGregorianMonth, isoToJdn, jdnToIso } from './jdn.js';
import { jdnToHijri } from './hijri.js';
import { pasaranIndex, pawukonDay, jdnToJawa, PASARAN, BULAN_JAWA } from './javanese.js';
import { HIJRI_MONTHS } from './hijri.js';
import { WUKU_BALI } from './balinese.js';
import { describeDay, SPECIAL_KEYS } from './day.js';
import { DAYS_ID, GREGORIAN_MONTHS } from './jdn.js';

export const RULE_TYPES = {
  once: 'Once',
  daily: 'Every N days',
  weekly: 'Weekly (choose days)',
  monthly: 'Monthly (Gregorian date)',
  yearly: 'Yearly (Gregorian date)',
  pasaran: 'Every pasaran (5 days)',
  weton: 'Every weton (35 days)',
  wuku: 'Every wuku day (210 days)',
  jawaMonthly: 'Monthly (Javanese date)',
  jawaYearly: 'Yearly (Javanese date)',
  hijriMonthly: 'Monthly (Hijri date)',
  hijriYearly: 'Yearly (Hijri date)',
  special: 'Every special day',
};

function matchesBase(rule, j, start, settings) {
  const r = rule;
  switch (r.type) {
    case 'once': return j === start;
    case 'daily': return mod(j - start, Math.max(1, r.interval | 0 || 1)) === 0;
    case 'weekly': {
      const weeks = Math.floor((j - weekday(j) - (start - weekday(start))) / 7);
      return (r.weekdays || []).includes(weekday(j)) && mod(weeks, Math.max(1, r.interval | 0 || 1)) === 0;
    }
    case 'monthly': {
      const g = jdnToGregorian(j);
      const last = daysInGregorianMonth(g.year, g.month);
      return g.day === Math.min(r.day, last); // 31st becomes the last day of short months
    }
    case 'yearly': {
      const g = jdnToGregorian(j);
      if (r.month === 2 && r.day === 29) return g.month === 2 && g.day === daysInGregorianMonth(g.year, 2);
      return g.month === r.month && g.day === r.day;
    }
    case 'pasaran': return pasaranIndex(j) === r.pasaran;
    case 'weton': return pasaranIndex(j) === r.pasaran && weekday(j) === r.weekday;
    case 'wuku': return Math.floor(pawukonDay(j) / 7) === r.wuku && weekday(j) === r.weekday;
    case 'jawaMonthly': case 'jawaYearly': {
      const d = jdnToJawa(j, settings.kurup);
      const day = Math.min(r.day, d.monthLength);
      return d.day === day && (r.type === 'jawaMonthly' || d.month === r.month);
    }
    case 'hijriMonthly': case 'hijriYearly': {
      const d = jdnToHijri(j, settings.hijriOffset);
      const day = Math.min(r.day, d.monthLength);
      return d.day === day && (r.type === 'hijriMonthly' || d.month === r.month);
    }
    case 'special': {
      const e = describeDay(j, settings).events.find((x) => x.key === r.key);
      return !!e && (!r.firstDayOnly || e.first !== false);
    }
    default: return false;
  }
}

// Occurrence JDNs of a reminder within [from, to] (inclusive).
export function occurrences(reminder, from, to, settings = {}) {
  const start = isoToJdn(reminder.start);
  const until = reminder.until ? isoToJdn(reminder.until) : Infinity;
  const count = reminder.count > 0 ? reminder.count : Infinity;
  const out = [];
  let n = 0;
  const begin = count === Infinity ? Math.max(start, from) : start;
  const end = Math.min(to, until);
  for (let j = begin; j <= end; j++) {
    if (!matchesBase(reminder.rule, j, start, settings)) continue;
    n++;
    if (n > count) break;
    if (j >= from) out.push(j);
    if (reminder.rule.type === 'once') break;
  }
  return out;
}

export function nextOccurrences(reminder, fromJdn, n = 5, settings = {}, horizonDays = 3 * 366) {
  return occurrences(reminder, fromJdn, fromJdn + horizonDays, settings).slice(0, n);
}

export function describeRule(rule) {
  switch (rule.type) {
    case 'once': return 'Once';
    case 'daily': return rule.interval > 1 ? `Every ${rule.interval} days` : 'Every day';
    case 'weekly': return `${rule.interval > 1 ? `Every ${rule.interval} weeks` : 'Weekly'} on ${(rule.weekdays || []).map((d) => DAYS_ID[d]).join(', ')}`;
    case 'monthly': return `Monthly on day ${rule.day}`;
    case 'yearly': return `Yearly on ${rule.day} ${GREGORIAN_MONTHS[rule.month - 1]}`;
    case 'pasaran': return `Every ${PASARAN[rule.pasaran]}`;
    case 'weton': return `Every weton ${DAYS_ID[rule.weekday]} ${PASARAN[rule.pasaran]}`;
    case 'wuku': return `Every ${DAYS_ID[rule.weekday]} of wuku ${WUKU_BALI[rule.wuku]}`;
    case 'jawaMonthly': return `Monthly on Javanese day ${rule.day}`;
    case 'jawaYearly': return `Yearly on ${rule.day} ${BULAN_JAWA[rule.month - 1]}`;
    case 'hijriMonthly': return `Monthly on Hijri day ${rule.day}`;
    case 'hijriYearly': return `Yearly on ${rule.day} ${HIJRI_MONTHS[rule.month - 1]}`;
    case 'special': {
      const k = SPECIAL_KEYS.find((x) => x[0] === rule.key);
      return `Every ${k ? k[1] : rule.key}${rule.firstDayOnly ? ' (first day)' : ''}`;
    }
    default: return rule.type;
  }
}

// --- iCalendar export -------------------------------------------------------
// Fixed-period rules become an RRULE; lunar and special-day rules are expanded
// into separate events because RRULE cannot express Hijri/Javanese/Balinese dates.
const icsEsc = (s) => String(s || '').replace(/[\\;,]/g, (c) => `\\${c}`).replace(/\r?\n/g, '\\n');
const icsDate = (j, time) => `${jdnToIso(j).replace(/-/g, '')}T${(time || '08:00').replace(':', '')}00`;
const BYDAY = ['SU', 'MO', 'TU', 'WE', 'TH', 'FR', 'SA'];

function rrule(reminder, firstJ) {
  const r = reminder.rule;
  const tail = (reminder.count > 0 ? `;COUNT=${reminder.count}` : '')
    + (reminder.until ? `;UNTIL=${reminder.until.replace(/-/g, '')}T235959` : '');
  switch (r.type) {
    case 'daily': return `FREQ=DAILY;INTERVAL=${Math.max(1, r.interval | 0)}${tail}`;
    case 'weekly': return `FREQ=WEEKLY;INTERVAL=${Math.max(1, r.interval | 0)};BYDAY=${r.weekdays.map((d) => BYDAY[d]).join(',')}${tail}`;
    case 'monthly': return r.day <= 28 ? `FREQ=MONTHLY;BYMONTHDAY=${r.day}${tail}` : null;
    case 'yearly': return r.month === 2 && r.day === 29 ? null : `FREQ=YEARLY;BYMONTH=${r.month};BYMONTHDAY=${r.day}${tail}`;
    case 'pasaran': return `FREQ=DAILY;INTERVAL=5${tail}`;
    case 'weton': return `FREQ=DAILY;INTERVAL=35${tail}`;
    case 'wuku': return `FREQ=DAILY;INTERVAL=210${tail}`;
    default: return null;
  }
}

function vevent(reminder, j, uid, rr) {
  const lines = [
    'BEGIN:VEVENT',
    `UID:${uid}@titimangsa`,
    `DTSTAMP:${new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+/, '')}`,
    `DTSTART:${icsDate(j, reminder.time)}`,
    'DURATION:PT30M',
    `SUMMARY:${icsEsc(reminder.title)}`,
    `DESCRIPTION:${icsEsc([reminder.notes, describeRule(reminder.rule)].filter(Boolean).join('\n'))}`,
  ];
  if (rr) lines.push(`RRULE:${rr}`);
  lines.push('BEGIN:VALARM', 'ACTION:DISPLAY', `DESCRIPTION:${icsEsc(reminder.title)}`,
    `TRIGGER:-PT${Math.max(0, reminder.lead | 0)}M`, 'END:VALARM', 'END:VEVENT');
  return lines;
}

export function toIcs(reminders, fromJdn, settings = {}, expandYears = 3) {
  const lines = ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Titimangsa//Reminders//EN', 'CALSCALE:GREGORIAN'];
  for (const rem of reminders) {
    const start = isoToJdn(rem.start);
    const first = occurrences(rem, start, start + 400, settings)[0];
    const rr = first !== undefined && rem.rule.type !== 'once' ? rrule(rem, first) : null;
    if (first !== undefined && (rr || rem.rule.type === 'once')) {
      lines.push(...vevent(rem, first, rem.id, rr));
      continue;
    }
    const occ = occurrences(rem, Math.max(start, fromJdn), fromJdn + Math.round(expandYears * 365.25), settings);
    occ.forEach((j, i) => lines.push(...vevent(rem, j, `${rem.id}-${i}`, null)));
  }
  lines.push('END:VCALENDAR');
  // RFC 5545 line folding at 75 octets (approximated by characters)
  return lines.flatMap((l) => {
    const parts = [];
    for (let i = 0; i < l.length; i += 74) parts.push((i ? ' ' : '') + l.slice(i, i + 74));
    return parts;
  }).join('\r\n') + '\r\n';
}
