// El backend devuelve LocalDateTime sin zona ("2026-12-06T10:30:00"):
// el navegador lo interpreta como hora local, que es lo que queremos.

const dateTime = new Intl.DateTimeFormat('es-ES', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
});

const dateOnly = new Intl.DateTimeFormat('es-ES', { weekday: 'short', day: '2-digit', month: 'short' });
const timeOnly = new Intl.DateTimeFormat('es-ES', { hour: '2-digit', minute: '2-digit' });
const relative = new Intl.RelativeTimeFormat('es-ES', { numeric: 'auto' });

export function formatDateTime(value?: string | null): string {
  return value ? dateTime.format(new Date(value)) : '—';
}

export function formatDay(value: string): string {
  return dateOnly.format(new Date(value));
}

export function formatTime(value: string): string {
  return timeOnly.format(new Date(value));
}

export function formatRelative(value: string): string {
  const diffMinutes = Math.round((new Date(value).getTime() - Date.now()) / 60000);
  if (Math.abs(diffMinutes) < 60) return relative.format(diffMinutes, 'minute');
  const diffHours = Math.round(diffMinutes / 60);
  if (Math.abs(diffHours) < 24) return relative.format(diffHours, 'hour');
  return relative.format(Math.round(diffHours / 24), 'day');
}

/** yyyy-MM-dd en hora local (para filtros de fecha) */
export function isoDate(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

const dateShort = new Intl.DateTimeFormat('es-ES', { day: '2-digit', month: '2-digit', year: 'numeric' });
const money = new Intl.NumberFormat('es-ES', { style: 'currency', currency: 'EUR' });

/** LocalDate del backend ("2026-12-06") -> 06/12/2026, sin desfase de zona horaria */
export function formatDate(value?: string | null): string {
  if (!value) return '—';
  const [y, m, d] = value.slice(0, 10).split('-').map(Number);
  return dateShort.format(new Date(y, m - 1, d));
}

export function formatMoney(value?: number | null): string {
  return money.format(value ?? 0);
}

/** Fecha y hora actuales para <input type="datetime-local"> */
export function nowInput(): string {
  const d = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${isoDate(d)}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** Texto vacío -> null (para campos opcionales) */
export const orNull = (value: string): string | null => (value.trim() === '' ? null : value.trim());

/** Valor para <input type="datetime-local"> a partir del LocalDateTime del backend */
export function toDateTimeInput(value?: string | null): string {
  return value ? value.slice(0, 16) : '';
}
