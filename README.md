# Titimangsa

A browser calendar that shows Gregorian (Masehi), Hijri, Javanese and Balinese dates side by side, with a recurring-reminder engine. No build step and no dependencies.

## Features

- **Month grid:** Gregorian date, pasaran, Javanese and Hijri day, and wuku on every cell. Sundays and national holidays are red, as on Indonesian printed calendars.
- **Day detail:**
  - Javanese date, year name (windu), weton, neptu, wuku and kurup
  - Hijri date
  - Balinese wuku, sasih, Saka year, penanggal/pangelong, and wewaran (tri-, catur-, panca-, sad-, sapta-, asta- and sangawara)
  - astronomical full/new moon time
- **Special days:**
  - National fixed holidays.
  - Islamic: Tahun Baru Islam, Maulid, Isra Mi'raj, Ramadhan, Idul Fitri, Idul Adha, Ayyamul Bidh and more.
  - Javanese: Satu Sura, Grebeg, Selasa/Jumat Kliwon, Jumat Legi.
  - Balinese: Galungan, Kuningan, Saraswati, Pagerwesi, the six Tumpek, Kajeng Kliwon, Nyepi, Siwaratri, Purnama, Tilem and more.
  - **Purnama Jawa:** days 13–15 of each Javanese month.
  - **Tilem Jawa:** the last 3 days of each Javanese month.
- **Reminders** with these recurrence rules: once, every N days, weekly, monthly, yearly, every pasaran (5 days), weton (35 days), wuku day (210 days), Javanese monthly/yearly, Hijri monthly/yearly, and any special day (optionally only the first day of a 3-day range). Each rule can end never, on a date, or after N times. Each reminder has a lead time.
- **Export:** `.ics` for Google/Apple/Outlook. Fixed cycles become an `RRULE`. Lunar and special-day rules are expanded to 3 years of events, because iCalendar cannot express Hijri, Javanese or Balinese dates. JSON backup and import.
- **Settings:**
  - Hijri correction (±2 days, to match Kemenag sidang isbat)
  - kurup Asapon or Aboge
  - time zone for moon phases (WIB, WITA or WIT)

## Run

```sh
npm start          # serves on http://localhost:8080 (python3 http.server)
npm test           # node --test, no dependencies
```

Any static file server works. ES modules require serving over HTTP, not `file://`.

## How dates are computed

| Item | Method | Verified against |
|---|---|---|
| Pasaran, weton, neptu | JDN mod 5 / 7 | 17 Aug 1945 = Jumat Legi |
| Wuku, wewaran | 210-day pawukon, day 1 = Redite Pahing Sinta | Galungan 2023–2025 (6 dates) |
| Javanese lunar date | Sultan Agung calendar: windu of 2,835 days; Ehe, Dal and Jimakir have 355 days; kurup of 120 years | 1 Sura Alip 1867 = Selasa Pon 24 Mar 1936 (Asapon); Aboge Alip = Rebo Wage |
| Hijri | Tabular, 30-year cycle | 1 Muharram 1448 = 17 Jun 2026 |
| Balinese sasih | Pengalantaka Eka Sungsang ke Pahing, ngunaratri every 63 days | Every Nyepi 2006–2026; Siwaratri 2023 and 2025 |
| Moon phases | Meeus, *Astronomical Algorithms* ch. 49 | 3 Mar 2026 full moon, 19 Mar 2026 new moon |

### Known limits

- **Hijri:** Indonesia sets Ramadhan, Syawal and Dzulhijjah by rukyat and hisab. The official date can be one day off the tabular date; use the correction setting.
- **Balinese ngunaratri:** fitting the Nyepi dates leaves two choices for which day holds the ngunaratri, one day apart. The one closer to astronomical full moons is used, so a ngunaratri day (and rarely a Purnama/Tilem next to it) can be off by one.
- **Siwaratri 2024:** computed as 10 Jan 2024; one recollection says 9 Jan. Unconfirmed.
- **Nampih (13-month Balinese years):** the extra month is shown after Sadha. The official calendar may name or place it differently.
- **Before ~2000:** Balinese lunar values for dates before about 2000 used an older pengalantaka and are flagged as uncertain.
- **Tilem Kasanga:** taken as the first Tilem on or after 2 March. This reproduces 2006–2026 but is a rule fitted to that period.
- **Holidays not included:** Imlek, Waisak, Good Friday, Ascension and cuti bersama.
- **Day boundary:** the Javanese and Hijri days traditionally begin at sunset. This app changes date at midnight.
- **Browser notifications:** these fire only while the page is open. Use the `.ics` export for alerts on your phone.

## Layout

```
index.html
src/styles.css
src/app.js            UI
src/store.js          localStorage (+ per-user db when hosted as a claude.ai artifact)
src/core/jdn.js       Julian Day Number conversions
src/core/javanese.js  pasaran, weton, wuku, Javanese lunar calendar
src/core/hijri.js     tabular Hijri
src/core/balinese.js  wewaran, holy days, sasih, Purnama/Tilem, Nyepi
src/core/moon.js      astronomical new/full moon
src/core/day.js       per-day description and special days
src/core/recurrence.js reminder rules, occurrences, iCalendar export
test/                 node:test suites
```
