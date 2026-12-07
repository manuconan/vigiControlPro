import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { AlertTriangle, Check as CheckIcon, CheckCheck, Send } from 'lucide-react';
import clsx from 'clsx';
import { handoverApi } from '../api/endpoints';
import type { HandoverNote } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, SearchInput } from '../components/Filters';
import { Badge } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Textarea } from '../components/ui/Form';
import { Check, DeleteButton } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination } from '../components/ui/Table';
import { formatDateTime, formatRelative } from '../lib/format';
import { useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const INVALIDATE = ['handover', 'alerts'];
const FLAGS = { unread: 'Sin leer', important: 'Importantes' };

export function HandoverPage() {
  const { isManager } = useAuth();
  const list = useListParams([], 'createdAt,desc');
  const [content, setContent] = useState('');
  const [important, setImportant] = useState(false);
  const [deleting, setDeleting] = useState<HandoverNote | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['handover', 'list', list.query],
    queryFn: () => handoverApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const create = useApiMutation(() => handoverApi.create(content.trim(), important), {
    invalidate: INVALIDATE,
    success: 'Novedad publicada',
    onSuccess: () => {
      setContent('');
      setImportant(false);
    },
  });
  const markRead = useApiMutation((id: number) => handoverApi.markRead(id), { invalidate: INVALIDATE });
  const markAll = useApiMutation(() => handoverApi.markAllRead(), { invalidate: INVALIDATE, success: 'Todo marcado como leído' });
  const remove = useApiMutation((id: number) => handoverApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Novedad eliminada',
    onSuccess: () => setDeleting(null),
  });

  const flags = (['unread', 'important'] as const).filter((k) => list.get(k) === 'true');

  return (
    <>
      <PageHeader
        title="Libro de relevo"
        description="Novedades que el turno saliente deja al entrante. Cada uno marca lo que ha leído."
        actions={
          <Button variant="secondary" onClick={() => markAll.mutate()} loading={markAll.isPending}>
            <CheckCheck className="h-4 w-4" /> Marcar todo como leído
          </Button>
        }
      />

      <Card className="mb-6 p-4">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (content.trim()) create.mutate();
          }}
          className="space-y-3"
        >
          <label htmlFor="ho-content" className="block text-sm font-medium text-slate-700">
            Nueva novedad para el siguiente turno
          </label>
          <Textarea
            id="ho-content"
            maxLength={2000}
            value={content}
            onChange={(e) => setContent(e.target.value)}
            placeholder="Ej.: La puerta de emergencia 3 queda abierta por obra hasta mañana. Llaves del almacén las tiene Juan (mantenimiento)…"
          />
          <div className="flex flex-wrap items-center justify-between gap-3">
            <Check checked={important} onChange={setImportant} label="Importante (se destaca en el panel de todos)" />
            <Button type="submit" loading={create.isPending} disabled={!content.trim()}>
              <Send className="h-4 w-4" /> Publicar
            </Button>
          </div>
        </form>
      </Card>

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-3">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar en las novedades…" />
            </div>
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <ChipGroup label="Mostrar" options={FLAGS} selected={flags} onToggle={(k) => list.setFilters({ [k]: list.get(k) ? null : 'true' })} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title={list.get('unread') ? 'Lo tienes todo leído' : 'No hay novedades'} description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Escribe la primera arriba.'} />
        ) : (
          <>
            <ul className={clsx('divide-y divide-slate-100 transition-opacity', isFetching && 'opacity-60')}>
              {data.content.map((note) => {
                const unread = !note.readByMe && !note.mine;
                return (
                  <li key={note.id} className={clsx('flex gap-4 px-4 py-4', unread && 'bg-amber-50/50', note.important && 'border-l-4 border-red-500')}>
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-slate-200 text-xs font-semibold uppercase text-slate-700">
                      {note.author.slice(0, 2)}
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2 text-sm">
                        <span className="font-medium text-slate-900">{note.author}</span>
                        <span className="text-slate-400" title={formatDateTime(note.createdAt)}>
                          {formatRelative(note.createdAt)} · {formatDateTime(note.createdAt)}
                        </span>
                        {note.important && (
                          <Badge tone="red">
                            <AlertTriangle className="h-3 w-3" /> Importante
                          </Badge>
                        )}
                        {unread && <Badge tone="amber">Sin leer</Badge>}
                      </div>
                      <p className="mt-1 whitespace-pre-wrap text-sm text-slate-700">{note.content}</p>
                      <p className="mt-2 text-xs text-slate-400">
                        {note.readers.length === 0
                          ? 'Nadie lo ha leído todavía'
                          : `Leído por: ${note.readers.map((r) => r.username).join(', ')}`}
                      </p>
                    </div>
                    <div className="flex shrink-0 items-start gap-1">
                      {unread && (
                        <Button size="sm" variant="secondary" onClick={() => markRead.mutate(note.id)} disabled={markRead.isPending}>
                          <CheckIcon className="h-3.5 w-3.5" /> Leído
                        </Button>
                      )}
                      {(note.mine || isManager) && <DeleteButton onClick={() => setDeleting(note)} />}
                    </div>
                  </li>
                );
              })}
            </ul>
            <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
          </>
        )}
      </Card>

      <ConfirmDialog
        open={!!deleting}
        title="Eliminar novedad"
        message="Se eliminará la novedad y sus lecturas."
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}
