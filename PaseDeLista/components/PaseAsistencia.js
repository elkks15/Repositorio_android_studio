import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import {
  listarAlumnos,
  listarAsistencias,
  listarClases,
  obtenerOCrearSesion,
  upsertAsistencia,
} from '../lib/db';
import { notifyDataChange, onDataChange } from '../lib/dataEvents';
import { ClassPicker, SearchBar, coincideBusqueda } from './ui';
import { colors, iniciales, space } from '../lib/theme';

const ESTADOS = [
  { id: 'presente', corto: 'P', largo: 'Presente', color: colors.ok, soft: colors.okSoft },
  { id: 'ausente', corto: 'A', largo: 'Ausente', color: colors.bad, soft: colors.badSoft },
  { id: 'justificado', corto: 'J', largo: 'Justificado', color: colors.warn, soft: colors.warnSoft },
];

function hoyISO() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function formatearFecha(iso) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(iso || '')) return iso || '';
  const [y, m, d] = iso.split('-').map(Number);
  const fecha = new Date(y, m - 1, d);
  return fecha.toLocaleDateString('es-MX', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });
}

export default function PaseAsistencia({ onSesionActivaChange }) {
  const [clases, setClases] = useState([]);
  const [claseId, setClaseId] = useState(null);
  const [fecha, setFecha] = useState(hoyISO());
  const [tema, setTema] = useState('');
  const [sesionId, setSesionId] = useState(null);
  const [filas, setFilas] = useState([]);
  const [abriendo, setAbriendo] = useState(false);
  const [marcandoTodos, setMarcandoTodos] = useState(false);
  const [guardandoId, setGuardandoId] = useState(null);
  const [busqueda, setBusqueda] = useState('');

  const claseActiva = useMemo(
    () => clases.find((c) => c.id === claseId) ?? null,
    [clases, claseId]
  );

  const conteo = useMemo(() => {
    return filas.reduce(
      (acc, f) => {
        if (f.estado) acc[f.estado] += 1;
        else acc.pendiente += 1;
        return acc;
      },
      { presente: 0, ausente: 0, justificado: 0, pendiente: 0 }
    );
  }, [filas]);

  const progreso = filas.length
    ? Math.round(((filas.length - conteo.pendiente) / filas.length) * 100)
    : 0;

  const filasFiltradas = useMemo(
    () =>
      filas.filter(
        (f) =>
          coincideBusqueda(f.alumno.nombre, busqueda) ||
          coincideBusqueda(f.alumno.matricula, busqueda)
      ),
    [filas, busqueda]
  );

  useEffect(() => {
    onSesionActivaChange?.(Boolean(sesionId));
    return () => onSesionActivaChange?.(false);
  }, [sesionId, onSesionActivaChange]);

  const cargarClases = useCallback(async () => {
    try {
      const data = await listarClases();
      setClases(data);
      setClaseId((prev) => {
        if (prev && data.some((c) => c.id === prev)) return prev;
        return data[0]?.id ?? null;
      });
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar las clases');
    }
  }, []);

  const refrescarSesionAbierta = useCallback(async () => {
    if (!sesionId || !claseId) return;
    try {
      const alumnos = await listarAlumnos(claseId);
      const asis = await listarAsistencias(sesionId);
      const mapa = Object.fromEntries(asis.map((a) => [a.alumno_id, a]));
      setFilas(
        alumnos.map((al, i) => ({
          alumno: al,
          numero: i + 1,
          asistenciaId: mapa[al.id]?.id ?? null,
          estado: mapa[al.id]?.estado ?? null,
        }))
      );
    } catch {
      // ignore
    }
  }, [sesionId, claseId]);

  useEffect(() => {
    cargarClases();
  }, [cargarClases]);

  useEffect(
    () =>
      onDataChange(() => {
        cargarClases();
        refrescarSesionAbierta();
      }),
    [cargarClases, refrescarSesionAbierta]
  );

  const abrirSesion = async () => {
    if (!claseId) {
      Alert.alert('Elige una clase', 'Primero crea o selecciona un grupo.');
      return;
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(fecha.trim())) {
      Alert.alert('Fecha inválida', 'Usa el formato YYYY-MM-DD');
      return;
    }

    setAbriendo(true);
    try {
      const sesion = await obtenerOCrearSesion({
        clase_id: claseId,
        fecha: fecha.trim(),
        tema: tema.trim() || null,
      });

      const alumnos = await listarAlumnos(claseId);
      if (alumnos.length === 0) {
        Alert.alert(
          'Grupo vacío',
          'Agrega alumnos a esta clase antes de pasar lista.'
        );
        setAbriendo(false);
        return;
      }

      const asis = await listarAsistencias(sesion.id);
      const mapa = Object.fromEntries(asis.map((a) => [a.alumno_id, a]));

      setSesionId(sesion.id);
      setTema(sesion.tema ?? '');
      setFilas(
        alumnos.map((al, i) => ({
          alumno: al,
          numero: i + 1,
          asistenciaId: mapa[al.id]?.id ?? null,
          estado: mapa[al.id]?.estado ?? null,
        }))
      );
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo abrir el pase');
    }
    setAbriendo(false);
  };

  const cerrarSesion = () => {
    setSesionId(null);
    setFilas([]);
    setGuardandoId(null);
    setBusqueda('');
  };

  const setEstado = async (fila, estado) => {
    if (!sesionId) return;
    setGuardandoId(fila.alumno.id);
    try {
      const data = await upsertAsistencia({
        sesion_id: sesionId,
        alumno_id: fila.alumno.id,
        estado,
      });
      setFilas((prev) =>
        prev.map((f) =>
          f.alumno.id === fila.alumno.id
            ? { ...f, asistenciaId: data.id, estado: data.estado }
            : f
        )
      );
      notifyDataChange();
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo guardar');
    }
    setGuardandoId(null);
  };

  const marcarTodosPresentes = async () => {
    if (!sesionId || filas.length === 0) return;
    setMarcandoTodos(true);
    try {
      for (const fila of filas) {
        if (fila.estado === 'presente') continue;
        await upsertAsistencia({
          sesion_id: sesionId,
          alumno_id: fila.alumno.id,
          estado: 'presente',
        });
      }
      setFilas((prev) => prev.map((f) => ({ ...f, estado: 'presente' })));
      notifyDataChange();
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo marcar a todos');
    }
    setMarcandoTodos(false);
  };

  // ——— Pantalla completa: solo la lista ———
  if (sesionId) {
    return (
      <View style={styles.rosterRoot}>
        <View style={styles.rosterHeader}>
          <Pressable style={styles.backBtn} onPress={cerrarSesion} hitSlop={8}>
            <Text style={styles.backText}>‹ Volver</Text>
          </Pressable>
          <View style={styles.rosterTitles}>
            <Text style={styles.rosterClass} numberOfLines={1}>
              {claseActiva?.nombre ?? 'Clase'}
            </Text>
            <Text style={styles.rosterMeta} numberOfLines={1}>
              {formatearFecha(fecha)}
              {tema ? ` · ${tema}` : ''}
            </Text>
          </View>
          <Text style={styles.progreso}>{progreso}%</Text>
        </View>

        <View style={styles.progressTrack}>
          <View style={[styles.progressFill, { width: `${progreso}%` }]} />
        </View>

        <View style={styles.summaryBar}>
          <SummaryChip label="Presentes" value={conteo.presente} color={colors.ok} />
          <SummaryChip label="Ausentes" value={conteo.ausente} color={colors.bad} />
          <SummaryChip label="Justif." value={conteo.justificado} color={colors.warn} />
          <SummaryChip label="Pend." value={conteo.pendiente} color={colors.inkMuted} />
        </View>

        <SearchBar
          value={busqueda}
          onChangeText={setBusqueda}
          placeholder="Buscar alumno…"
        />
        <View style={styles.toolbar}>
          <Pressable
            style={[styles.bulkBtn, marcandoTodos && styles.bulkBtnOff]}
            onPress={marcarTodosPresentes}
            disabled={marcandoTodos}
          >
            {marcandoTodos ? (
              <ActivityIndicator color={colors.ok} />
            ) : (
              <Text style={styles.bulkBtnText}>Todos presentes</Text>
            )}
          </Pressable>
        </View>

        <FlatList
          style={styles.list}
          data={filasFiltradas}
          keyExtractor={(item) => String(item.alumno.id)}
          contentContainerStyle={styles.listContent}
          showsVerticalScrollIndicator={false}
          keyboardShouldPersistTaps="handled"
          ListEmptyComponent={
            <View style={styles.emptyBox}>
              <Text style={styles.emptyTitle}>Sin alumnos</Text>
            </View>
          }
          renderItem={({ item }) => (
            <RosterRow
              item={item}
              saving={guardandoId === item.alumno.id}
              onMark={(estado) => setEstado(item, estado)}
            />
          )}
        />

        <View style={styles.footer}>
          <Pressable style={styles.finishBtn} onPress={cerrarSesion}>
            <Text style={styles.finishText}>Terminar pase</Text>
          </Pressable>
        </View>
      </View>
    );
  }

  // ——— Pantalla de preparación ———
  return (
    <KeyboardAvoidingView
      style={styles.setupRoot}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
    >
      <Text style={[styles.setupTitle, styles.setupTitlePad]}>Lista</Text>
      <ClassPicker
        clases={clases}
        value={claseId}
        onChange={setClaseId}
        allowAll={false}
        placeholder="Buscar clase…"
      />

      <View style={styles.setupFooter}>
        <TextInput
          style={styles.input}
          value={fecha}
          onChangeText={setFecha}
          placeholder="Fecha YYYY-MM-DD"
          placeholderTextColor={colors.inkSoft}
          autoCapitalize="none"
        />
        <TextInput
          style={styles.input}
          value={tema}
          onChangeText={setTema}
          placeholder="Tema del día"
          placeholderTextColor={colors.inkSoft}
        />

        <Pressable
          style={[styles.startBtn, (abriendo || !claseId) && styles.startBtnOff]}
          onPress={abrirSesion}
          disabled={abriendo || !claseId}
        >
          {abriendo ? (
            <ActivityIndicator color="#fff" />
          ) : (
            <Text style={styles.startBtnText}>Iniciar pase</Text>
          )}
        </Pressable>
      </View>
    </KeyboardAvoidingView>
  );
}

