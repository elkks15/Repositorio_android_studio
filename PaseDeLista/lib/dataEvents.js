/** Aviso global: algo cambió en SQLite → las pantallas recargan. */

const listeners = new Set();

export function onDataChange(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function notifyDataChange() {
  for (const fn of [...listeners]) {
    try {
      fn();
    } catch {
      // ignore
    }
  }
}
