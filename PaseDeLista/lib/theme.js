export const colors = {
  bg: '#F0F2F5',
  surface: '#FFFFFF',
  ink: '#0F172A',
  inkMuted: '#64748B',
  inkSoft: '#94A3B8',
  line: '#E2E8F0',
  lineStrong: '#CBD5E1',
  brand: '#0F4C5C',
  brandSoft: '#E6F0F2',
  brandMid: '#1A6B7C',
  accent: '#E36414',
  ok: '#15803D',
  okSoft: '#DCFCE7',
  bad: '#B91C1C',
  badSoft: '#FEE2E2',
  warn: '#A16207',
  warnSoft: '#FEF3C7',
};

export const space = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 20,
  xxl: 28,
};

export function iniciales(nombre = '') {
  const parts = String(nombre).trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[1][0]).toUpperCase();
}
