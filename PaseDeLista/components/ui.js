import { useMemo, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { colors, iniciales, space } from '../lib/theme';

function normalizar(s) {
  return String(s ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

export function coincideBusqueda(texto, query) {
  const q = normalizar(query).trim();
  if (!q) return true;
  return normalizar(texto).includes(q);
}

export function Screen({ children, style }) {
  return <View style={[styles.screen, style]}>{children}</View>;
}

export function SectionLabel({ children, right }) {
  return (
    <View style={styles.sectionRow}>
      <Text style={styles.sectionLabel}>{children}</Text>
      {right}
    </View>
  );
}

export function Field({
  label,
  value,
  onChangeText,
  placeholder,
  multiline,
  ...rest
}) {
  return (
    <View style={styles.field}>
      {label ? <Text style={styles.fieldLabel}>{label}</Text> : null}
      <TextInput
        style={[styles.input, multiline && styles.inputMulti]}
        value={value}
        onChangeText={onChangeText}
        placeholder={placeholder}
        placeholderTextColor={colors.inkSoft}
        multiline={multiline}
        {...rest}
      />
    </View>
  );
}

export function PrimaryButton({ title, onPress, loading, disabled, style }) {
  return (
    <Pressable
      style={[
        styles.btnPrimary,
        (loading || disabled) && styles.btnDisabled,
        style,
      ]}
      onPress={onPress}
      disabled={loading || disabled}
    >
      {loading ? (
        <ActivityIndicator color="#fff" />
      ) : (
        <Text style={styles.btnPrimaryText}>{title}</Text>
      )}
    </Pressable>
  );
}

export function GhostButton({ title, onPress, danger }) {
  return (
    <Pressable style={styles.btnGhost} onPress={onPress}>
      <Text style={[styles.btnGhostText, danger && styles.btnDangerText]}>
        {title}
      </Text>
    </Pressable>
  );
}

export function ChipRow({ children }) {
  return <View style={styles.chipRow}>{children}</View>;
}

export function Chip({ label, selected, onPress }) {
  return (
    <Pressable
      style={[styles.chip, selected && styles.chipOn]}
      onPress={onPress}
    >
      <Text style={[styles.chipText, selected && styles.chipTextOn]}>{label}</Text>
    </Pressable>
  );
}

export function Avatar({ name, tone = 'brand' }) {
  const bg =
    tone === 'ok'
      ? colors.okSoft
      : tone === 'bad'
        ? colors.badSoft
        : tone === 'warn'
          ? colors.warnSoft
          : colors.brandSoft;
  const fg =
    tone === 'ok'
      ? colors.ok
      : tone === 'bad'
        ? colors.bad
        : tone === 'warn'
          ? colors.warn
          : colors.brand;
  return (
    <View style={[styles.avatar, { backgroundColor: bg }]}>
      <Text style={[styles.avatarText, { color: fg }]}>{iniciales(name)}</Text>
    </View>
  );
}

export function ListCard({ children, style, full }) {
  return (
    <View style={[styles.listCard, full && styles.listCardFull, style]}>
      {children}
    </View>
  );
}

/** Barra superior de lista full-screen: título + acciones */
export function ListHeader({ title, children }) {
  return (
    <View style={styles.listHeader}>
      <Text style={styles.listHeaderTitle}>{title}</Text>
      <View style={styles.listHeaderActions}>{children}</View>
    </View>
  );
}

export function SearchBar({ value, onChangeText, placeholder = 'Buscar…' }) {
  return (
    <View style={styles.searchWrap}>
      <TextInput
        style={styles.searchInput}
        value={value}
        onChangeText={onChangeText}
        placeholder={placeholder}
        placeholderTextColor={colors.inkSoft}
        autoCorrect={false}
        clearButtonMode="while-editing"
      />
    </View>
  );
}

/**
 * Buscador con autocompletado de clases.
 * value: 'todos' | number | null
 * allowAll: muestra opción "Todos"
 */
export function ClassPicker({
  clases = [],
  value,
  onChange,
  allowAll = false,
  placeholder = 'Buscar clase…',
}) {
  const [query, setQuery] = useState('');
  const [abierto, setAbierto] = useState(false);

  const etiqueta =
    value === 'todos'
      ? 'Todos'
      : clases.find((c) => c.id === value)?.nombre ?? '';

  const sugerencias = useMemo(() => {
    const q = normalizar(query).trim();
    const base = !q
      ? clases
      : clases.filter((c) => normalizar(c.nombre).includes(q));
    return base.slice(0, 8);
  }, [clases, query]);

  const elegir = (next) => {
    onChange?.(next);
    setQuery('');
    setAbierto(false);
  };

  return (
    <View style={styles.pickerRoot}>
      <TextInput
        style={styles.searchInput}
        value={abierto ? query : etiqueta}
        onChangeText={(t) => {
          setQuery(t);
          setAbierto(true);
        }}
        onFocus={() => {
          setQuery('');
          setAbierto(true);
        }}
        placeholder={placeholder}
        placeholderTextColor={colors.inkSoft}
        autoCorrect={false}
      />
      {abierto ? (
        <View style={styles.suggestBox}>
          {allowAll ? (
            <Pressable style={styles.suggestRow} onPress={() => elegir('todos')}>
              <Text style={styles.suggestTextStrong}>Todos</Text>
            </Pressable>
          ) : null}
          {sugerencias.map((c) => (
            <Pressable
              key={c.id}
              style={styles.suggestRow}
              onPress={() => elegir(c.id)}
            >
              <Text style={styles.suggestText}>{c.nombre}</Text>
            </Pressable>
          ))}
          {sugerencias.length === 0 ? (
            <View style={styles.suggestRow}>
              <Text style={styles.suggestMuted}>Sin coincidencias</Text>
            </View>
          ) : null}
          <Pressable style={styles.suggestRow} onPress={() => setAbierto(false)}>
            <Text style={styles.suggestMuted}>Cerrar</Text>
          </Pressable>
        </View>
      ) : null}
    </View>
  );
}

/** Botón flotante + (esquina inferior derecha) */
export function Fab({ label = '+', onPress, disabled }) {
  return (
    <Pressable
      style={[styles.fab, disabled && styles.btnDisabled]}
      onPress={onPress}
      disabled={disabled}
      accessibilityRole="button"
      accessibilityLabel={label === '+' ? 'Agregar' : label}
    >
      <Text style={styles.fabText}>{label}</Text>
    </Pressable>
  );
}

/**
 * Formulario en pantalla propia (modal pageSheet).
 * footer: botones fijos abajo (Guardar, etc.)
 */
export function FormModal({ visible, title, onClose, children, footer }) {
  return (
    <Modal
      visible={visible}
      animationType="slide"
      presentationStyle="pageSheet"
      onRequestClose={onClose}
    >
      <KeyboardAvoidingView
        style={styles.modalRoot}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View style={styles.modalBar}>
          <Text style={styles.modalTitle} numberOfLines={1}>
            {title}
          </Text>
          <GhostButton title="Cerrar" onPress={onClose} />
        </View>
        <ScrollView
          keyboardShouldPersistTaps="handled"
          contentContainerStyle={styles.modalBody}
        >
          {children}
        </ScrollView>
        {footer ? <View style={styles.modalFooter}>{footer}</View> : null}
      </KeyboardAvoidingView>
    </Modal>
  );
}

export function ListRow({
  title,
  subtitle,
  avatarName,
  avatarTone,
  right,
  onPress,
  style,
}) {
  const Wrapper = onPress ? Pressable : View;
  return (
    <Wrapper style={[styles.row, style]} onPress={onPress}>
      {avatarName != null ? (
        <Avatar name={avatarName} tone={avatarTone} />
      ) : null}
      <View style={styles.rowBody}>
        <Text style={styles.rowTitle} numberOfLines={1}>
          {title}
        </Text>
        {subtitle ? (
          <Text style={styles.rowSub} numberOfLines={2}>
            {subtitle}
          </Text>
        ) : null}
      </View>
      {right}
    </Wrapper>
  );
}

export function EmptyState({ title, hint }) {
  return (
    <View style={styles.empty}>
      <Text style={styles.emptyTitle}>{title}</Text>
      {hint ? <Text style={styles.emptyHint}>{hint}</Text> : null}
    </View>
  );
}

export function Divider() {
  return <View style={styles.divider} />;
}

export function StatPill({ label, value, color }) {
  return (
    <View style={[styles.statPill, { borderColor: color }]}>
      <Text style={[styles.statValue, { color }]}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    gap: space.md,
  },
  sectionRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: space.xs,
  },
  sectionLabel: {
    fontSize: 12,
    fontWeight: '700',
    letterSpacing: 0.8,
    textTransform: 'uppercase',
    color: colors.inkMuted,
  },
  field: {
    gap: 6,
  },
  fieldLabel: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.inkMuted,
  },
  input: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
    borderRadius: 12,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 16,
    color: colors.ink,
  },
  inputMulti: {
    minHeight: 88,
    textAlignVertical: 'top',
  },
  btnPrimary: {
    backgroundColor: colors.brand,
    borderRadius: 12,
    paddingVertical: 14,
    alignItems: 'center',
  },
  btnDisabled: {
    opacity: 0.65,
  },
  btnPrimaryText: {
    color: '#fff',
    fontSize: 15,
    fontWeight: '700',
    letterSpacing: 0.2,
  },
  btnGhost: {
    paddingHorizontal: 12,
    paddingVertical: 10,
    justifyContent: 'center',
  },
  btnGhostText: {
    color: colors.brandMid,
    fontWeight: '700',
    fontSize: 14,
  },
  btnDangerText: {
    color: colors.bad,
  },
  chipRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  chip: {
    paddingVertical: 8,
    paddingHorizontal: 14,
    borderRadius: 20,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
  },
  chipOn: {
    backgroundColor: colors.brand,
    borderColor: colors.brand,
  },
  chipText: {
    color: colors.inkMuted,
    fontWeight: '600',
    fontSize: 13,
  },
  chipTextOn: {
    color: '#fff',
  },
  avatar: {
    width: 42,
    height: 42,
    borderRadius: 21,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontWeight: '800',
    fontSize: 13,
    letterSpacing: 0.4,
  },
  listCard: {
    backgroundColor: colors.surface,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: colors.line,
    overflow: 'hidden',
  },
  listCardFull: {
    flex: 1,
    borderRadius: 0,
    borderWidth: 0,
    backgroundColor: colors.surface,
  },
  listHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: space.xl,
    paddingVertical: space.sm,
    backgroundColor: colors.bg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  listHeaderTitle: {
    fontSize: 18,
    fontWeight: '800',
    color: colors.ink,
    flex: 1,
  },
  listHeaderActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 2,
  },
  searchWrap: {
    paddingHorizontal: space.xl,
    paddingVertical: space.sm,
    backgroundColor: colors.bg,
  },
  searchInput: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
    borderRadius: 12,
    paddingHorizontal: 14,
    paddingVertical: 11,
    fontSize: 16,
    color: colors.ink,
  },
  pickerRoot: {
    paddingHorizontal: space.xl,
    paddingVertical: space.sm,
    backgroundColor: colors.bg,
    zIndex: 20,
  },
  suggestBox: {
    marginTop: 6,
    backgroundColor: colors.surface,
    borderRadius: 12,
    borderWidth: 1,
    borderColor: colors.line,
    overflow: 'hidden',
  },
  suggestRow: {
    paddingHorizontal: 14,
    paddingVertical: 12,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  suggestText: {
    fontSize: 15,
    color: colors.ink,
    fontWeight: '600',
  },
  suggestTextStrong: {
    fontSize: 15,
    color: colors.brand,
    fontWeight: '800',
  },
  suggestMuted: {
    fontSize: 14,
    color: colors.inkMuted,
    fontWeight: '600',
  },
  fab: {
    position: 'absolute',
    right: 20,
    bottom: 24,
    minWidth: 56,
    height: 56,
    borderRadius: 28,
    backgroundColor: colors.accent,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 18,
    shadowColor: '#000',
    shadowOpacity: 0.18,
    shadowRadius: 8,
    shadowOffset: { width: 0, height: 4 },
    elevation: 5,
  },
  fabText: {
    color: '#fff',
    fontSize: 28,
    fontWeight: '700',
    marginTop: -2,
  },
  modalRoot: {
    flex: 1,
    backgroundColor: colors.bg,
    paddingTop: Platform.OS === 'ios' ? 8 : 36,
  },
  modalBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: space.md,
    paddingBottom: space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
  },
  modalTitle: {
    flex: 1,
    fontSize: 20,
    fontWeight: '800',
    color: colors.ink,
    letterSpacing: -0.3,
  },
  modalBody: {
    paddingHorizontal: space.xl,
    paddingTop: space.lg,
    paddingBottom: 24,
    gap: space.md,
  },
  modalFooter: {
    paddingHorizontal: space.xl,
    paddingTop: space.md,
    paddingBottom: Platform.OS === 'ios' ? 28 : 16,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: colors.line,
    backgroundColor: colors.surface,
    gap: space.sm,
  },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingHorizontal: 16,
    paddingVertical: 16,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: colors.line,
    backgroundColor: colors.surface,
  },
  rowBody: {
    flex: 1,
    gap: 2,
  },
  rowTitle: {
    fontSize: 16,
    fontWeight: '600',
    color: colors.ink,
  },
  rowSub: {
    fontSize: 13,
    color: colors.inkMuted,
  },
  empty: {
    flexGrow: 1,
    justifyContent: 'center',
    paddingVertical: 48,
    paddingHorizontal: 28,
    alignItems: 'center',
    gap: 8,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: colors.ink,
  },
  emptyHint: {
    fontSize: 14,
    color: colors.inkMuted,
    textAlign: 'center',
    lineHeight: 20,
  },
  divider: {
    height: StyleSheet.hairlineWidth,
    backgroundColor: colors.line,
  },
  statPill: {
    flex: 1,
    borderWidth: 1.5,
    borderRadius: 12,
    paddingVertical: 10,
    alignItems: 'center',
    backgroundColor: colors.surface,
  },
  statValue: {
    fontSize: 18,
    fontWeight: '800',
  },
  statLabel: {
    fontSize: 11,
    fontWeight: '600',
    color: colors.inkMuted,
    marginTop: 2,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
  },
});
