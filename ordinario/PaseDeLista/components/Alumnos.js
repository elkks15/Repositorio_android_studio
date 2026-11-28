import { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Alert, FlatList, StyleSheet, View } from 'react-native';
import {
  actualizarAlumno,
  crearAlumno,
  eliminarAlumno,
  listarAlumnos,
  listarClases,
} from '../lib/db';
import { notifyDataChange, onDataChange } from '../lib/dataEvents';
import AlumnoDetalle from './AlumnoDetalle';
import {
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

export default function Alumnos() {
  const [clases, setClases] = useState([]);
  const [claseId, setClaseId] = useState('todos');
  const [formClaseId, setFormClaseId] = useState(null);
  const [nombre, setNombre] = useState('');
  const [matricula, setMatricula] = useState('');
  const [lista, setLista] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [cargando, setCargando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [editId, setEditId] = useState(null);
  const [formVisible, setFormVisible] = useState(false);
  const [detalleId, setDetalleId] = useState(null);
  const [detalleKey, setDetalleKey] = useState(0);

  const cargarClases = useCallback(async () => {
    try {
      const data = await listarClases();
      setClases(data);
      setFormClaseId((prev) => {
        if (prev && data.some((c) => c.id === prev)) return prev;
        return data[0]?.id ?? null;
      });
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar las clases');
    }
  }, []);

  const cargarAlumnos = useCallback(async () => {
    setCargando(true);
    try {
      setLista(await listarAlumnos(claseId === 'todos' ? 'todos' : claseId));
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudieron cargar alumnos');
    }
    setCargando(false);
  }, [claseId]);

  const recargarTodo = useCallback(() => {
    cargarClases();
    cargarAlumnos();
    setDetalleKey((k) => k + 1);
  }, [cargarClases, cargarAlumnos]);

  useEffect(() => {
    cargarClases();
  }, [cargarClases]);

  useEffect(() => {
    cargarAlumnos();
  }, [cargarAlumnos]);

  useEffect(() => onDataChange(recargarTodo), [recargarTodo]);

  const filtrada = useMemo(
    () =>
      lista.filter(
        (a) =>
          coincideBusqueda(a.nombre, busqueda) ||
          coincideBusqueda(a.matricula, busqueda) ||
          coincideBusqueda(a.clase_nombre, busqueda)
      ),
    [lista, busqueda]
  );

  const limpiar = () => {
    setNombre('');
    setMatricula('');
    setEditId(null);
  };

  const cerrarForm = () => {
    setFormVisible(false);
    limpiar();
  };

  const abrirNuevo = () => {
    if (clases.length === 0) {
      Alert.alert('Sin clase', 'Crea una clase primero.');
      return;
    }
    limpiar();
    setFormClaseId(
      claseId !== 'todos' && claseId != null
        ? claseId
        : clases[0]?.id ?? null
    );
    setFormVisible(true);
  };

  const abrirDetalle = (item) => {
    setDetalleId(item.id);
  };

  const abrirEdicion = (item) => {
    setEditId(item.id);
    setNombre(item.nombre ?? '');
    setMatricula(item.matricula ?? '');
    setFormClaseId(item.clase_id);
    setFormVisible(true);
  };

  const guardar = async () => {
    const n = nombre.trim();
    if (!formClaseId || formClaseId === 'todos') {
      Alert.alert('Error', 'Elige una clase');
      return;
    }
    if (!n) {
      Alert.alert('Error', 'Escribe el nombre del alumno');
      return;
    }
    setGuardando(true);
    try {
      const payload = {
        nombre: n,
        matricula: matricula.trim() || null,
        clase_id: formClaseId,
      };
      if (editId) await actualizarAlumno(editId, payload);
      else await crearAlumno(payload);
      cerrarForm();
      notifyDataChange();
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo guardar');
    }
    setGuardando(false);
  };

  const eliminar = (item) => {
    Alert.alert('Eliminar alumno', `¿Borrar a "${item.nombre}"?`, [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Eliminar',
        style: 'destructive',
        onPress: async () => {
          try {
            await eliminarAlumno(item.id);
            if (editId === item.id) cerrarForm();
            if (detalleId === item.id) setDetalleId(null);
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
      <ListHeader title="Alumnos" />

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
        placeholder="Buscar alumno…"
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
            ListEmptyComponent={<EmptyState title="Sin alumnos" />}
            renderItem={({ item }) => (
              <ListRow
                avatarName={item.nombre}
                title={item.nombre}
                subtitle={[
                  item.matricula ? `Mat. ${item.matricula}` : null,
                  claseId === 'todos' ? item.clase_nombre : null,
                ]
                  .filter(Boolean)
                  .join(' · ') || undefined}
                onPress={() => abrirDetalle(item)}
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

      <Fab onPress={abrirNuevo} disabled={clases.length === 0} />

      <AlumnoDetalle
        key={detalleKey}
        alumnoId={detalleId}
        visible={detalleId != null}
        onClose={() => setDetalleId(null)}
        onEditar={(alumno) => {
          abrirEdicion(alumno);
        }}
      />

      <FormModal
        visible={formVisible}
        title={editId ? 'Editar alumno' : 'Nuevo alumno'}
        onClose={cerrarForm}
        footer={
          <PrimaryButton
            title={editId ? 'Guardar' : 'Agregar'}
            onPress={guardar}
            loading={guardando}
          />
        }
      >
        <SectionLabel>Clase</SectionLabel>
        <View style={styles.formPicker}>
          <ClassPicker
            clases={clases}
            value={formClaseId}
            onChange={setFormClaseId}
            allowAll={false}
            placeholder="Buscar clase…"
          />
        </View>
        <Field
          label="Nombre"
          placeholder="Ej. Ana López"
          value={nombre}
          onChangeText={setNombre}
          autoFocus
        />
        <Field
          label="Matrícula"
          placeholder="Opcional"
          value={matricula}
          onChangeText={setMatricula}
          autoCapitalize="characters"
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
  formPicker: { marginHorizontal: -20 },
});
