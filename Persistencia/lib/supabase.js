import { createClient } from '@supabase/supabase-js';

const SUPABASE_URL = process.env.EXPO_PUBLIC_SUPABASE_URL;
const SUPABASE_ANON_KEY = process.env.EXPO_PUBLIC_SUPABASE_ANON_KEY;

export const supabase = createClient(
  SUPABASE_URL || 'https://placeholder.supabase.co',
  SUPABASE_ANON_KEY || 'placeholder'
);

export async function probarConexion() {
  if (!SUPABASE_URL || !SUPABASE_ANON_KEY) {
    return { ok: false, mensaje: 'Configura el archivo .env y reinicia Expo' };
  }

  const { data, error } = await supabase.from('productos').select('id').limit(1);
  if (error) {
    return { ok: false, mensaje: error.message };
  }
  return { ok: true, mensaje: `Conexión OK (${data?.length ?? 0} fila(s))` };
}
