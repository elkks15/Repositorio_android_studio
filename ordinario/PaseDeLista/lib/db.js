import * as SQLite from 'expo-sqlite';

const DB_NAME = 'pase_de_lista.db';

let dbPromise = null;

export async function getDb() {
  if (!dbPromise) {
    dbPromise = (async () => {
      const db = await SQLite.openDatabaseAsync(DB_NAME);
      await db.execAsync('PRAGMA foreign_keys = ON;');
      await db.execAsync(`
        CREATE TABLE IF NOT EXISTS clases (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          nombre TEXT NOT NULL,
          horario TEXT,
          created_at TEXT DEFAULT (datetime('now'))
        );

        CREATE TABLE IF NOT EXISTS alumnos (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          clase_id INTEGER NOT NULL,
          nombre TEXT NOT NULL,
          matricula TEXT,
          created_at TEXT DEFAULT (datetime('now')),
          FOREIGN KEY (clase_id) REFERENCES clases(id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS sesiones (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          clase_id INTEGER NOT NULL,
          fecha TEXT NOT NULL,
          tema TEXT,
          created_at TEXT DEFAULT (datetime('now')),
          UNIQUE (clase_id, fecha),
          FOREIGN KEY (clase_id) REFERENCES clases(id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS asistencias (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          sesion_id INTEGER NOT NULL,
          alumno_id INTEGER NOT NULL,
          estado TEXT NOT NULL CHECK (estado IN ('presente', 'ausente', 'justificado')),
          created_at TEXT DEFAULT (datetime('now')),
          UNIQUE (sesion_id, alumno_id),
          FOREIGN KEY (sesion_id) REFERENCES sesiones(id) ON DELETE CASCADE,
          FOREIGN KEY (alumno_id) REFERENCES alumnos(id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS anotaciones (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          alumno_id INTEGER NOT NULL,
          tipo TEXT NOT NULL CHECK (tipo IN ('justificante', 'nota', 'otro')),
          nota TEXT NOT NULL,
          fecha_recordatorio TEXT,
          notification_id TEXT,
          created_at TEXT DEFAULT (datetime('now')),
          FOREIGN KEY (alumno_id) REFERENCES alumnos(id) ON DELETE CASCADE
        );
      `);
      return db;
    })();
  }
  return dbPromise;
}

export async function initDb() {
  const db = await getDb();
  const row = await db.getFirstAsync('SELECT COUNT(*) AS n FROM clases');
  return { ok: true, mensaje: `SQLite listo (${row?.n ?? 0} clase(s) guardadas)` };
}

/* ——— Clases ——— */

export async function listarClases() {
  const db = await getDb();
  return db.getAllAsync('SELECT * FROM clases ORDER BY nombre COLLATE NOCASE');
}

export async function crearClase({ nombre, horario }) {
  const db = await getDb();
  const r = await db.runAsync(
    'INSERT INTO clases (nombre, horario) VALUES (?, ?)',
    nombre,
    horario
  );
  return r.lastInsertRowId;
}

export async function actualizarClase(id, { nombre, horario }) {
  const db = await getDb();
  await db.runAsync(
    'UPDATE clases SET nombre = ?, horario = ? WHERE id = ?',
    nombre,
    horario,
    id
  );
}

export async function eliminarClase(id) {
  const db = await getDb();
  await db.runAsync('DELETE FROM clases WHERE id = ?', id);
}

/* ——— Alumnos ——— */

export async function listarAlumnos(claseId) {
  const db = await getDb();
  if (claseId == null || claseId === 'todos') {
    return db.getAllAsync(
      `SELECT a.*, c.nombre AS clase_nombre
       FROM alumnos a
       JOIN clases c ON c.id = a.clase_id
       ORDER BY a.nombre COLLATE NOCASE`
    );
  }
  return db.getAllAsync(
    `SELECT a.*, c.nombre AS clase_nombre
     FROM alumnos a
     JOIN clases c ON c.id = a.clase_id
     WHERE a.clase_id = ?
     ORDER BY a.nombre COLLATE NOCASE`,
    claseId
  );
}

export async function crearAlumno({ clase_id, nombre, matricula }) {
  const db = await getDb();
  const r = await db.runAsync(
    'INSERT INTO alumnos (clase_id, nombre, matricula) VALUES (?, ?, ?)',
    clase_id,
    nombre,
    matricula
  );
  return r.lastInsertRowId;
}

export async function actualizarAlumno(id, { clase_id, nombre, matricula }) {
  const db = await getDb();
  await db.runAsync(
    'UPDATE alumnos SET clase_id = ?, nombre = ?, matricula = ? WHERE id = ?',
    clase_id,
    nombre,
    matricula,
    id
  );
}

export async function eliminarAlumno(id) {
  const db = await getDb();
  await db.runAsync('DELETE FROM alumnos WHERE id = ?', id);
}

