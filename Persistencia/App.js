import { useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import CrearProducto from './components/CrearProducto';
import ConsultaProductos from './components/ConsultaProductos';
import ActualizarProducto from './components/ActualizarProducto';
import EliminarProducto from './components/EliminarProducto';
import { probarConexion } from './lib/supabase';

const TABS = [
  { id: 'crear', label: 'CREATE' },
  { id: 'consulta', label: 'READ' },
  { id: 'actualizar', label: 'UPDATE' },
  { id: 'eliminar', label: 'DELETE' },
];

export default function App() {
  const [estado, setEstado] = useState('Probando conexión...');
  const [vista, setVista] = useState('crear');

  useEffect(() => {
    (async () => {
      const resultado = await probarConexion();
      setEstado(resultado.ok ? resultado.mensaje : `Error: ${resultado.mensaje}`);
    })();
  }, []);

  return (
    <View style={styles.safe}>
      <View style={styles.container}>
        <Text style={styles.titulo}>Persistencia — Productos</Text>
        <Text style={styles.estado}>{estado}</Text>

        <View style={styles.tabsWrap}>
          {TABS.map((tab) => (
            <Pressable
              key={tab.id}
              style={[styles.tab, vista === tab.id && styles.tabActiva]}
              onPress={() => setVista(tab.id)}
            >
              <Text
                style={[
                  styles.tabTexto,
                  vista === tab.id && styles.tabTextoActivo,
                ]}
              >
                {tab.label}
              </Text>
            </Pressable>
          ))}
        </View>

        {vista === 'crear' ? <CrearProducto /> : null}
        {vista === 'consulta' ? <ConsultaProductos /> : null}
        {vista === 'actualizar' ? <ActualizarProducto /> : null}
        {vista === 'eliminar' ? <EliminarProducto /> : null}

        <StatusBar style="auto" />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  safe: {
    flex: 1,
    backgroundColor: '#f3f4f6',
    paddingTop: 48,
  },
  container: {
    flex: 1,
    paddingHorizontal: 20,
    paddingBottom: 20,
    gap: 16,
  },
  titulo: {
    fontSize: 22,
    fontWeight: '700',
  },
  estado: {
    fontSize: 14,
    color: '#374151',
  },
  tabsWrap: {
    flexDirection: 'row',
    alignSelf: 'flex-start',
    backgroundColor: '#e5e7eb',
    borderRadius: 8,
    padding: 3,
    gap: 3,
  },
  tab: {
    paddingVertical: 6,
    paddingHorizontal: 10,
    borderRadius: 6,
    alignItems: 'center',
  },
  tabActiva: {
    backgroundColor: '#fff',
  },
  tabTexto: {
    fontWeight: '600',
    color: '#6b7280',
    fontSize: 12,
  },
  tabTextoActivo: {
    color: '#2563eb',
  },
});
