import { useEffect, useState, type ReactNode } from 'react';
import { Search, X } from 'lucide-react';
import clsx from 'clsx';
import { inputClass } from './ui/Form';

export function FilterBar({ children, activeFilters, onClear }: { children: ReactNode; activeFilters: number; onClear: () => void }) {
  return (
    <div className="space-y-3 border-b border-slate-200 p-4">
      {children}
      {activeFilters > 0 && (
        <button onClick={onClear} className="inline-flex items-center gap-1 text-xs font-medium text-slate-500 hover:text-slate-800">
          <X className="h-3.5 w-3.5" /> Limpiar filtros ({activeFilters})
        </button>
      )}
    </div>
  );
}

/** Buscador con retardo para no lanzar una petición por cada tecla */
export function SearchInput({ value, onChange, placeholder }: { value: string; onChange: (v: string) => void; placeholder: string }) {
  const [text, setText] = useState(value);

  useEffect(() => setText(value), [value]);

  useEffect(() => {
    if (text === value) return;
    const t = setTimeout(() => onChange(text.trim()), 350);
    return () => clearTimeout(t);
  }, [text, value, onChange]);

  return (
    <div className="relative">
      <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
      <input
        type="search"
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder={placeholder}
        className={clsx(inputClass, 'pl-9')}
        aria-label={placeholder}
      />
    </div>
  );
}

/** Grupo de "chips" para filtros con varios valores (estado, prioridad...) */
export function ChipGroup<T extends string>({
  label,
  options,
  selected,
  onToggle,
}: {
  label: string;
  options: Record<T, string>;
  selected: string[];
  onToggle: (value: T) => void;
}) {
  return (
    <div className="flex flex-wrap items-center gap-1.5" role="group" aria-label={label}>
      <span className="mr-1 text-xs font-medium uppercase tracking-wide text-slate-500">{label}</span>
      {(Object.keys(options) as T[]).map((key) => {
        const active = selected.includes(key);
        return (
          <button
            key={key}
            onClick={() => onToggle(key)}
            aria-pressed={active}
            className={clsx(
              'rounded-full px-2.5 py-1 text-xs font-medium ring-1 ring-inset transition-colors',
              active ? 'bg-brand-600 text-white ring-brand-600' : 'bg-white text-slate-600 ring-slate-300 hover:bg-slate-50',
            )}
          >
            {options[key]}
          </button>
        );
      })}
    </div>
  );
}

export function FilterSelect({
  value,
  onChange,
  placeholder,
  options,
}: {
  value: string;
  onChange: (v: string) => void;
  placeholder: string;
  options: Record<string, string>;
}) {
  return (
    <select value={value} onChange={(e) => onChange(e.target.value)} className={inputClass} aria-label={placeholder}>
      <option value="">{placeholder}</option>
      {Object.entries(options).map(([k, v]) => (
        <option key={k} value={k}>
          {v}
        </option>
      ))}
    </select>
  );
}

export function DateRange({
  from,
  to,
  onChange,
}: {
  from: string;
  to: string;
  onChange: (from: string, to: string) => void;
}) {
  return (
    <div className="flex min-w-0 items-center gap-2">
      <input type="date" value={from} max={to || undefined} onChange={(e) => onChange(e.target.value, to)} className={clsx(inputClass, 'min-w-0 px-2')} aria-label="Desde" title="Desde" />
      <span className="text-slate-400">–</span>
      <input type="date" value={to} min={from || undefined} onChange={(e) => onChange(from, e.target.value)} className={clsx(inputClass, 'min-w-0 px-2')} aria-label="Hasta" title="Hasta" />
    </div>
  );
}
