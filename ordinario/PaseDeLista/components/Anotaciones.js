import { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Alert, FlatList, StyleSheet, View } from 'react-native';
import {
  crearAnotacion,
  eliminarAnotacion,
  listarAlumnos,
  listarAnotacionesPorClase,
  listarClases,
} from '../lib/db';
import { notifyDataChange, onDataChange } from '../lib/dataEvents';
import AlumnoDetalle from './AlumnoDetalle';
import {
  Chip,
  ChipRow,
  ClassPicker,
  EmptyState,
  Fab,
  Field,
  FormModal,
  GhostButton,
  ListCard,
  ListHeader,
  ListRow,
  PrimaryButton,
  Screen,
  SearchBar,
  SectionLabel,
  coincideBusqueda,
} from './ui';
import { colors } from '../lib/theme';

const TIPOS = [
  { id: 'justificante', label: 'Justificante' },
  { id: 'nota', label: 'Nota' },
  { id: 'otro', label: 'Otro' },
];

export default function Anotaciones() {
  const [clases, setClases] = useState([]);
  const [claseId, setClaseId] = useState('todos');
  const [alumnos, setAlumnos] = useState([]);
  const [alumnoId, setAlumnoId] = useState(null);
  const [alumnoBusqueda, setAlumnoBusqueda] = useState('');
  const [tipo, setTipo] = useState('justificante');
  const [nota, setNota] = useState('');
  const [fechaRecordatorio, setFechaRecordatorio] = useState('');
  const [lista, setLista] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [cargando, setCargando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [formVisible, setFormVisible] = useState(false);
  const [detalleId, setDetalleId] = useState(null);

  const cargarClases = useCallback(async () => {
    try {
      setClases(await listarClases());
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar las clases');
    }
  }, []);

  const cargarAlumnosForm = useCallback(async () => {
    try {
      const data = await listarAlumnos('todos');
      setAlumnos(data);
      setAlumnoId((prev) => {
        if (prev && data.some((a) => a.id === prev)) return prev;
        return data[0]?.id ?? null;
      });
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar alumnos');
    }
  }, []);

  const cargarAnotaciones = useCallback(async () => {
    setCargando(true);
    try {
      setLista(
        await listarAnotacionesPorClase(
          claseId === 'todos' ? 'todos' : claseId
        )
      );
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar anotaciones');
    }
    setCargando(false);
  }, [claseId]);

  const recargarTodo = useCallback(() => {
    cargarClases();
    cargarAlumnosForm();
    cargarAnotaciones();
  }, [cargarClases, cargarAlumnosForm, cargarAnotaciones]);

  useEffect(() => {
    cargarClases();
    cargarAlumnosForm();
  }, [cargarClases, cargarAlumnosForm]);

  useEffect(() => {
    cargarAnotaciones();
  }, [cargarAnotaciones]);

  useEffect(() => onDataChange(recargarTodo), [recargarTodo]);

  const filtrada = useMemo(
    () =>
      lista.filter(
        (item) =>
          coincideBusqueda(item.alumno_nombre, busqueda) ||
          coincideBusqueda(item.nota, busqueda) ||
          coincideBusqueda(item.tipo, busqueda) ||
          coincideBusqueda(item.clase_nombre, busqueda)
      ),
    [lista, busqueda]
  );

  const alumnosFiltrados = useMemo(
    () =>
      alumnos.filter(
        (a) =>
          coincideBusqueda(a.nombre, alumnoBusqueda) ||
          coincideBusqueda(a.matricula, alumnoBusqueda) ||
          coincideBusqueda(a.clase_nombre, alumnoBusqueda)
      ),
    [alumnos, alumnoBusqueda]
  );

  const abrirNueva = () => {
    if (alumnos.length === 0) {
      Alert.alert('Sin alumnos', 'Agrega alumnos primero.');
      return;
    }
    setNota('');
    setFechaRecordatorio('');
    setTipo('justificante');
    setAlumnoBusqueda('');
    setFormVisible(true);
  };

  const guardar = async () => {
    if (!alumnoId) {
      Alert.alert('Error', 'Elige un alumno');
      return;
    }
    const texto = nota.trim();
    if (!texto) {
      Alert.alert('Error', 'Escribe la anotación');
      return;
    }

    const fecha = fechaRecordatorio.trim();
    if (fecha && !/^\d{4}-\d{2}-\d{2}$/.test(fecha)) {
      Alert.alert('Error', 'Usa YYYY-MM-DD');
      return;
    }

    let notificationId = null;
    if (fecha) {
      try {
        const notif = await import('../lib/notificaciones');
        const ok = await notif.pedirPermisoNotificaciones();
        if (ok) {
          const alumno = alumnos.find((a) => a.id === alumnoId);
          notificationId = await notif.programarRecordatorio({
            titulo: `${TIPOS.find((t) => t.id === tipo)?.label ?? 'Aviso'}: ${alumno?.nombre ?? 'Alumno'}`,
            cuerpo: texto,
            fechaYYYYMMDD: fecha,
          });
        }
      } catch {
        // ignore
      }
    }

    setGuardando(true);
    try {
      await crearAnotacion({
        alumno_id: alumnoId,
        tipo,
        nota: texto,
        fecha_recordatorio: fecha || null,
        notification_id: notificationId,
      });
      setNota('');
      setFechaRecordatorio('');
      setFormVisible(false);
      notifyDataChange();
    } catch (e) {
      if (notificationId) {
        try {
          const notif = await import('../lib/notificaciones');
          await notif.cancelarRecordatorio(notificationId);
        } catch {
          // ignore
        }
      }
      Alert.alert('Error', e?.message ?? 'No se pudo guardar');
    }
    setGuardando(false);
  };

  const eliminar = (item) => {
    Alert.alert('Eliminar', '¿Borrar esta anotación?', [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Eliminar',
        style: 'destructive',
        onPress: async () => {
          try {
            const notifId = await eliminarAnotacion(item.id);
            if (notifId || item.notification_id) {
              try {
                const notif = await import('../lib/notificaciones');
                await notif.cancelarRecordatorio(notifId || item.notification_id);
              } catch {
                // ignore
              }
            }
            notifyDataChange();
          } catch (e) {
            Alert.alert('Error', e?.message ?? 'No se pudo eliminar');
          }
        },
      },
    ]);
  };

  return (
    <Screen style={styles.screen}>
      <ListHeader title="Notas" />
      <ClassPicker
        clases={clases}
        value={claseId}
        onChange={setClaseId}
        allowAll
        placeholder="Buscar clase…"
      />
      <SearchBar
        value={busqueda}
        onChangeText={setBusqueda}
        placeholder="Buscar nota…"
      />

      <ListCard full>
        {cargando ? (
          <ActivityIndicator color={colors.brand} style={styles.loader} />
        ) : (
          <FlatList
            style={styles.list}
            data={filtrada}
            keyExtractor={(item) => String(item.id)}
            contentContainerStyle={styles.listContent}
            keyboardShouldPersistTaps="handled"
            ListEmptyComponent={<EmptyState title="Sin anotaciones" />}
            renderItem={({ item }) => (
              <ListRow
                avatarName={item.alumno_nombre}
                avatarTone={item.tipo === 'justificante' ? 'warn' : 'brand'}
                title={item.alumno_nombre ?? 'Alumno'}
                subtitle={[
                  item.tipo,
                  claseId === 'todos' ? item.clase_nombre : null,
                  item.nota,
                  item.fecha_recordatorio
                    ? `Recordatorio ${item.fecha_recordatorio}`
                    : null,
                ]
                  .filter(Boolean)
                  .join(' · ')}
                onPress={() => setDetalleId(item.alumno_id)}
                right={
                  <GhostButton
                    title="Borrar"
                    danger
                    onPress={() => eliminar(item)}
                  />
                }
              />
            )}
          />
        )}
      </ListCard>

      <Fab onPress={abrirNueva} />

      <AlumnoDetalle
        alumnoId={detalleId}
        visible={detalleId != null}
        onClose={() => setDetalleId(null)}
      />

      <FormModal
        visible={formVisible}
        title="Nueva anotación"
        onClose={() => setFormVisible(false)}
        footer={
          <PrimaryButton
            title="Guardar"
            onPress={guardar}
            loading={guardando}
          />
        }
      >
        <SectionLabel>Alumno</SectionLabel>
        <SearchBar
          value={alumnoBusqueda}
          onChangeText={setAlumnoBusqueda}
          placeholder="Buscar alumno…"
        />
        <View style={styles.alumnoList}>
          {alumnosFiltrados.slice(0, 12).map((a) => (
            <Chip
              key={a.id}
              label={`${a.nombre}${a.clase_nombre ? ` · ${a.clase_nombre}` : ''}`}
              selected={alumnoId === a.id}
              onPress={() => setAlumnoId(a.id)}
            />
          ))}
        </View>

        <SectionLabel>Tipo</SectionLabel>
        <ChipRow>
          {TIPOS.map((t) => (
            <Chip
              key={t.id}
              label={t.label}
              selected={tipo === t.id}
              onPress={() => setTipo(t.id)}
            />
          ))}
        </ChipRow>

        <Field
          label="Detalle"
          placeholder="Motivo u observación…"
          value={nota}
          onChangeText={setNota}
          multiline
        />
        <Field
          label="Recordatorio"
          placeholder="YYYY-MM-DD"
          value={fechaRecordatorio}
          onChangeText={setFechaRecordatorio}
          autoCapitalize="none"
        />
      </FormModal>
    </Screen>
  );
}

const styles = StyleSheet.create({
  screen: { gap: 0 },
  list: { flex: 1 },
  listContent: { flexGrow: 1, paddingBottom: 96 },
  loader: { marginTop: 48 },
  alumnoList: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
});
