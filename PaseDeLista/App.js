import { useCallback, useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import Clases from './components/Clases';
import Alumnos from './components/Alumnos';
import PaseAsistencia from './components/PaseAsistencia';
import Anotaciones from './components/Anotaciones';
import { initDb } from './lib/db';
import { colors, space } from './lib/theme';

const TABS = [
  { id: 'asistencia', label: 'Lista' },
  { id: 'alumnos', label: 'Alumnos' },
  { id: 'clases', label: 'Clases' },
  { id: 'anotaciones', label: 'Notas' },
];

export default function App() {
  const [vista, setVista] = useState('asistencia');
  const [paseActivo, setPaseActivo] = useState(false);

  const onSesionActivaChange = useCallback((activo) => {
    setPaseActivo(Boolean(activo));
  }, []);

  useEffect(() => {
    initDb().catch(() => {});
  }, []);

  return (
    <View style={[styles.safe, paseActivo && styles.safeFocus]}>
      {!paseActivo ? (
        <View style={styles.chrome}>
          <Text style={styles.titulo}>Pase de Lista</Text>
          <View style={styles.tabsWrap}>
            {TABS.map((tab) => {
              const on = vista === tab.id;
              return (
                <Pressable
                  key={tab.id}
                  style={[styles.tab, on && styles.tabActiva]}
                  onPress={() => setVista(tab.id)}
                >
                  <Text style={[styles.tabTexto, on && styles.tabTextoActivo]}>
                    {tab.label}
                  </Text>
                </Pressable>
              );
            })}
          </View>
        </View>
      ) : null}

      <View style={[styles.body, paseActivo && styles.bodyFocus]}>
        <View
          style={[
            styles.pane,
            vista === 'asistencia' ? styles.paneVisible : styles.paneHidden,
          ]}
        >
          <PaseAsistencia onSesionActivaChange={onSesionActivaChange} />
        </View>

        {!paseActivo ? (
          <>
            <View
              style={[
                styles.pane,
                vista === 'clases' ? styles.paneVisible : styles.paneHidden,
              ]}
            >
              <Clases />
            </View>
            <View
              style={[
                styles.pane,
                vista === 'alumnos' ? styles.paneVisible : styles.paneHidden,
              ]}
            >
              <Alumnos />
            </View>
            <View
              style={[
                styles.pane,
                vista === 'anotaciones' ? styles.paneVisible : styles.paneHidden,
              ]}
            >
              <Anotaciones />
            </View>
          </>
        ) : null}
      </View>

      <StatusBar style="dark" />
    </View>
  );
}

const styles = StyleSheet.create({
  safe: {
    flex: 1,
    backgroundColor: colors.bg,
    paddingTop: 52,
  },
  safeFocus: {
    paddingTop: 48,
  },
  chrome: {
    gap: space.sm,
    paddingBottom: space.sm,
    paddingHorizontal: space.xl,
  },
  titulo: {
    fontSize: 26,
    fontWeight: '800',
    color: colors.ink,
    letterSpacing: -0.4,
  },
  tabsWrap: {
    flexDirection: 'row',
    backgroundColor: colors.surface,
    borderRadius: 14,
    padding: 4,
    borderWidth: 1,
    borderColor: colors.line,
    gap: 2,
  },
  tab: {
    flex: 1,
    paddingVertical: 10,
    borderRadius: 10,
    alignItems: 'center',
  },
  tabActiva: {
    backgroundColor: colors.brand,
  },
  tabTexto: {
    fontWeight: '700',
    color: colors.inkMuted,
    fontSize: 13,
  },
  tabTextoActivo: {
    color: '#fff',
  },
  body: {
    flex: 1,
  },
  bodyFocus: {
    paddingTop: 0,
  },
  pane: {
    flex: 1,
  },
  paneVisible: {
    flex: 1,
  },
  paneHidden: {
    display: 'none',
    flex: 0,
    height: 0,
  },
});
