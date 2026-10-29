import { useCallback, useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, Alert, FlatList, StyleSheet } from 'react-native';
import {
  actualizarClase,
  crearClase,
  eliminarClase,
  listarClases,
} from '../lib/db';
import { notifyDataChange, onDataChange } from '../lib/dataEvents';
import {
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
  coincideBusqueda,
} from './ui';
import { colors } from '../lib/theme';

export default function Clases() {
  const [nombre, setNombre] = useState('');
  const [horario, setHorario] = useState('');
  const [lista, setLista] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [cargando, setCargando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [editId, setEditId] = useState(null);
  const [formVisible, setFormVisible] = useState(false);

  const cargar = useCallback(async () => {
    setCargando(true);
    try {
      setLista(await listarClases());
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo cargar');
    }
    setCargando(false);
  }, []);

  useEffect(() => {
    cargar();
    return onDataChange(cargar);
  }, [cargar]);

  const filtrada = useMemo(
    () =>
      lista.filter(
        (c) =>
          coincideBusqueda(c.nombre, busqueda) ||
          coincideBusqueda(c.horario, busqueda)
      ),
    [lista, busqueda]
  );

  const limpiar = () => {
    setNombre('');
    setHorario('');
    setEditId(null);
  };

  const cerrarForm = () => {
    setFormVisible(false);
    limpiar();
  };

  const abrirNueva = () => {
    limpiar();
    setFormVisible(true);
  };

  const abrirEdicion = (item) => {
    setEditId(item.id);
    setNombre(item.nombre ?? '');
    setHorario(item.horario ?? '');
    setFormVisible(true);
  };

  const guardar = async () => {
    const n = nombre.trim();
    if (!n) {
      Alert.alert('Error', 'Escribe el nombre de la clase');
      return;
    }
    setGuardando(true);
    try {
      const payload = { nombre: n, horario: horario.trim() || null };
      if (editId) await actualizarClase(editId, payload);
      else await crearClase(payload);
      cerrarForm();
      notifyDataChange();
    } catch (e) {
      Alert.alert('Error', e?.message ?? 'No se pudo guardar');
    }
    setGuardando(false);
  };

  const eliminar = (item) => {
    Alert.alert('Eliminar clase', `¿Borrar "${item.nombre}" y sus alumnos?`, [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Eliminar',
        style: 'destructive',
        onPress: async () => {
          try {
            await eliminarClase(item.id);
            if (editId === item.id) cerrarForm();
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
      <ListHeader title="Clases" />
      <SearchBar
        value={busqueda}
        onChangeText={setBusqueda}
        placeholder="Buscar clase…"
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
            ListEmptyComponent={<EmptyState title="Sin clases" />}
            renderItem={({ item }) => (
              <ListRow
                avatarName={item.nombre}
                title={item.nombre}
                subtitle={item.horario || undefined}
                onPress={() => abrirEdicion(item)}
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

      <FormModal
        visible={formVisible}
        title={editId ? 'Editar clase' : 'Nueva clase'}
        onClose={cerrarForm}
        footer={
          <PrimaryButton
            title={editId ? 'Guardar' : 'Crear'}
            onPress={guardar}
            loading={guardando}
          />
        }
      >
        <Field
          label="Nombre"
          placeholder="Ej. Matemáticas III"
          value={nombre}
          onChangeText={setNombre}
          autoFocus
        />
        <Field
          label="Horario"
          placeholder="Ej. Lun–Mié 10:00"
          value={horario}
          onChangeText={setHorario}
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
});
