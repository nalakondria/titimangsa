// Reminder and settings storage. localStorage always; when the page runs as a
// claude.ai artifact with the `db` capability, each person's reminders are also
// kept in their private db collection so they survive across devices.
const LS_REM = 'titimangsa.reminders.v1';
const LS_SET = 'titimangsa.settings.v1';
const LS_FIRED = 'titimangsa.fired.v1';

const ls = {
  get(k, d) { try { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; } catch { return d; } },
  set(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch { /* storage unavailable */ } },
};

export function createStore(onChange) {
  const state = {
    reminders: ls.get(LS_REM, []),
    settings: ls.get(LS_SET, {}),
    fired: ls.get(LS_FIRED, {}),
    backend: 'browser',
  };
  let db = null;
  let uid = null;

  const persistLocal = () => { ls.set(LS_REM, state.reminders); ls.set(LS_SET, state.settings); };
  const remPath = (id) => `data/users/${uid}/${id}`;
  const setPath = () => `data/users/${uid}/lists/prefs/settings`;

  async function connect() {
    const c = self.claude;
    if (!c?.use) return;
    const timer = new Promise((r) => setTimeout(() => r(null), 10000));
    try {
      const [d, u] = await Promise.race([Promise.all([c.use('db'), c.use('user')]), timer.then(() => [null, null])]);
      if (!d || !u) return;
      const id = await u.id();
      if (!id) return;
      db = d; uid = id;
      const snap = await db.collection(`data/users/${uid}`).get();
      if (snap.metadata?.fromCache) return; // never treat a cached read as authoritative
      const remote = snap.docs.map((x) => x.data()).filter((x) => x && x.rule);
      if (remote.length) {
        state.reminders = remote.map((x) => ({ ...x }));
      } else {
        for (const r of state.reminders) await db.doc(remPath(r.id)).set(r);
      }
      const s = await db.doc(setPath()).get();
      if (s.exists) state.settings = { ...s.data() };
      else if (Object.keys(state.settings).length) await db.doc(setPath()).set(state.settings);
      state.backend = 'claude';
      persistLocal();
      onChange();
    } catch (e) {
      console.warn('db unavailable, using browser storage', e);
      db = null;
    }
  }

  return {
    state,
    connect,
    async saveReminder(r) {
      const i = state.reminders.findIndex((x) => x.id === r.id);
      if (i >= 0) state.reminders[i] = r; else state.reminders.push(r);
      persistLocal(); onChange();
      if (db) await db.doc(remPath(r.id)).set(r).catch((e) => console.warn(e));
    },
    async deleteReminder(id) {
      state.reminders = state.reminders.filter((x) => x.id !== id);
      persistLocal(); onChange();
      if (db) await db.doc(remPath(id)).delete().catch((e) => console.warn(e));
    },
    async importReminders(list) {
      for (const r of list) await this.saveReminder(r);
    },
    async saveSettings(s) {
      state.settings = { ...state.settings, ...s };
      persistLocal(); onChange();
      if (db) await db.doc(setPath()).set(state.settings).catch((e) => console.warn(e));
    },
    markFired(key) {
      state.fired[key] = Date.now();
      // keep the log small: forget entries older than 14 days
      const cut = Date.now() - 14 * 864e5;
      for (const k of Object.keys(state.fired)) if (state.fired[k] < cut) delete state.fired[k];
      ls.set(LS_FIRED, state.fired);
    },
  };
}
