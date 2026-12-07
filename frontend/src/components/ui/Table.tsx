import type { ReactNode } from 'react';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, Inbox } from 'lucide-react';
import clsx from 'clsx';
import type { Page } from '../../api/types';
import { Spinner } from './Spinner';

export function Card({ children, className }: { children: ReactNode; className?: string }) {
  return <div className={clsx('rounded-xl border border-slate-200 bg-white shadow-sm', className)}>{children}</div>;
}

export function PageHeader({ title, description, actions }: { title: string; description?: string; actions?: ReactNode }) {
  return (
    <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
      <div>
        <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
        {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
      </div>
      {actions && <div className="flex gap-2">{actions}</div>}
    </div>
  );
}

export function EmptyState({ title, description }: { title: string; description?: string }) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-14 text-center">
      <Inbox className="h-10 w-10 text-slate-300" />
      <p className="mt-3 text-sm font-medium text-slate-700">{title}</p>
      {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
    </div>
  );
}

export function LoadingRows() {
  return (
    <div className="flex justify-center py-14">
      <Spinner className="h-6 w-6" />
    </div>
  );
}

/** Cabecera de columna ordenable: "createdAt,desc" */
export function SortHeader({
  field,
  sort,
  onSort,
  children,
  className,
}: {
  field: string;
  sort: string;
  onSort: (sort: string) => void;
  children: ReactNode;
  className?: string;
}) {
  const [current, dir] = sort.split(',');
  const active = current === field;
  const Icon = !active ? ArrowUpDown : dir === 'asc' ? ArrowUp : ArrowDown;
  return (
    <th className={clsx('px-4 py-3', className)} aria-sort={active ? (dir === 'asc' ? 'ascending' : 'descending') : 'none'}>
      <button
        className={clsx('inline-flex items-center gap-1 uppercase tracking-wide hover:text-slate-900', active && 'text-slate-900')}
        onClick={() => onSort(`${field},${active && dir === 'desc' ? 'asc' : 'desc'}`)}
      >
        {children}
        <Icon className="h-3.5 w-3.5" />
      </button>
    </th>
  );
}

export const thClass = 'px-4 py-3';
export const tdClass = 'px-4 py-3 align-middle';

export function Pagination<T>({
  page,
  onPage,
  size,
  onSize,
}: {
  page: Page<T>;
  onPage: (page: number) => void;
  size: number;
  onSize: (size: number) => void;
}) {
  const from = page.totalElements === 0 ? 0 : page.page * page.size + 1;
  const to = Math.min((page.page + 1) * page.size, page.totalElements);

  return (
    <div className="flex flex-col gap-3 border-t border-slate-200 px-4 py-3 text-sm text-slate-600 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex items-center gap-3">
        <span>
          {from}–{to} de <strong className="font-medium text-slate-900">{page.totalElements}</strong>
        </span>
        <select
          value={size}
          onChange={(e) => onSize(Number(e.target.value))}
          className="rounded-md border-0 py-1 pl-2 pr-7 text-sm ring-1 ring-inset ring-slate-300"
          aria-label="Elementos por página"
        >
          {[10, 20, 50, 100].map((n) => (
            <option key={n} value={n}>
              {n} por página
            </option>
          ))}
        </select>
      </div>
      <div className="flex items-center gap-2">
        <span>
          Página {page.totalPages === 0 ? 0 : page.page + 1} de {page.totalPages}
        </span>
        <button
          className="rounded-md p-1.5 ring-1 ring-inset ring-slate-300 hover:bg-slate-50 disabled:opacity-40"
          onClick={() => onPage(page.page - 1)}
          disabled={page.first}
          aria-label="Página anterior"
        >
          <ChevronLeft className="h-4 w-4" />
        </button>
        <button
          className="rounded-md p-1.5 ring-1 ring-inset ring-slate-300 hover:bg-slate-50 disabled:opacity-40"
          onClick={() => onPage(page.page + 1)}
          disabled={page.last}
          aria-label="Página siguiente"
        >
          <ChevronRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
