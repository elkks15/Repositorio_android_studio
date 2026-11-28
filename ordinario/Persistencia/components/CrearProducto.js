import { useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { supabase } from '../lib/supabase';

export default function CrearProducto({ onCreado }) {
  const [producto, setProducto] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [precio, setPrecio] = useState('');
  const [guardando, setGuardando] = useState(false);

  const insertar = async () => {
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
    const { error } = await supabase.from('productos').insert({
      producto: nombre,
      descripcion: descripcion.trim(),
      precio: precioNum,
    });
    setGuardando(false);

    if (error) {
      Alert.alert('Error al insertar', error.message);
      return;
    }

    setProducto('');
    setDescripcion('');
    setPrecio('');
    Alert.alert('Listo', 'Producto insertado. Revísalo en Supabase.');
    onCreado?.();
  };

  return (
    <View style={styles.caja}>
      <Text style={styles.titulo}>Crear producto</Text>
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
        onPress={insertar}
        disabled={guardando}
      >
        {guardando ? (
          <ActivityIndicator color="#fff" />
        ) : (
          <Text style={styles.botonTexto}>Insertar</Text>
        )}
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  caja: {
    width: '100%',
    gap: 10,
  },
  titulo: {
    fontSize: 18,
    fontWeight: '600',
    marginBottom: 4,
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
    minHeight: 72,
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
});
