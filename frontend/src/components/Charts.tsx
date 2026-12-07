import { useState } from 'react';
import { Link } from 'react-router-dom';

// Gráficas sencillas sin librerías: una sola serie y un solo tono (brand),
// así que no hace falta leyenda; el título de la tarjeta nombra la serie.

const dayLabel = new Intl.DateTimeFormat('es-ES', { day: 'numeric', month: 'short' });
const dayLong = new Intl.DateTimeFormat('es-ES', { weekday: 'long', day: 'numeric', month: 'long' });

/** "2026-12-06" -> Date en hora local (new Date("2026-12-06") sería UTC) */
const parseDay = (iso: string) => {
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d);
};

const capitalize = (s: string) => s.charAt(0).toUpperCase() + s.slice(1);
const plural = (n: number) => `${n} ${n === 1 ? 'incidencia' : 'incidencias'}`;

/** Redondea el máximo del eje hacia arriba a un número "redondo" */
function niceMax(value: number) {
  const step = value <= 5 ? 1 : value <= 10 ? 2 : value <= 50 ? 5 : value <= 100 ? 10 : 10 ** Math.floor(Math.log10(value));
  return Math.max(Math.ceil(value / step) * step, 1);
}

export function DailyBarChart({ data, linkFor }: { data: { date: string; count: number }[]; linkFor: (date: string) => string }) {
  const [hover, setHover] = useState<number | null>(null);
  const max = niceMax(Math.max(...data.map((d) => d.count), 0));
  const labelEvery = data.length <= 7 ? 1 : data.length <= 14 ? 2 : 5;
  const total = data.reduce((s, d) => s + d.count, 0);

  return (
    <figure>
      <div className="flex h-60 gap-3">
        {/* Eje Y: solo el máximo y el cero, en gris */}
        <div className="flex flex-col justify-between pb-6 text-right text-[11px] tabular-nums text-slate-400">
          <span>{max}</span>
          <span>0</span>
        </div>
        <div className="relative flex-1">
          <div className="absolute inset-x-0 top-0 border-t border-dashed border-slate-200" />
          <div className="absolute inset-x-0 bottom-6 border-t border-slate-300" />
          <div className="absolute inset-x-0 bottom-6 top-0 flex items-end gap-[2px]" role="img" aria-label={`Incidencias por día: ${total} en ${data.length} días`}>
            {data.map((d, i) => (
              <Link
                key={d.date}
                to={linkFor(d.date)}
                onMouseEnter={() => setHover(i)}
                onMouseLeave={() => setHover(null)}
                onFocus={() => setHover(i)}
                onBlur={() => setHover(null)}
                className="group relative flex h-full flex-1 items-end focus:outline-none"
                aria-label={`${dayLong.format(parseDay(d.date))}: ${plural(d.count)}`}
              >
                <div
                  className={`mx-auto w-3/5 max-w-[28px] rounded-t ${hover === i ? 'bg-brand-700' : 'bg-brand-500'} transition-colors`}
                  style={{ height: d.count ? `${(d.count / max) * 100}%` : 0, minHeight: d.count ? 3 : 0 }}
                />
              </Link>
            ))}
          </div>
          {/* Etiquetas del eje X */}
          <div className="absolute inset-x-0 bottom-0 h-5 text-[11px] text-slate-400" aria-hidden>
            {data.map((d, i) =>
              (data.length - 1 - i) % labelEvery === 0 ? (
                <span
                  key={d.date}
                  className="absolute -translate-x-1/2 whitespace-nowrap"
                  style={{ left: `${((i + 0.5) / data.length) * 100}%` }}
                >
                  {dayLabel.format(parseDay(d.date))}
                </span>
              ) : null,
            )}
          </div>
          {hover !== null && (
            <div
              className="pointer-events-none absolute -top-2 z-10 -translate-x-1/2 -translate-y-full whitespace-nowrap rounded-md bg-slate-900 px-2.5 py-1.5 text-xs text-white shadow-lg"
              style={{ left: `${((hover + 0.5) / data.length) * 100}%` }}
            >
              {capitalize(dayLong.format(parseDay(data[hover].date)))}
              <span className="ml-2 font-semibold tabular-nums">{plural(data[hover].count)}</span>
            </div>
          )}
        </div>
      </div>
      {/* Versión en tabla para lectores de pantalla */}
      <table className="sr-only">
        <caption>Incidencias registradas por día</caption>
        <tbody>
          {data.map((d) => (
            <tr key={d.date}>
              <th>{d.date}</th>
              <td>{d.count}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </figure>
  );
}

/** Barras horizontales con el valor escrito (y un detalle opcional debajo); sin enlaces */
export function BarList({ items, empty = 'Sin datos en este periodo.' }: { items: { key: string; label: string; value: number; detail?: string; muted?: boolean }[]; empty?: string }) {
  const max = Math.max(...items.map((i) => i.value), 1);
  if (items.length === 0 || items.every((i) => i.value === 0)) return <p className="py-8 text-center text-sm text-slate-500">{empty}</p>;
  return (
    <ul className="space-y-2.5">
      {items.map((item) => (
        <li key={item.key}>
          <div className="flex items-baseline justify-between gap-3 text-sm">
            <span className={item.muted ? 'truncate text-slate-400' : 'truncate text-slate-700'}>{item.label}</span>
            <span className="font-medium tabular-nums text-slate-900">{item.value}</span>
          </div>
          <div className="mt-1 h-1.5 rounded-full bg-slate-100">
            <div className={`h-full rounded-full ${item.muted ? 'bg-slate-300' : 'bg-brand-500'}`} style={{ width: `${(item.value / max) * 100}%` }} />
          </div>
          {item.detail && <p className="mt-0.5 text-xs text-slate-400">{item.detail}</p>}
        </li>
      ))}
    </ul>
  );
}

/** Columnas verticales con etiqueta debajo (horas del día, días de la semana) */
export function ColumnChart({ data, unit = 'hurtos' }: { data: { label: string; value: number }[]; unit?: string }) {
  const [hover, setHover] = useState<number | null>(null);
  const max = niceMax(Math.max(...data.map((d) => d.value), 0));
  const labelEvery = data.length > 12 ? 3 : 1;
  return (
    <figure>
      <div className="flex h-40 gap-3">
        <div className="flex flex-col justify-between pb-5 text-right text-[11px] tabular-nums text-slate-400">
          <span>{max}</span>
          <span>0</span>
        </div>
        <div className="relative flex-1">
          <div className="absolute inset-x-0 top-0 border-t border-dashed border-slate-200" />
          <div className="absolute inset-x-0 bottom-5 border-t border-slate-300" />
          <div className="absolute inset-x-0 bottom-5 top-0 flex items-end gap-[2px]" role="img" aria-label={data.map((d) => `${d.label}: ${d.value}`).join(', ')}>
            {data.map((d, i) => (
              <div key={d.label} className="relative flex h-full flex-1 items-end" onMouseEnter={() => setHover(i)} onMouseLeave={() => setHover(null)}>
                <div
                  className={`mx-auto w-3/5 max-w-[28px] rounded-t ${hover === i ? 'bg-brand-700' : 'bg-brand-500'}`}
                  style={{ height: d.value ? `${(d.value / max) * 100}%` : 0, minHeight: d.value ? 3 : 0 }}
                />
              </div>
            ))}
          </div>
          <div className="absolute inset-x-0 bottom-0 h-4 text-[11px] text-slate-400" aria-hidden>
            {data.map((d, i) =>
              i % labelEvery === 0 ? (
                <span key={d.label} className="absolute -translate-x-1/2 whitespace-nowrap" style={{ left: `${((i + 0.5) / data.length) * 100}%` }}>
                  {d.label}
                </span>
              ) : null,
            )}
          </div>
          {hover !== null && (
            <div
              className="pointer-events-none absolute -top-2 z-10 -translate-x-1/2 -translate-y-full whitespace-nowrap rounded-md bg-slate-900 px-2.5 py-1.5 text-xs text-white shadow-lg"
              style={{ left: `${((hover + 0.5) / data.length) * 100}%` }}
            >
              {data[hover].label}
              <span className="ml-2 font-semibold tabular-nums">
                {data[hover].value} {unit}
              </span>
            </div>
          )}
        </div>
      </div>
    </figure>
  );
}

/** Ranking horizontal con el valor escrito al lado (sin necesidad de tooltip) */
export function RankingBars({ items }: { items: { key: string; label: string; count: number; to: string }[] }) {
  const max = Math.max(...items.map((i) => i.count), 1);
  return (
    <ul className="space-y-1">
      {items.map((item) => (
        <li key={item.key}>
          <Link to={item.to} className="group block rounded-md px-2 py-1.5 hover:bg-slate-50">
            <div className="flex items-baseline justify-between gap-3 text-sm">
              <span className="truncate text-slate-700 group-hover:text-slate-900">{item.label}</span>
              <span className="font-medium tabular-nums text-slate-900">{item.count}</span>
            </div>
            <div className="mt-1.5 h-1.5 rounded-full bg-slate-100">
              <div className="h-full rounded-full bg-brand-500 group-hover:bg-brand-700" style={{ width: `${(item.count / max) * 100}%` }} />
            </div>
          </Link>
        </li>
      ))}
    </ul>
  );
}
