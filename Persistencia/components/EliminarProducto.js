import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { supabase } from '../lib/supabase';

export default function EliminarProducto() {
  const [productos, setProductos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [eliminandoId, setEliminandoId] = useState(null);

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

  const confirmarEliminar = (item) => {
    Alert.alert(
      'Eliminar producto',
      `¿Eliminar "${item.producto}" (id ${item.id})?`,
      [
        { text: 'Cancelar', style: 'cancel' },
        {
          text: 'Eliminar',
          style: 'destructive',
          onPress: () => eliminar(item.id),
        },
      ]
    );
  };

  const eliminar = async (id) => {
    setEliminandoId(id);
    const { error } = await supabase.from('productos').delete().eq('id', id);
    setEliminandoId(null);

    if (error) {
      Alert.alert('Error al eliminar', error.message);
      return;
    }

    Alert.alert('Listo', 'Producto eliminado. Verifica en Supabase.');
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
      <View style={styles.cabecera}>
        <Text style={styles.titulo}>Eliminar (DELETE)</Text>
        <Pressable style={styles.botonSec} onPress={cargar}>
          <Text style={styles.botonSecTexto}>Recargar</Text>
        </Pressable>
      </View>

      <FlatList
        data={productos}
        keyExtractor={(item) => String(item.id)}
        ListEmptyComponent={
          <Text style={styles.vacio}>No hay productos para eliminar.</Text>
        }
        renderItem={({ item }) => (
          <View style={styles.item}>
            <View style={styles.info}>
              <Text style={styles.nombre}>
                #{item.id} {item.producto}
              </Text>
              {item.descripcion ? (
                <Text style={styles.descripcion}>{item.descripcion}</Text>
              ) : null}
              <Text style={styles.precio}>
                ${Number(item.precio).toFixed(2)}
              </Text>
            </View>
            <Pressable
              style={[
                styles.botonEliminar,
                eliminandoId === item.id && styles.botonOff,
              ]}
              onPress={() => confirmarEliminar(item)}
              disabled={eliminandoId === item.id}
            >
              {eliminandoId === item.id ? (
                <ActivityIndicator color="#fff" />
              ) : (
                <Text style={styles.botonEliminarTexto}>Eliminar</Text>
              )}
            </Pressable>
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  caja: {
    flex: 1,
  },
  cabecera: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 12,
  },
  titulo: {
    fontSize: 18,
    fontWeight: '600',
  },
  botonSec: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 8,
    backgroundColor: '#e5e7eb',
  },
  botonSecTexto: {
    fontWeight: '600',
    color: '#1f2937',
    fontSize: 13,
  },
  item: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 14,
    borderWidth: 1,
    borderColor: '#e5e7eb',
    marginBottom: 10,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  info: {
    flex: 1,
    gap: 4,
  },
  nombre: {
    fontSize: 16,
    fontWeight: '700',
    color: '#111827',
  },
  descripcion: {
    fontSize: 13,
    color: '#4b5563',
  },
  precio: {
    fontSize: 14,
    fontWeight: '700',
    color: '#2563eb',
  },
  botonEliminar: {
    backgroundColor: '#dc2626',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    minWidth: 88,
    alignItems: 'center',
  },
  botonEliminarTexto: {
    color: '#fff',
    fontWeight: '600',
    fontSize: 13,
  },
  botonOff: {
    opacity: 0.7,
  },
  vacio: {
    textAlign: 'center',
    color: '#6b7280',
    paddingVertical: 24,
  },
  centro: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
});
