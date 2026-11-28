import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Modal,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import {
  listarAnotacionesPorAlumno,
  listarAsistenciasPorAlumno,
  obtenerAlumno,
  resumenAsistenciaAlumno,
} from '../lib/db';
import { Avatar, GhostButton } from './ui';
import { colors, space } from '../lib/theme';

const ESTADO_LABEL = {
  presente: 'Presente',
  ausente: 'Falta',
  justificado: 'Justificado',
};

const ESTADO_COLOR = {
  presente: colors.ok,
  ausente: colors.bad,
  justificado: colors.warn,
};

const TIPO_LABEL = {
  justificante: 'Justificante',
  nota: 'Nota',
  otro: 'Otro',
};

export default function AlumnoDetalle({
  alumnoId,
  visible,
  onClose,
  onEditar,
}) {
  const [cargando, setCargando] = useState(false);
  const [alumno, setAlumno] = useState(null);
  const [resumen, setResumen] = useState({
    presente: 0,
    ausente: 0,
    justificado: 0,
    total: 0,
  });
  const [asistencias, setAsistencias] = useState([]);
  const [notas, setNotas] = useState([]);
  const [seccion, setSeccion] = useState('asistencia'); // asistencia | notas

  const cargar = useCallback(async () => {
    if (!alumnoId) return;
    setCargando(true);
    try {
      const [a, r, asis, anots] = await Promise.all([
        obtenerAlumno(alumnoId),
        resumenAsistenciaAlumno(alumnoId),
        listarAsistenciasPorAlumno(alumnoId),
        listarAnotacionesPorAlumno(alumnoId),
      ]);
      setAlumno(a);
      setResumen(r);
      setAsistencias(asis);
      setNotas(anots);
    } catch {
      setAlumno(null);
    }
    setCargando(false);
  }, [alumnoId]);

  useEffect(() => {
    if (visible && alumnoId) {
      setSeccion('asistencia');
      cargar();
    }
  }, [visible, alumnoId, cargar]);

  const data = seccion === 'asistencia' ? asistencias : notas;

  return (
    <Modal
      visible={visible}
      animationType="slide"
      presentationStyle="pageSheet"
      onRequestClose={onClose}
    >
      <View style={styles.root}>
        <View style={styles.bar}>
          <Text style={styles.barTitle} numberOfLines={1}>
            Alumno
          </Text>
          <View style={styles.barActions}>
            {onEditar && alumno ? (
              <GhostButton title="Editar" onPress={() => onEditar(alumno)} />
            ) : null}
            <GhostButton title="Cerrar" onPress={onClose} />
          </View>
        </View>

        {cargando ? (
          <ActivityIndicator color={colors.brand} style={{ marginTop: 48 }} />
        ) : !alumno ? (
          <Text style={styles.empty}>No se encontró el alumno</Text>
        ) : (
          <>
            <View style={styles.hero}>
              <Avatar name={alumno.nombre} />
              <View style={styles.heroBody}>
                <Text style={styles.nombre}>{alumno.nombre}</Text>
                <Text style={styles.meta}>
                  {[
                    alumno.matricula ? `Mat. ${alumno.matricula}` : null,
                    alumno.clase_nombre,
                  ]
                    .filter(Boolean)
                    .join(' · ')}
                </Text>
              </View>
            </View>

            <View style={styles.stats}>
              <Stat
                label="Presentes"
                value={resumen.presente}
                color={colors.ok}
              />
              <Stat label="Faltas" value={resumen.ausente} color={colors.bad} />
              <Stat
                label="Justif."
                value={resumen.justificado}
                color={colors.warn}
              />
              <Stat
                label="Pases"
                value={resumen.total}
                color={colors.inkMuted}
              />
            </View>

            <View style={styles.tabs}>
              <Pressable
                style={[styles.tab, seccion === 'asistencia' && styles.tabOn]}
                onPress={() => setSeccion('asistencia')}
              >
                <Text
                  style={[
                    styles.tabText,
                    seccion === 'asistencia' && styles.tabTextOn,
                  ]}
                >
                  Asistencia
                </Text>
              </Pressable>
              <Pressable
                style={[styles.tab, seccion === 'notas' && styles.tabOn]}
                onPress={() => setSeccion('notas')}
              >
                <Text
                  style={[
                    styles.tabText,
                    seccion === 'notas' && styles.tabTextOn,
                  ]}
                >
                  Notas
                </Text>
              </Pressable>
            </View>

            <FlatList
              style={styles.list}
              data={data}
              keyExtractor={(item) => String(item.id)}
              contentContainerStyle={styles.listContent}
              ListEmptyComponent={
                <Text style={styles.empty}>
                  {seccion === 'asistencia'
                    ? 'Sin registros de asistencia'
                    : 'Sin notas ni incidencias'}
                </Text>
              }
              renderItem={({ item }) =>
                seccion === 'asistencia' ? (
                  <View style={styles.row}>
                    <View
                      style={[
                        styles.dot,
                        { backgroundColor: ESTADO_COLOR[item.estado] },
                      ]}
                    />
                    <View style={styles.rowBody}>
                      <Text style={styles.rowTitle}>
                        {ESTADO_LABEL[item.estado] ?? item.estado}
                      </Text>
                      <Text style={styles.rowSub}>
                        {[item.fecha, item.tema, item.clase_nombre]
                          .filter(Boolean)
                          .join(' · ')}
                      </Text>
                    </View>
                  </View>
                ) : (
                  <View style={styles.row}>
                    <View
                      style={[
                        styles.dot,
                        {
                          backgroundColor:
                            item.tipo === 'justificante'
                              ? colors.warn
                              : colors.brand,
                        },
                      ]}
                    />
                    <View style={styles.rowBody}>
                      <Text style={styles.rowTitle}>
                        {TIPO_LABEL[item.tipo] ?? item.tipo}
                      </Text>
                      <Text style={styles.rowSub}>{item.nota}</Text>
                      {item.fecha_recordatorio ? (
                        <Text style={styles.rowSub}>
                          Recordatorio {item.fecha_recordatorio}
                        </Text>
                      ) : null}
                    </View>
                  </View>
                )
              }
            />
          </>
        )}
      </View>
    </Modal>
  );
}

