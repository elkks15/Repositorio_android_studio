import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Pressable,
  RefreshControl,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { supabase } from '../lib/supabase';

export default function ConsultaProductos() {
  const [productos, setProductos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [refrescando, setRefrescando] = useState(false);
  const [error, setError] = useState(null);

  const consultar = useCallback(async () => {
    setError(null);
    const { data, error: err } = await supabase
      .from('productos')
      .select('id, producto, descripcion, precio')
      .order('id', { ascending: false });

    if (err) {
      setError(err.message);
      setProductos([]);
    } else {
      setProductos(data ?? []);
    }
    setCargando(false);
    setRefrescando(false);
  }, []);

  useEffect(() => {
    consultar();
  }, [consultar]);

  const onRefresh = () => {
    setRefrescando(true);
    consultar();
  };

  if (cargando && !refrescando) {
    return (
      <View style={styles.centro}>
        <ActivityIndicator size="large" color="#2563eb" />
        <Text style={styles.hint}>Consultando productos…</Text>
      </View>
    );
  }

  return (
    <View style={styles.caja}>
      <View style={styles.cabecera}>
        <Text style={styles.titulo}>Consulta (READ)</Text>
        <Pressable
          style={styles.boton}
          onPress={() => {
            setCargando(true);
            consultar();
          }}
        >
          <Text style={styles.botonTexto}>Consultar</Text>
        </Pressable>
      </View>

      {error ? <Text style={styles.error}>{error}</Text> : null}

      <FlatList
        data={productos}
        keyExtractor={(item) => String(item.id)}
        refreshControl={
          <RefreshControl refreshing={refrescando} onRefresh={onRefresh} />
        }
        ListEmptyComponent={
          <Text style={styles.vacio}>Sin registros en la tabla productos.</Text>
        }
        contentContainerStyle={
          productos.length === 0 ? styles.listaVacia : undefined
        }
        renderItem={({ item }) => (
          <View style={styles.item}>
            <View style={styles.fila}>
              <Text style={styles.nombre}>{item.producto}</Text>
              <Text style={styles.precio}>
                ${Number(item.precio).toFixed(2)}
              </Text>
            </View>
            {item.descripcion ? (
              <Text style={styles.descripcion}>{item.descripcion}</Text>
            ) : null}
            <Text style={styles.id}>id: {item.id}</Text>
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
  boton: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
    backgroundColor: '#2563eb',
  },
  botonTexto: {
    color: '#fff',
    fontWeight: '600',
    fontSize: 13,
  },
  item: {
    backgroundColor: '#fff',
    borderRadius: 12,
    padding: 14,
    borderWidth: 1,
    borderColor: '#e5e7eb',
    marginBottom: 10,
  },
  fila: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    gap: 12,
  },
  nombre: {
    flex: 1,
    fontSize: 16,
    fontWeight: '700',
    color: '#111827',
  },
  precio: {
    fontSize: 16,
    fontWeight: '700',
    color: '#2563eb',
  },
  descripcion: {
    marginTop: 6,
    fontSize: 14,
    color: '#4b5563',
  },
  id: {
    marginTop: 8,
    fontSize: 12,
    color: '#9ca3af',
  },
  vacio: {
    textAlign: 'center',
    color: '#6b7280',
    paddingVertical: 24,
  },
  listaVacia: {
    flexGrow: 1,
    justifyContent: 'center',
  },
  error: {
    color: '#b91c1c',
    marginBottom: 8,
  },
  centro: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
  },
  hint: {
    color: '#6b7280',
  },
});