export async function obtenerAlumno(id) {
  const db = await getDb();
  return db.getFirstAsync(
    `SELECT a.*, c.nombre AS clase_nombre, c.horario AS clase_horario
     FROM alumnos a
     JOIN clases c ON c.id = a.clase_id
     WHERE a.id = ?`,
    id
  );
}

export async function resumenAsistenciaAlumno(alumnoId) {
  const db = await getDb();
  const rows = await db.getAllAsync(
    `SELECT estado, COUNT(*) AS n
     FROM asistencias
     WHERE alumno_id = ?
     GROUP BY estado`,
    alumnoId
  );
  const base = { presente: 0, ausente: 0, justificado: 0, total: 0 };
  for (const r of rows) {
    base[r.estado] = r.n;
    base.total += r.n;
  }
  return base;
}

export async function listarAsistenciasPorAlumno(alumnoId) {
  const db = await getDb();
  return db.getAllAsync(
    `SELECT asis.id, asis.estado, asis.created_at,
            s.fecha, s.tema, c.nombre AS clase_nombre
     FROM asistencias asis
     JOIN sesiones s ON s.id = asis.sesion_id
     JOIN clases c ON c.id = s.clase_id
     WHERE asis.alumno_id = ?
     ORDER BY s.fecha DESC, asis.id DESC`,
    alumnoId
  );
}

export async function listarAnotacionesPorAlumno(alumnoId) {
  const db = await getDb();
  return db.getAllAsync(
    `SELECT * FROM anotaciones
     WHERE alumno_id = ?
     ORDER BY created_at DESC`,
    alumnoId
  );
}

/* ——— Sesiones / asistencia ——— */

export async function obtenerOCrearSesion({ clase_id, fecha, tema }) {
  const db = await getDb();
  let sesion = await db.getFirstAsync(
    'SELECT * FROM sesiones WHERE clase_id = ? AND fecha = ?',
    clase_id,
    fecha
  );
  if (sesion) {
    if (tema != null && tema !== (sesion.tema || '')) {
      await db.runAsync('UPDATE sesiones SET tema = ? WHERE id = ?', tema, sesion.id);
      sesion = { ...sesion, tema };
    }
    return sesion;
  }
  const r = await db.runAsync(
    'INSERT INTO sesiones (clase_id, fecha, tema) VALUES (?, ?, ?)',
    clase_id,
    fecha,
    tema
  );
  return db.getFirstAsync('SELECT * FROM sesiones WHERE id = ?', r.lastInsertRowId);
}

export async function listarAsistencias(sesionId) {
  const db = await getDb();
  return db.getAllAsync(
    'SELECT id, alumno_id, estado FROM asistencias WHERE sesion_id = ?',
    sesionId
  );
}

export async function upsertAsistencia({ sesion_id, alumno_id, estado }) {
  const db = await getDb();
  await db.runAsync(
    `INSERT INTO asistencias (sesion_id, alumno_id, estado)
     VALUES (?, ?, ?)
     ON CONFLICT(sesion_id, alumno_id) DO UPDATE SET estado = excluded.estado`,
    sesion_id,
    alumno_id,
    estado
  );
  return db.getFirstAsync(
    'SELECT id, estado FROM asistencias WHERE sesion_id = ? AND alumno_id = ?',
    sesion_id,
    alumno_id
  );
}

/* ——— Anotaciones ——— */

export async function listarAnotacionesPorClase(claseId) {
  const db = await getDb();
  if (claseId == null || claseId === 'todos') {
    return db.getAllAsync(
      `SELECT a.*, al.nombre AS alumno_nombre, c.nombre AS clase_nombre
       FROM anotaciones a
       JOIN alumnos al ON al.id = a.alumno_id
       JOIN clases c ON c.id = al.clase_id
       ORDER BY a.created_at DESC`
    );
  }
  return db.getAllAsync(
    `SELECT a.*, al.nombre AS alumno_nombre, c.nombre AS clase_nombre
     FROM anotaciones a
     JOIN alumnos al ON al.id = a.alumno_id
     JOIN clases c ON c.id = al.clase_id
     WHERE al.clase_id = ?
     ORDER BY a.created_at DESC`,
    claseId
  );
}

export async function crearAnotacion({
  alumno_id,
  tipo,
  nota,
  fecha_recordatorio,
  notification_id,
}) {
  const db = await getDb();
  const r = await db.runAsync(
    `INSERT INTO anotaciones (alumno_id, tipo, nota, fecha_recordatorio, notification_id)
     VALUES (?, ?, ?, ?, ?)`,
    alumno_id,
    tipo,
    nota,
    fecha_recordatorio,
    notification_id
  );
  return r.lastInsertRowId;
}

export async function eliminarAnotacion(id) {
  const db = await getDb();
  const row = await db.getFirstAsync(
    'SELECT notification_id FROM anotaciones WHERE id = ?',
    id
  );
  await db.runAsync('DELETE FROM anotaciones WHERE id = ?', id);
  return row?.notification_id ?? null;
}
