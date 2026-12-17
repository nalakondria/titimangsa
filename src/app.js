import { gregorianToJdn, jdnToGregorian, weekday, dateToJdn, jdnToIso, isoToJdn, daysInGregorianMonth, GREGORIAN_MONTHS, DAYS_ID } from './core/jdn.js';
import { describeDay, DEFAULT_SETTINGS, SPECIAL_KEYS } from './core/day.js';
import { PASARAN, BULAN_JAWA, WUKU_JAWA } from './core/javanese.js';
import { HIJRI_MONTHS } from './core/hijri.js';
import { WUKU_BALI } from './core/balinese.js';
import { RULE_TYPES, occurrences, nextOccurrences, describeRule, toIcs } from './core/recurrence.js';
import { createStore } from './store.js';

{
  const $ = (id) => document.getElementById(id);
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]);
  const todayJdn = () => dateToJdn(new Date());

  const store = createStore(() => { cache.clear(); renderAll(); });
  const settings = () => ({ ...DEFAULT_SETTINGS, ...store.state.settings });

  const cache = new Map();
  const day = (j) => {
    if (!cache.has(j)) cache.set(j, describeDay(j, settings()));
    return cache.get(j);
  };

  const t0 = jdnToGregorian(todayJdn());
  const ui = { view: 'calendar', y: t0.year, m: t0.month, sel: todayJdn(), evYear: t0.year, editing: null,
    evCats: { holiday: true, islam: true, jawa: true, bali: true, lunar: true, cycles: false, moon: false } };

  // ---------------------------------------------------------------- calendar
  function monthSummary(y, m) {
    const a = day(gregorianToJdn(y, m, 1));
    const b = day(gregorianToJdn(y, m, daysInGregorianMonth(y, m)));
    const span = (x, y2) => (x === y2 ? x : `${x} – ${y2}`);
    return [
      `${span(`${a.jawa.monthName}`, `${b.jawa.monthName}`)} ${a.jawa.year === b.jawa.year ? a.jawa.year : `${a.jawa.year}/${b.jawa.year}`} AJ`,
      `${span(a.hijri.monthName, b.hijri.monthName)} ${a.hijri.year === b.hijri.year ? a.hijri.year : `${a.hijri.year}/${b.hijri.year}`} H`,
      `Sasih ${span(a.bali.sasih.name, b.bali.sasih.name)}`,
    ].join(' · ');
  }

  function remindersInRange(j0, j1) {
    const map = new Map();
    for (const r of store.state.reminders) {
      for (const j of occurrences(r, j0, j1, settings())) {
        if (!map.has(j)) map.set(j, []);
        map.get(j).push(r);
      }
    }
    return map;
  }

  const CELL_TAG_SKIP = new Set(['moon-full', 'moon-new']);

  function renderCalendar() {
    const { y, m } = ui;
    $('month-name').textContent = `${GREGORIAN_MONTHS[m - 1]} ${y}`;
    $('month-sub').textContent = monthSummary(y, m);
    const first = gregorianToJdn(y, m, 1);
    const last = first + daysInGregorianMonth(y, m) - 1;
    const start = first - weekday(first);
    const end = last + (6 - weekday(last));
    const rem = remindersInRange(start, end);
    const today = todayJdn();
    let html = '';
    for (let j = start; j <= end; j++) {
      const d = day(j);
      const ev = d.events.filter((e) => !CELL_TAG_SKIP.has(e.key));
      const red = d.gregorian.weekday === 0 || ev.some((e) => e.cat === 'holiday');
      const cls = ['cell', j < first || j > last ? 'out' : '', red ? 'red' : '', j === today ? 'today' : '', j === ui.sel ? 'sel' : ''].join(' ');
      const jm = d.jawa.day === 1 ? `<b>${d.jawa.day} ${esc(d.jawa.monthName)}</b>` : d.jawa.day;
      const hm = d.hijri.day === 1 ? `<b>${d.hijri.day} ${esc(d.hijri.monthName)}</b>` : d.hijri.day;
      const tags = ev.slice(0, 2).map((e) => `<span class="tag t-${e.cat}">${esc(e.title)}</span>`).join('')
        + (ev.length > 2 ? `<span class="tag t-moon">+${ev.length - 2} more</span>` : '');
      const marks = (d.bali.lunar.purnama ? '<i class="moon full" title="Purnama"></i>' : '')
        + (d.bali.lunar.tilem ? '<i class="moon new" title="Tilem"></i>' : '')
        + (rem.has(j) ? '<i class="rem-dot" title="Reminder"></i>' : '');
      const label = `${d.gregorian.dayName} ${d.jawa.weton.pasaranName}, ${d.gregorian.day} ${d.gregorian.monthName} ${d.gregorian.year}${ev.length ? `, ${ev.map((e) => e.title).join(', ')}` : ''}`;
      html += `<button class="${cls}" data-j="${j}" role="gridcell" aria-label="${esc(label)}" aria-selected="${j === ui.sel}">
        <span class="top-row"><span class="d">${d.gregorian.day}</span><span class="pas">${esc(d.jawa.weton.pasaranName)}</span></span>
        <span class="sub">Jw ${jm} · H ${hm}</span>
        <span class="sub">${esc(d.bali.wuku)}</span>
        <span class="tags">${tags}</span>
        <span class="marks">${marks}</span></button>`;
    }
    $('grid').innerHTML = html;
    renderDetail();
  }

  function renderDetail() {
    const d = day(ui.sel);
    const g = d.gregorian; const jw = d.jawa; const h = d.hijri; const b = d.bali;
    const lunar = b.lunar.ngunaratri
      ? `${b.lunar.previous.phase} ${b.lunar.previous.day} / ${b.lunar.phase} ${b.lunar.day} (ngunaratri)`
      : `${b.lunar.phase} ${b.lunar.day}`;
    const rems = remindersInRange(ui.sel, ui.sel).get(ui.sel) || [];
    const rows = (pairs) => `<dl>${pairs.map(([k, v]) => `<dt>${esc(k)}</dt><dd>${esc(v)}</dd>`).join('')}</dl>`;
    $('detail').innerHTML = `
      <h3>${esc(g.dayName)} ${esc(jw.weton.pasaranName)}</h3>
      <p class="lead">${g.day} ${esc(g.monthName)} ${g.year}</p>
      ${d.events.length ? `<div class="ev">${d.events.map((e) => `<div class="t-${e.cat}">${esc(e.title)}</div>`).join('')}</div>` : ''}
      <h4>Jawa</h4>
      ${rows([
        ['Tanggal', `${jw.day} ${jw.monthName} ${jw.year} AJ`],
        ['Tahun', `${jw.yearName} (${jw.yearLength} hari)`],
        ['Weton', `${jw.weton.dina} ${jw.weton.pasaranName}`],
        ['Neptu', `${jw.weton.neptuDina} + ${jw.weton.neptuPasaran} = ${jw.weton.neptu}`],
        ['Wuku', `${jw.wuku.name} (hari ke-${jw.wuku.dayOfWuku + 1})`],
        ['Kurup', jw.kurup],
      ])}
      <h4>Hijriyah</h4>
      ${rows([['Tanggal', `${h.day} ${h.monthName} ${h.year} H`], ['Bulan', `${h.monthLength} hari (tabular)`]])}
      <h4>Bali</h4>
      ${rows([
        ['Wuku', `${b.wuku} (pawukon hari ke-${b.pawukonDay})`],
        ['Sasih', `${b.sasih.name}, Saka ${b.sasih.saka}`],
        ['Hari bulan', lunar],
        ['Saptawara', b.saptawara],
        ['Pancawara', b.pancawara],
        ['Triwara', b.triwara],
        ['Caturwara', b.caturwara],
        ['Sadwara', b.sadwara],
        ['Astawara', b.astawara],
        ['Sangawara', b.sangawara],
      ])}
      ${b.sasihApprox ? '<p class="warn">Sasih before 2000 used a different pengalantaka; the lunar values above may be off.</p>' : ''}
      <h4>Moon</h4>
      ${d.moon.length ? rows(d.moon.map((x) => [x.type === 'full' ? 'Full moon' : 'New moon', `${x.time} (UTC+${settings().utcOffset})`])) : '<p class="note">No full or new moon on this date.</p>'}
      <h4>Reminders</h4>
      ${rems.length ? `<ul class="rems">${rems.map((r) => `<li>${esc(r.time)} ${esc(r.title)}</li>`).join('')}</ul>` : '<p class="note">None on this day.</p>'}
      <button class="add primary" id="add-here">Add reminder from this day</button>`;
    $('add-here').onclick = () => { location.hash = 'reminders'; openForm(null, ui.sel); };
  }

  // ------------------------------------------------------------ special days
  const CYCLE_KEYS = new Set(['selasa-kliwon', 'jumat-kliwon', 'jumat-legi', 'bali-kajeng-kliwon', 'bali-anggara-kasih', 'bali-buda-cemeng', 'bali-buda-kliwon']);
  const LUNAR_KEYS = new Set(['jawa-purnama', 'jawa-tilem', 'ayyamul-bidh', 'bali-purnama', 'bali-tilem']);
  const EV_CATS = [['holiday', 'National holidays'], ['islam', 'Islamic'], ['jawa', 'Javanese'], ['bali', 'Balinese'],
    ['lunar', 'Purnama & Tilem'], ['cycles', 'Kliwon / Kajeng cycles'], ['moon', 'Astronomical moon']];

  function eventBucket(e) {
    if (e.cat === 'moon') return 'moon';
    if (LUNAR_KEYS.has(e.key)) return 'lunar';
    if (CYCLE_KEYS.has(e.key)) return 'cycles';
    return e.cat;
  }

  function renderEvents() {
    $('ev-year').textContent = ui.evYear;
    $('ev-filter').innerHTML = EV_CATS.map(([k, l]) => `<label><input type="checkbox" id="evc-${k}" data-k="${k}" ${ui.evCats[k] ? 'checked' : ''}>${l}</label>`).join('');
    const y = ui.evYear;
    const months = Array.from({ length: 12 }, () => []);
    for (let j = gregorianToJdn(y, 1, 1), e = gregorianToJdn(y, 12, 31); j <= e; j++) {
      const d = day(j);
      for (const ev of d.events) {
        if (!ui.evCats[eventBucket(ev)] || ev.first === false) continue;
        let title = ev.title;
        if (ev.key === 'jawa-purnama') title = `Purnama Jawa (13–15 ${d.jawa.monthName})`;
        if (ev.key === 'jawa-tilem') title = `Tilem Jawa (last 3 days of ${d.jawa.monthName})`;
        if (ev.key === 'ayyamul-bidh') title = `Ayyamul Bidh (13–15 ${d.hijri.monthName})`;
        months[d.gregorian.month - 1].push({ j, d, title, cat: ev.cat });
      }
    }
    $('ev-list').innerHTML = months.map((list, i) => (list.length ? `<div class="ev-month"><h3>${GREGORIAN_MONTHS[i]}</h3>${list.map((x) => `
      <div class="ev-row" data-j="${x.j}" role="button" tabindex="0"><span class="n">${x.d.gregorian.day}</span>
      <span class="w">${esc(DAYS_ID[x.d.gregorian.weekday])} ${esc(x.d.jawa.weton.pasaranName)}</span>
      <span class="t t-${x.cat}">${esc(x.title)}</span></div>`).join('')}</div>` : '')).join('')
      || '<p class="note">Nothing selected. Turn on a category above.</p>';
  }

  // --------------------------------------------------------------- reminders
  const num = (id, min, max, val) => `<input type="number" id="${id}" min="${min}" max="${max}" value="${val}">`;
  const sel = (id, opts, val) => `<select id="${id}">${opts.map((o, i) => `<option value="${i}" ${+val === i ? 'selected' : ''}>${esc(o)}</option>`).join('')}</select>`;
  const sel1 = (id, opts, val) => `<select id="${id}">${opts.map((o, i) => `<option value="${i + 1}" ${+val === i + 1 ? 'selected' : ''}>${esc(o)}</option>`).join('')}</select>`;

  function paramsHtml(type, r, j) {
    const d = day(j);
    switch (type) {
      case 'daily': return `<label>Every how many days${num('p-interval', 1, 999, r.interval ?? 1)}</label>`;
      case 'weekly': {
        const wd = r.weekdays ?? [d.gregorian.weekday];
        return `<label>Every how many weeks${num('p-interval', 1, 52, r.interval ?? 1)}</label>
          <div class="days">${DAYS_ID.map((n, i) => `<label><input type="checkbox" id="p-wd${i}" ${wd.includes(i) ? 'checked' : ''}>${n}</label>`).join('')}</div>`;
      }
      case 'monthly': return `<label>Day of month${num('p-day', 1, 31, r.day ?? d.gregorian.day)}</label>`;
      case 'yearly': return `<label>Day${num('p-day', 1, 31, r.day ?? d.gregorian.day)}</label><label>Month${sel1('p-month', GREGORIAN_MONTHS, r.month ?? d.gregorian.month)}</label>`;
      case 'pasaran': return `<label>Pasaran${sel('p-pasaran', PASARAN, r.pasaran ?? d.jawa.weton.pasaran)}</label>`;
      case 'weton': return `<label>Day${sel('p-weekday', DAYS_ID, r.weekday ?? d.gregorian.weekday)}</label><label>Pasaran${sel('p-pasaran', PASARAN, r.pasaran ?? d.jawa.weton.pasaran)}</label>`;
      case 'wuku': return `<label>Wuku${sel('p-wuku', WUKU_BALI.map((w, i) => (w === WUKU_JAWA[i] ? w : `${w} / ${WUKU_JAWA[i]}`)), r.wuku ?? d.bali.wukuIndex)}</label><label>Day${sel('p-weekday', DAYS_ID, r.weekday ?? d.gregorian.weekday)}</label>`;
      case 'jawaMonthly': return `<label>Javanese day${num('p-day', 1, 30, r.day ?? d.jawa.day)}</label>`;
      case 'jawaYearly': return `<label>Day${num('p-day', 1, 30, r.day ?? d.jawa.day)}</label><label>Month${sel1('p-month', BULAN_JAWA, r.month ?? d.jawa.month)}</label>`;
      case 'hijriMonthly': return `<label>Hijri day${num('p-day', 1, 30, r.day ?? d.hijri.day)}</label>`;
      case 'hijriYearly': return `<label>Day${num('p-day', 1, 30, r.day ?? d.hijri.day)}</label><label>Month${sel1('p-month', HIJRI_MONTHS, r.month ?? d.hijri.month)}</label>`;
      case 'special': {
        const key = r.key ?? 'bali-purnama';
        return `<label>Special day<select id="p-key">${SPECIAL_KEYS.map(([k, l]) => `<option value="${k}" ${k === key ? 'selected' : ''}>${esc(l)}</option>`).join('')}</select></label>
          <label class="check"><input type="checkbox" id="p-first" ${r.firstDayOnly ? 'checked' : ''}>Only the first day of multi-day ranges</label>`;
      }
      default: return '';
    }
  }

  function readRule() {
    const type = $('f-type').value;
    const v = (id) => +($(id)?.value ?? 0);
    const r = { type };
    if ($('p-interval')) r.interval = Math.max(1, v('p-interval') | 0);
    if (type === 'weekly') r.weekdays = DAYS_ID.map((_, i) => i).filter((i) => $(`p-wd${i}`)?.checked);
    if ($('p-day')) r.day = Math.max(1, v('p-day') | 0);
    if ($('p-month')) r.month = v('p-month');
    if ($('p-pasaran')) r.pasaran = v('p-pasaran');
    if ($('p-weekday')) r.weekday = v('p-weekday');
    if ($('p-wuku')) r.wuku = v('p-wuku');
    if ($('p-key')) { r.key = $('p-key').value; r.firstDayOnly = $('p-first').checked; }
    return r;
  }

  function readForm() {
    const end = $('f-end').value;
    return {
      id: ui.editing?.id || `r${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`,
      title: $('f-title').value.trim() || 'Reminder',
      notes: $('f-notes').value.trim(),
      rule: readRule(),
      start: $('f-start').value || jdnToIso(todayJdn()),
      time: $('f-time').value || '07:00',
      lead: +$('f-lead').value,
      until: end === 'until' && $('f-until').value ? $('f-until').value : null,
      count: end === 'count' ? Math.max(1, +$('f-count').value | 0) : null,
      created: ui.editing?.created || Date.now(),
    };
  }

  function updatePreview() {
    const r = readForm();
    const from = Math.max(todayJdn(), isoToJdn(r.start));
    const occ = nextOccurrences(r, from, 6, settings());
    $('f-preview').innerHTML = occ.length
      ? occ.map((j) => { const d = day(j); return `<li>${esc(d.gregorian.dayName)} ${esc(d.jawa.weton.pasaranName)}, ${d.gregorian.day} ${esc(d.gregorian.monthName)} ${d.gregorian.year} · ${esc(r.time)}</li>`; }).join('')
      : '<li>No dates in the next 3 years. Check the settings above.</li>';
  }

  function syncEnd() {
    $('f-until-l').hidden = $('f-end').value !== 'until';
    $('f-count-l').hidden = $('f-end').value !== 'count';
  }

  function openForm(rem, j = todayJdn()) {
    ui.editing = rem;
    $('rem-form').hidden = false;
    $('rem-form-title').textContent = rem ? 'Edit reminder' : 'New reminder';
    $('f-delete').hidden = !rem;
    $('f-title').value = rem?.title ?? '';
    $('f-notes').value = rem?.notes ?? '';
    $('f-type').value = rem?.rule.type ?? 'weton';
    $('f-start').value = rem?.start ?? jdnToIso(j);
    $('f-time').value = rem?.time ?? '07:00';
    $('f-lead').value = String(rem?.lead ?? 0);
    $('f-end').value = rem?.until ? 'until' : rem?.count ? 'count' : 'never';
    $('f-until').value = rem?.until ?? '';
    $('f-count').value = rem?.count ?? 10;
    $('f-params').innerHTML = paramsHtml($('f-type').value, rem?.rule ?? {}, rem ? isoToJdn(rem.start) : j);
    syncEnd();
    updatePreview();
    $('f-title').focus();
  }

  function closeForm() { ui.editing = null; $('rem-form').hidden = true; }

  function renderReminders() {
    const list = [...store.state.reminders].sort((a, b) => (a.title > b.title ? 1 : -1));
    const today = todayJdn();
    $('rem-list').innerHTML = list.length ? list.map((r) => {
      const nx = nextOccurrences(r, today, 1, settings())[0];
      const d = nx !== undefined ? day(nx) : null;
      return `<div class="rem-item"><h4>${esc(r.title)}</h4>
        <p>${esc(describeRule(r.rule))} · ${esc(r.time)}${r.lead ? ` · ${r.lead} min before` : ''}</p>
        <p class="next">${d ? `Next: ${esc(d.gregorian.dayName)} ${esc(d.jawa.weton.pasaranName)}, ${d.gregorian.day} ${esc(d.gregorian.monthName)} ${d.gregorian.year}` : 'No upcoming date'}</p>
        <div class="acts"><button data-edit="${esc(r.id)}">Edit</button></div></div>`;
    }).join('') : '<div class="rem-empty">No reminders yet. Try one for your weton, every Purnama, or each Kajeng Kliwon.</div>';
    $('rem-status').textContent = store.state.backend === 'claude'
      ? 'Saved to your Claude account; only you can see them.'
      : 'Saved in this browser only. Copy a backup to move them elsewhere.';
  }

  async function download(filename, data, mime) {
    try {
      const dl = await self.claude?.use?.('downloads');
      if (dl) { await dl.save({ filename, data }); return true; }
    } catch (e) { console.warn(e); }
    try {
      const a = document.createElement('a');
      a.href = URL.createObjectURL(new Blob([data], { type: mime }));
      a.download = filename;
      document.body.appendChild(a); a.click(); a.remove();
      setTimeout(() => URL.revokeObjectURL(a.href), 2000);
      return true;
    } catch { return false; }
  }

  async function copy(text, what) {
    try { await navigator.clipboard.writeText(text); toast(`${what} copied`, 'Paste it into a file or your calendar app.'); }
    catch { toast('Copy failed', 'Your browser blocked clipboard access.'); }
  }

  // ----------------------------------------------------------- notifications
  function toast(title, body, ms = 6000) {
    const el = document.createElement('div');
    el.className = 'toast';
    el.innerHTML = `<b>${esc(title)}</b>${esc(body)}<br><button type="button">Dismiss</button>`;
    el.querySelector('button').onclick = () => el.remove();
    $('toasts').appendChild(el);
    if (ms) setTimeout(() => el.remove(), ms);
  }

  function checkDue() {
    const now = new Date();
    const today = todayJdn();
    for (const r of store.state.reminders) {
      for (const j of occurrences(r, today, today + 1, settings())) {
        const { year, month, day: dd } = jdnToGregorian(j);
        const [hh, mm] = (r.time || '07:00').split(':').map(Number);
        const at = new Date(year, month - 1, dd, hh, mm).getTime() - (r.lead || 0) * 60000;
        const key = `${r.id}@${j}`;
        if (now.getTime() >= at && now.getTime() - at < 12 * 3600e3 && !store.state.fired[key]) {
          store.markFired(key);
          const body = `${r.time} · ${describeRule(r.rule)}`;
          try {
            if ('Notification' in self && Notification.permission === 'granted') new Notification(r.title, { body });
          } catch { /* notifications refused by the frame */ }
          toast(r.title, body, 0);
        }
      }
    }
  }

  function renderPrefs() {
    const s = settings();
    $('p-hijri').value = String(s.hijriOffset);
    $('p-kurup').value = s.kurup;
    $('p-tz').value = String(s.utcOffset);
    const perm = 'Notification' in self ? Notification.permission : 'unsupported';
    $('p-notif-status').textContent = { granted: 'Allowed.', denied: 'Blocked by the browser.', default: 'Not yet allowed.', unsupported: 'Not supported here; in-page alerts are used.' }[perm];
    $('p-notif').hidden = perm !== 'default';
    $('p-storage').textContent = store.state.backend === 'claude'
      ? 'Reminders and settings are saved to your Claude account (private to you).'
      : 'Reminders and settings are saved in this browser.';
  }

  // ------------------------------------------------------------------ wiring
  function show(view) {
    ui.view = ['calendar', 'events', 'reminders', 'prefs'].includes(view) ? view : 'calendar';
    for (const v of ['calendar', 'events', 'reminders', 'prefs']) $(`v-${v}`).hidden = v !== ui.view;
    document.querySelectorAll('.tabs a').forEach((a) => { if (a.dataset.view === ui.view) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current'); });
    renderView();
  }

  function renderView() {
    if (ui.view === 'calendar') renderCalendar();
    if (ui.view === 'events') renderEvents();
    if (ui.view === 'reminders') renderReminders();
    if (ui.view === 'prefs') renderPrefs();
  }
  function renderAll() { renderView(); }

  function goMonth(delta) {
    let m = ui.m + delta; let y = ui.y;
    while (m < 1) { m += 12; y--; }
    while (m > 12) { m -= 12; y++; }
    ui.y = y; ui.m = m;
    const g = jdnToGregorian(ui.sel);
    ui.sel = gregorianToJdn(y, m, Math.min(g.day, daysInGregorianMonth(y, m)));
    renderCalendar();
  }

  function selectJdn(j) {
    const g = jdnToGregorian(j);
    ui.sel = j; ui.y = g.year; ui.m = g.month;
  }

  $('prev').onclick = () => goMonth(-1);
  $('next').onclick = () => goMonth(1);
  $('today').onclick = () => { selectJdn(todayJdn()); renderCalendar(); };
  $('jump').onchange = (e) => { if (e.target.value) { selectJdn(isoToJdn(e.target.value)); renderCalendar(); } };
  $('grid').onclick = (e) => {
    const c = e.target.closest('.cell'); if (!c) return;
    const j = +c.dataset.j;
    const g = jdnToGregorian(j);
    if (g.month !== ui.m) selectJdn(j); else ui.sel = j;
    renderCalendar();
    if (matchMedia('(max-width: 960px)').matches) $('detail').scrollIntoView({ block: 'start' });
  };
  $('grid').onkeydown = (e) => {
    const step = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }[e.key];
    if (!step) return;
    e.preventDefault();
    selectJdn(ui.sel + step);
    renderCalendar();
    document.querySelector(`.cell[data-j="${ui.sel}"]`)?.focus();
  };
  document.addEventListener('keydown', (e) => {
    if (ui.view !== 'calendar' || e.target.closest('input,select,textarea,.grid')) return;
    if (e.key === 'PageUp') goMonth(-1);
    if (e.key === 'PageDown') goMonth(1);
  });

  $('ev-prev').onclick = () => { ui.evYear--; renderEvents(); };
  $('ev-next').onclick = () => { ui.evYear++; renderEvents(); };
  $('ev-filter').onchange = (e) => { ui.evCats[e.target.dataset.k] = e.target.checked; renderEvents(); };
  const openEv = (e) => {
    const row = e.target.closest('.ev-row'); if (!row) return;
    selectJdn(+row.dataset.j); location.hash = 'calendar';
  };
  $('ev-list').onclick = openEv;
  $('ev-list').onkeydown = (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); openEv(e); } };

  $('f-type').innerHTML = Object.entries(RULE_TYPES).map(([k, l]) => `<option value="${k}">${esc(l)}</option>`).join('');
  $('f-type').onchange = () => { $('f-params').innerHTML = paramsHtml($('f-type').value, {}, isoToJdn($('f-start').value || jdnToIso(todayJdn()))); updatePreview(); };
  $('f-end').onchange = () => { syncEnd(); updatePreview(); };
  $('rem-form').addEventListener('input', updatePreview);
  $('rem-form').addEventListener('change', updatePreview);
  $('rem-form').onsubmit = async (e) => {
    e.preventDefault();
    const r = readForm();
    if (r.rule.type === 'weekly' && !r.rule.weekdays.length) { toast('Pick a day', 'Choose at least one weekday.'); return; }
    await store.saveReminder(r);
    closeForm();
    toast('Reminder saved', describeRule(r.rule));
  };
  $('f-cancel').onclick = closeForm;
  $('f-delete').onclick = async () => {
    const btn = $('f-delete');
    if (btn.dataset.armed !== '1') { btn.dataset.armed = '1'; btn.textContent = 'Click again to delete'; setTimeout(() => { btn.dataset.armed = ''; btn.textContent = 'Delete'; }, 4000); return; }
    btn.dataset.armed = ''; btn.textContent = 'Delete';
    await store.deleteReminder(ui.editing.id);
    closeForm();
  };
  $('rem-new').onclick = () => openForm(null, ui.sel);
  $('rem-list').onclick = (e) => {
    const id = e.target.closest('[data-edit]')?.dataset.edit;
    const r = store.state.reminders.find((x) => x.id === id);
    if (r) openForm(r);
  };
  const ics = () => toIcs(store.state.reminders, todayJdn(), settings(), 3);
  $('ics-dl').onclick = async () => {
    if (!store.state.reminders.length) { toast('Nothing to export', 'Add a reminder first.'); return; }
    if (!(await download('titimangsa-reminders.ics', ics(), 'text/calendar'))) copy(ics(), 'Calendar file');
  };
  $('ics-copy').onclick = () => copy(ics(), 'Calendar (.ics) text');
  $('json-copy').onclick = () => copy(JSON.stringify({ version: 1, reminders: store.state.reminders, settings: store.state.settings }, null, 2), 'Backup');
  $('json-in').onchange = async (e) => {
    const f = e.target.files?.[0]; if (!f) return;
    try {
      const data = JSON.parse(await f.text());
      const list = (Array.isArray(data) ? data : data.reminders || []).filter((r) => r && r.id && r.rule && r.start);
      await store.importReminders(list);
      toast('Imported', `${list.length} reminder(s).`);
    } catch { toast('Import failed', 'That file is not a Titimangsa backup.'); }
    e.target.value = '';
  };

  $('p-hijri').onchange = (e) => store.saveSettings({ hijriOffset: +e.target.value });
  $('p-kurup').onchange = (e) => store.saveSettings({ kurup: e.target.value });
  $('p-tz').onchange = (e) => store.saveSettings({ utcOffset: +e.target.value });
  $('p-notif').onclick = async () => {
    try { await Notification.requestPermission(); } catch { /* refused */ }
    renderPrefs();
  };

  const route = () => show((location.hash || '#calendar').slice(1));
  addEventListener('hashchange', route);

  // keep place across reloads (new versions reload open pages)
  const hot = self.claude?.hot;
  hot?.snapshot?.(() => ({ y: ui.y, m: ui.m, sel: ui.sel, evYear: ui.evYear, evCats: ui.evCats }));
  const boot = (data = {}) => {
    if (data.sel) Object.assign(ui, { y: data.y, m: data.m, sel: data.sel, evYear: data.evYear ?? ui.evYear, evCats: data.evCats ?? ui.evCats });
    route();
    checkDue();
    setInterval(checkDue, 30000);
    store.connect();
  };
  if (hot?.ready) hot.ready(boot); else boot();
}