function Stat({ label, value, color }) {
  return (
    <View style={styles.stat}>
      <Text style={[styles.statValue, { color }]}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  root: {
    flex: 1,
    backgroundColor: colors.bg,
    paddingTop: Platform.OS === 'ios' ? 8 : 36,
  },
  bar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: space.md,
    paddingBottom: space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  barTitle: {
    flex: 1,
    fontSize: 20,
    fontWeight: '800',
    color: colors.ink,
  },
  barActions: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  hero: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 14,
    paddingHorizontal: space.xl,
    paddingVertical: space.lg,
    backgroundColor: colors.surface,
  },
  heroBody: {
    flex: 1,
    gap: 4,
  },
  nombre: {
    fontSize: 22,
    fontWeight: '800',
    color: colors.ink,
    letterSpacing: -0.3,
  },
  meta: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.inkMuted,
  },
  stats: {
    flexDirection: 'row',
    gap: 8,
    paddingHorizontal: space.xl,
    paddingVertical: space.md,
    backgroundColor: colors.surface,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  stat: {
    flex: 1,
    alignItems: 'center',
    paddingVertical: 8,
    borderRadius: 12,
    backgroundColor: colors.bg,
  },
  statValue: {
    fontSize: 18,
    fontWeight: '800',
  },
  statLabel: {
    fontSize: 11,
    fontWeight: '700',
    color: colors.inkMuted,
    marginTop: 2,
  },
  tabs: {
    flexDirection: 'row',
    marginHorizontal: space.xl,
    marginTop: space.md,
    marginBottom: space.sm,
    backgroundColor: colors.surface,
    borderRadius: 12,
    padding: 4,
    borderWidth: 1,
    borderColor: colors.line,
  },
  tab: {
    flex: 1,
    paddingVertical: 10,
    borderRadius: 9,
    alignItems: 'center',
  },
  tabOn: {
    backgroundColor: colors.brand,
  },
  tabText: {
    fontWeight: '700',
    color: colors.inkMuted,
    fontSize: 14,
  },
  tabTextOn: {
    color: '#fff',
  },
  list: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  listContent: {
    flexGrow: 1,
    paddingBottom: 32,
  },
  row: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 12,
    paddingHorizontal: space.xl,
    paddingVertical: 14,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  dot: {
    width: 10,
    height: 10,
    borderRadius: 5,
    marginTop: 5,
  },
  rowBody: {
    flex: 1,
    gap: 2,
  },
  rowTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.ink,
  },
  rowSub: {
    fontSize: 13,
    color: colors.inkMuted,
    lineHeight: 18,
  },
  empty: {
    textAlign: 'center',
    color: colors.inkMuted,
    fontWeight: '600',
    paddingVertical: 40,
    paddingHorizontal: 24,
  },
});