function SummaryChip({ label, value, color }) {
  return (
    <View style={styles.summaryChip}>
      <Text style={[styles.summaryValue, { color }]}>{value}</Text>
      <Text style={styles.summaryLabel}>{label}</Text>
    </View>
  );
}

function RosterRow({ item, saving, onMark }) {
  return (
    <View
      style={[
        styles.row,
        item.estado === 'presente' && styles.rowPresent,
        item.estado === 'ausente' && styles.rowAbsent,
        item.estado === 'justificado' && styles.rowJust,
      ]}
    >
      <Text style={styles.rollNum}>{String(item.numero).padStart(2, '0')}</Text>
      <View
        style={[
          styles.avatar,
          item.estado === 'presente' && { backgroundColor: colors.okSoft },
          item.estado === 'ausente' && { backgroundColor: colors.badSoft },
          item.estado === 'justificado' && { backgroundColor: colors.warnSoft },
        ]}
      >
        <Text
          style={[
            styles.avatarText,
            item.estado === 'presente' && { color: colors.ok },
            item.estado === 'ausente' && { color: colors.bad },
            item.estado === 'justificado' && { color: colors.warn },
          ]}
        >
          {iniciales(item.alumno.nombre)}
        </Text>
      </View>
      <View style={styles.rowBody}>
        <Text style={styles.rowName} numberOfLines={1}>
          {item.alumno.nombre}
        </Text>
        {item.alumno.matricula || saving ? (
          <Text style={styles.rowSub} numberOfLines={1}>
            {saving ? 'Guardando…' : `Mat. ${item.alumno.matricula}`}
          </Text>
        ) : null}
      </View>
      <View style={styles.markGroup}>
        {ESTADOS.map((e) => {
          const on = item.estado === e.id;
          return (
            <Pressable
              key={e.id}
              accessibilityLabel={e.largo}
              style={[
                styles.markBtn,
                { borderColor: e.color },
                on && { backgroundColor: e.color },
              ]}
              onPress={() => onMark(e.id)}
            >
              <Text style={[styles.markText, { color: on ? '#fff' : e.color }]}>
                {e.corto}
              </Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  setupRoot: {
    flex: 1,
  },
  setupIntro: {
    paddingHorizontal: space.xl,
    paddingBottom: space.sm,
    gap: 4,
  },
  setupKicker: {
    fontSize: 11,
    fontWeight: '800',
    letterSpacing: 1.2,
    color: colors.accent,
  },
  setupTitle: {
    fontSize: 24,
    fontWeight: '800',
    color: colors.ink,
    letterSpacing: -0.3,
  },
  setupTitlePad: {
    paddingHorizontal: space.xl,
    paddingBottom: space.sm,
  },
  classListContent: {
    flexGrow: 1,
  },
  classCard: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    backgroundColor: colors.surface,
    paddingVertical: 16,
    paddingHorizontal: space.xl,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  classCardOn: {
    backgroundColor: colors.brandSoft,
  },
  classAvatar: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: colors.bg,
    alignItems: 'center',
    justifyContent: 'center',
  },
  classAvatarOn: {
    backgroundColor: colors.brand,
  },
  classAvatarText: {
    fontWeight: '800',
    color: colors.brand,
    fontSize: 13,
  },
  classAvatarTextOn: {
    color: '#fff',
  },
  className: {
    fontSize: 16,
    fontWeight: '700',
    color: colors.ink,
  },
  classNameOn: {
    color: colors.brand,
  },
  classSchedule: {
    fontSize: 13,
    color: colors.inkMuted,
    marginTop: 2,
  },
  radio: {
    width: 20,
    height: 20,
    borderRadius: 10,
    borderWidth: 2,
    borderColor: colors.lineStrong,
  },
  radioOn: {
    borderColor: colors.brand,
    backgroundColor: colors.brand,
  },
  setupFooter: {
    gap: space.sm,
    paddingHorizontal: space.xl,
    paddingTop: space.md,
    paddingBottom: space.lg,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.line,
  },
  fieldLabel: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.inkMuted,
  },
  input: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
    borderRadius: 12,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 16,
    color: colors.ink,
  },
  startBtn: {
    marginTop: 8,
    backgroundColor: colors.brand,
    borderRadius: 14,
    paddingVertical: 16,
    alignItems: 'center',
  },
  startBtnOff: {
    opacity: 0.55,
  },
  startBtnText: {
    color: '#fff',
    fontSize: 16,
    fontWeight: '800',
  },
  emptyBox: {
    backgroundColor: colors.surface,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.line,
    padding: 28,
    alignItems: 'center',
    gap: 6,
  },
  emptyTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.ink,
  },
  emptyHint: {
    fontSize: 13,
    color: colors.inkMuted,
    textAlign: 'center',
    lineHeight: 18,
  },

  rosterRoot: {
    flex: 1,
    backgroundColor: colors.bg,
  },
  rosterHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingHorizontal: space.xl,
    paddingTop: 8,
    paddingBottom: 10,
    backgroundColor: colors.surface,
  },
  backBtn: {
    paddingVertical: 6,
    paddingRight: 4,
  },
  backText: {
    color: colors.brandMid,
    fontWeight: '700',
    fontSize: 15,
  },
  rosterTitles: {
    flex: 1,
  },
  rosterClass: {
    fontSize: 18,
    fontWeight: '800',
    color: colors.ink,
  },
  rosterMeta: {
    fontSize: 12,
    color: colors.inkMuted,
    textTransform: 'capitalize',
    marginTop: 1,
  },
  progreso: {
    fontSize: 14,
    fontWeight: '800',
    color: colors.brand,
  },
  progressTrack: {
    height: 3,
    backgroundColor: colors.line,
  },
  progressFill: {
    height: 3,
    backgroundColor: colors.brand,
  },
  summaryBar: {
    flexDirection: 'row',
    backgroundColor: colors.surface,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
    paddingVertical: 10,
    paddingHorizontal: space.md,
  },
  summaryChip: {
    flex: 1,
    alignItems: 'center',
  },
  summaryValue: {
    fontSize: 18,
    fontWeight: '800',
  },
  summaryLabel: {
    fontSize: 10,
    fontWeight: '700',
    color: colors.inkMuted,
    textTransform: 'uppercase',
    letterSpacing: 0.4,
    marginTop: 2,
  },
  toolbar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'flex-end',
    paddingHorizontal: space.xl,
    paddingBottom: 8,
  },
  bulkBtn: {
    backgroundColor: colors.okSoft,
    borderRadius: 999,
    paddingHorizontal: 14,
    paddingVertical: 8,
    alignItems: 'center',
  },
  bulkBtnOff: {
    opacity: 0.7,
  },
  bulkBtnText: {
    color: colors.ok,
    fontWeight: '800',
    fontSize: 13,
  },
  rosterCount: {
    flex: 1,
    color: colors.inkMuted,
    fontWeight: '700',
    fontSize: 13,
  },
  list: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  listContent: {
    flexGrow: 1,
    paddingBottom: 12,
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    backgroundColor: colors.surface,
    paddingVertical: 14,
    paddingHorizontal: space.xl,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  rowPresent: {
    borderColor: '#BBF7D0',
    backgroundColor: '#F0FDF4',
  },
  rowAbsent: {
    borderColor: '#FECACA',
    backgroundColor: '#FEF2F2',
  },
  rowJust: {
    borderColor: '#FDE68A',
    backgroundColor: '#FFFBEB',
  },
  rollNum: {
    width: 26,
    fontSize: 12,
    fontWeight: '800',
    color: colors.inkSoft,
    textAlign: 'center',
  },
  avatar: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: colors.brandSoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontWeight: '800',
    fontSize: 12,
    color: colors.brand,
  },
  rowBody: {
    flex: 1,
    gap: 2,
  },
  rowName: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.ink,
  },
  rowSub: {
    fontSize: 12,
    color: colors.inkMuted,
  },
  markGroup: {
    flexDirection: 'row',
    gap: 6,
  },
  markBtn: {
    width: 36,
    height: 36,
    borderRadius: 11,
    borderWidth: 1.5,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.surface,
  },
  markText: {
    fontWeight: '800',
    fontSize: 13,
  },
  footer: {
    paddingHorizontal: space.xl,
    paddingTop: 8,
    paddingBottom: 16,
    backgroundColor: colors.surface,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.line,
  },
  finishBtn: {
    backgroundColor: colors.brand,
    borderRadius: 14,
    paddingVertical: 15,
    alignItems: 'center',
  },
  finishText: {
    color: '#fff',
    fontWeight: '800',
    fontSize: 15,
  },
});
