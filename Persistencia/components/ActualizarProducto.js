import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { supabase } from '../lib/supabase';

export default function ActualizarProducto() {
  const [productos, setProductos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [seleccionado, setSeleccionado] = useState(null);
  const [producto, setProducto] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [precio, setPrecio] = useState('');
  const [guardando, setGuardando] = useState(false);

  const cargar = useCallback(async () => {
    setCargando(true);
    const { data, error } = await supabase
      .from('productos')
      .select('id, producto, descripcion, precio')
      .order('id', { ascending: false });

    if (error) {
      Alert.alert('Error', error.message);
      setProductos([]);
    } else {
      setProductos(data ?? []);
    }
    setCargando(false);
  }, []);

  useEffect(() => {
    cargar();
  }, [cargar]);

  const elegir = (item) => {
    setSeleccionado(item);
    setProducto(item.producto ?? '');
    setDescripcion(item.descripcion ?? '');
    setPrecio(String(item.precio ?? ''));
  };

  const actualizar = async () => {
    if (!seleccionado) {
      Alert.alert('Error', 'Selecciona un producto de la lista');
      return;
    }

    const nombre = producto.trim();
    const precioNum = Number(precio);

    if (!nombre) {
      Alert.alert('Error', 'Escribe el nombre del producto');
      return;
    }
    if (Number.isNaN(precioNum) || precioNum < 0) {
      Alert.alert('Error', 'Precio inválido');
      return;
    }

    setGuardando(true);
    const { error } = await supabase
      .from('productos')
      .update({
        producto: nombre,
        descripcion: descripcion.trim(),
        precio: precioNum,
      })
      .eq('id', seleccionado.id);
    setGuardando(false);

    if (error) {
      Alert.alert('Error al actualizar', error.message);
      return;
    }

    Alert.alert('Listo', 'Producto actualizado. Verifica en Supabase.');
    setSeleccionado(null);
    setProducto('');
    setDescripcion('');
    setPrecio('');
    cargar();
  };

  if (cargando) {
    return (
      <View style={styles.centro}>
        <ActivityIndicator size="large" color="#2563eb" />
      </View>
    );
  }

  return (
    <View style={styles.caja}>
      <Text style={styles.titulo}>Actualizar (UPDATE)</Text>
      <Text style={styles.hint}>Toca un registro para editarlo</Text>

      <FlatList
        data={productos}
        keyExtractor={(item) => String(item.id)}
        style={styles.lista}
        ListEmptyComponent={
          <Text style={styles.vacio}>No hay productos para actualizar.</Text>
        }
        renderItem={({ item }) => (
          <Pressable
            style={[
              styles.item,
              seleccionado?.id === item.id && styles.itemActivo,
            ]}
            onPress={() => elegir(item)}
          >
            <Text style={styles.nombre}>
              #{item.id} {item.producto}
            </Text>
            <Text style={styles.precio}>${Number(item.precio).toFixed(2)}</Text>
          </Pressable>
        )}
      />

      {seleccionado ? (
        <View style={styles.form}>
          <TextInput
            style={styles.input}
            placeholder="Producto"
            value={producto}
            onChangeText={setProducto}
          />
          <TextInput
            style={[styles.input, styles.area]}
            placeholder="Descripción"
            value={descripcion}
            onChangeText={setDescripcion}
            multiline
          />
          <TextInput
            style={styles.input}
            placeholder="Precio"
            value={precio}
            onChangeText={setPrecio}
            keyboardType="decimal-pad"
          />
          <Pressable
            style={[styles.boton, guardando && styles.botonOff]}
            onPress={actualizar}
            disabled={guardando}
          >
            {guardando ? (
              <ActivityIndicator color="#fff" />
            ) : (
              <Text style={styles.botonTexto}>Guardar cambios</Text>
            )}
          </Pressable>
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  caja: {
    flex: 1,
    gap: 10,
  },
  titulo: {
    fontSize: 18,
    fontWeight: '600',
  },
  hint: {
    fontSize: 13,
    color: '#6b7280',
  },
  lista: {
    flexGrow: 0,
    maxHeight: 220,
  },
  item: {
    backgroundColor: '#fff',
    borderRadius: 10,
    padding: 12,
    borderWidth: 1,
    borderColor: '#e5e7eb',
    marginBottom: 8,
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  itemActivo: {
    borderColor: '#2563eb',
    backgroundColor: '#eff6ff',
  },
  nombre: {
    fontWeight: '600',
    color: '#111827',
    flex: 1,
  },
  precio: {
    fontWeight: '700',
    color: '#2563eb',
  },
  form: {
    gap: 10,
  },
  input: {
    borderWidth: 1,
    borderColor: '#ccc',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 16,
    backgroundColor: '#fff',
  },
  area: {
    minHeight: 64,
    textAlignVertical: 'top',
  },
  boton: {
    backgroundColor: '#2563eb',
    borderRadius: 8,
    paddingVertical: 12,
    alignItems: 'center',
  },
  botonOff: {
    opacity: 0.7,
  },
  botonTexto: {
    color: '#fff',
    fontSize: 16,
    fontWeight: '600',
  },
  vacio: {
    textAlign: 'center',
    color: '#6b7280',
    paddingVertical: 16,
  },
  centro: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
});
