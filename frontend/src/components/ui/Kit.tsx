// Piezas pequeñas compartidas por las pantallas de control (llaves, EPIs, visitas...)

import type { ReactNode } from 'react';
import { Pencil, Trash2 } from 'lucide-react';
import clsx from 'clsx';
import { Button } from './Button';
import { Modal } from './Modal';
import { FormError } from './Form';

/** Botones de icono para editar / borrar en las filas */
export function EditButton({ onClick, label = 'Editar' }: { onClick: () => void; label?: string }) {
  return (
    <Button size="sm" variant="ghost" onClick={onClick} aria-label={label} title={label}>
      <Pencil className="h-4 w-4" />
    </Button>
  );
}

export function DeleteButton({ onClick, label = 'Eliminar' }: { onClick: () => void; label?: string }) {
  return (
    <Button size="sm" variant="ghost" className="text-red-600 hover:bg-red-50 hover:text-red-700" onClick={onClick} aria-label={label} title={label}>
      <Trash2 className="h-4 w-4" />
    </Button>
  );
}

/** Pestañas simples (Inventario / Movimientos...) */
export function Tabs<T extends string>({ value, onChange, tabs }: { value: T; onChange: (v: T) => void; tabs: Record<T, ReactNode> }) {
  return (
    <div className="mb-4 flex gap-1 border-b border-slate-200" role="tablist">
      {(Object.keys(tabs) as T[]).map((key) => (
        <button
          key={key}
          role="tab"
          aria-selected={value === key}
          onClick={() => onChange(key)}
          className={clsx(
            '-mb-px border-b-2 px-4 py-2 text-sm font-medium transition-colors',
            value === key ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800',
          )}
        >
          {tabs[key]}
        </button>
      ))}
    </div>
  );
}

/** Modal con formulario: botón de enviar, cancelar y error del servidor */
export function FormModal({
  id,
  title,
  submitLabel,
  loading,
  error,
  onSubmit,
  onClose,
  children,
  danger,
}: {
  id: string;
  title: string;
  submitLabel: string;
  loading?: boolean;
  error?: string | null;
  onSubmit: () => void;
  onClose: () => void;
  children: ReactNode;
  danger?: boolean;
}) {
  return (
    <Modal
      open
      title={title}
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form={id} loading={loading} variant={danger ? 'danger' : 'primary'}>
            {submitLabel}
          </Button>
        </>
      }
    >
      <form
        id={id}
        className="space-y-4"
        onSubmit={(e) => {
          e.preventDefault();
          onSubmit();
        }}
      >
        <FormError message={error} />
        {children}
      </form>
    </Modal>
  );
}

/** Tarjeta de cifra para cabeceras de pantalla */
export function MiniStat({ label, value, tone = 'slate', hint }: { label: string; value: ReactNode; tone?: 'slate' | 'red' | 'amber' | 'green' | 'blue'; hint?: string }) {
  const colors = {
    slate: 'text-slate-900',
    red: 'text-red-600',
    amber: 'text-amber-600',
    green: 'text-emerald-600',
    blue: 'text-blue-600',
  };
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
      <p className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</p>
      <p className={clsx('mt-1 text-2xl font-semibold', colors[tone])}>{value}</p>
      {hint && <p className="mt-0.5 text-xs text-slate-500">{hint}</p>}
    </div>
  );
}

/** Opciones de un <select> a partir de un mapa de etiquetas */
export function Options({ labels, empty }: { labels: Record<string, string | undefined>; empty?: string }) {
  return (
    <>
      {empty !== undefined && <option value="">{empty}</option>}
      {Object.entries(labels).map(([k, v]) => (
        <option key={k} value={k}>
          {v}
        </option>
      ))}
    </>
  );
}

/** Casilla con texto */
export function Check({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label: string }) {
  return (
    <label className="flex items-center gap-2 text-sm text-slate-700">
      <input type="checkbox" checked={checked} onChange={(e) => onChange(e.target.checked)} className="h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-600" />
      {label}
    </label>
  );
}
