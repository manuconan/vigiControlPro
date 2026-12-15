import { useEffect, useMemo, useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { LogOut, Plus, Search, X } from 'lucide-react';
import { visitsApi, workersApi } from '../api/endpoints';
import type { ContractorWorker, Visit, VisitorType } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../components/Filters';
import { Badge } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Select, Textarea } from '../components/ui/Form';
import { DeleteButton, EditButton, FormModal, Options } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { VISITOR_TYPE_LABEL } from '../lib/labels';
import { formatDate, formatDateTime, formatRelative, formatTime } from '../lib/format';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const MULTI = ['type'];
const INVALIDATE = ['visits', 'alerts'];
const INSIDE_OPTIONS = { true: 'Dentro ahora', false: 'Ya han salido' };
const AUTO_CLOSED_OPTIONS = { true: 'Salida no registrada', false: 'Salida registrada' };

export function VisitsPage() {
  const { isManager } = useAuth();
  // Por defecto se ve quién está dentro ahora mismo (lo más útil en el puesto)
  const defaults = useMemo(() => ({ inside: 'true' }), []);
  const list = useListParams(MULTI, 'enteredAt,desc', defaults);
  const inside = list.get('inside');

  const [editing, setEditing] = useState<Visit | 'new' | null>(null);
  const [leaving, setLeaving] = useState<Visit | null>(null);
  const [deleting, setDeleting] = useState<Visit | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['visits', 'list', list.query],
    queryFn: () => visitsApi.search({ ...list.query, inside: inside === 'all' ? null : inside }),
    placeholderData: keepPreviousData,
  });

  const exit = useApiMutation((v: Visit) => visitsApi.exit(v.id), {
    invalidate: INVALIDATE,
    success: (_d, v) => `Salida de ${v.visitorName} registrada`,
    onSuccess: () => setLeaving(null),
  });
  const remove = useApiMutation((id: number) => visitsApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Registro eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Contratas y visitas"
        description="Entradas y salidas de contratas, transportistas y visitas: quién está dentro ahora mismo."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Registrar entrada
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-5">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Nombre, DNI, empresa, matrícula, tarjeta…" />
            </div>
            <FilterSelect value={inside === 'all' ? '' : inside} onChange={(v) => list.setFilters({ inside: v || 'all' })} placeholder="Todas (dentro y fuera)" options={INSIDE_OPTIONS} />
            <FilterSelect
              value={list.get('autoClosed')}
              onChange={(autoClosed) => list.setFilters(autoClosed === 'true' ? { autoClosed, inside: 'all' } : { autoClosed })}
              placeholder="Cualquier salida"
              options={AUTO_CLOSED_OPTIONS}
            />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <ChipGroup label="Tipo" options={VISITOR_TYPE_LABEL} selected={list.getAll('type')} onToggle={(v) => list.toggle('type', v)} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState
            title={inside === 'true' && !list.get('q') ? 'No hay nadie dentro ahora mismo' : 'No hay registros'}
            description={inside === 'true' ? 'Cambia el filtro a «Todas» para ver el historial.' : 'Prueba a quitar algún filtro.'}
          />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="visitorName" sort={list.sort} onSort={list.setSort}>
                      Persona
                    </SortHeader>
                    <SortHeader field="company" sort={list.sort} onSort={list.setSort}>
                      Empresa
                    </SortHeader>
                    <th className={thClass}>Motivo</th>
                    <th className={thClass}>Tarjeta / vehículo</th>
                    <SortHeader field="enteredAt" sort={list.sort} onSort={list.setSort}>
                      Entrada
                    </SortHeader>
                    <SortHeader field="exitedAt" sort={list.sort} onSort={list.setSort}>
                      Salida
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((v) => (
                    <tr key={v.id} className="hover:bg-slate-50">
                      <td className={tdClass}>
                        <p className="font-medium text-slate-900">{v.visitorName}</p>
                        <p className="font-mono text-xs text-slate-500">{v.document}</p>
                      </td>
                      <td className={tdClass}>
                        {v.company ?? '—'}
                        <p className="mt-0.5">
                          <Badge tone={v.visitorType === 'CONTRATA' ? 'violet' : v.visitorType === 'TRANSPORTISTA' ? 'blue' : 'gray'}>{VISITOR_TYPE_LABEL[v.visitorType]}</Badge>
                        </p>
                      </td>
                      <td className={tdClass}>
                        <p className="max-w-xs text-slate-700">{v.reason}</p>
                        {v.host && <p className="text-xs text-slate-500">Visita a: {v.host}</p>}
                      </td>
                      <td className={`${tdClass} text-xs text-slate-600`}>
                        {v.badge ? <p>Tarjeta {v.badge}</p> : null}
                        {v.vehiclePlate ? <p className="font-mono">{v.vehiclePlate}</p> : null}
                        {!v.badge && !v.vehiclePlate && '—'}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {formatDateTime(v.enteredAt)}
                        {v.inside && <p className="text-xs text-slate-500">{formatRelative(v.enteredAt)}</p>}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {v.inside ? (
                          <Badge tone="green" dot>
                            Dentro
                          </Badge>
                        ) : v.autoClosed ? (
                          // No sabemos a qué hora salió: no se inventa una hora
                          <span title={`Cerrada por el sistema el ${formatDateTime(v.exitedAt)}`}>
                            <Badge tone="amber">Salida no registrada</Badge>
                          </span>
                        ) : (
                          <>
                            {formatTime(v.exitedAt!)}
                            <p className="text-xs text-slate-400">{formatDate(v.exitedAt)}</p>
                          </>
                        )}
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex items-center justify-end gap-1">
                          {v.inside && (
                            <Button size="sm" variant="secondary" onClick={() => setLeaving(v)}>
                              <LogOut className="h-3.5 w-3.5" /> Salida
                            </Button>
                          )}
                          <EditButton onClick={() => setEditing(v)} />
                          {isManager && <DeleteButton onClick={() => setDeleting(v)} />}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
          </>
        )}
      </Card>

      {editing && <VisitFormModal visit={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!leaving}
        title="Registrar salida"
        confirmLabel="Registrar salida"
        message={
          leaving && (
            <>
              ¿Sale ahora <strong>{leaving.visitorName}</strong>
              {leaving.company && ` (${leaving.company})`}?{leaving.badge && ` Recoge la tarjeta ${leaving.badge}.`}
            </>
          )
        }
        loading={exit.isPending}
        onConfirm={() => leaving && exit.mutate(leaving)}
        onClose={() => setLeaving(null)}
      />
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar registro"
        message={deleting && `Se eliminará la visita de ${deleting.visitorName} del ${formatDateTime(deleting.enteredAt)}.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function VisitFormModal({ visit, onClose }: { visit?: Visit; onClose: () => void }) {
  const [workerId, setWorkerId] = useState<number | null>(visit?.workerId ?? null);
  const [form, setForm] = useState({
    visitorName: visit?.visitorName ?? '',
    document: visit?.document ?? '',
    company: visit?.company ?? '',
    visitorType: visit?.visitorType ?? ('CONTRATA' as VisitorType),
    reason: visit?.reason ?? '',
    host: visit?.host ?? '',
    badge: visit?.badge ?? '',
    vehiclePlate: visit?.vehiclePlate ?? '',
    notes: visit?.notes ?? '',
  });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  /** Al elegir del fichero se rellenan nombre, DNI y empresa (y quedan bloqueados) */
  const pickWorker = (w: ContractorWorker) => {
    setWorkerId(w.id);
    setForm((f) => ({ ...f, visitorName: w.fullName, document: w.document, company: w.company, visitorType: 'CONTRATA' }));
  };
  const clearWorker = () => {
    setWorkerId(null);
    setForm((f) => ({ ...f, visitorName: '', document: '', company: '' }));
  };

  const input = { ...form, workerId };
  const save = useApiMutation(() => (visit ? visitsApi.update(visit.id, input) : visitsApi.create(input)), {
    invalidate: INVALIDATE,
    success: visit ? 'Cambios guardados' : `Entrada de ${form.visitorName} registrada`,
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="visit-form"
      title={visit ? 'Editar visita' : 'Registrar entrada'}
      submitLabel={visit ? 'Guardar cambios' : 'Registrar entrada'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      {workerId ? (
        <div className="flex items-center justify-between rounded-lg bg-violet-50 px-3 py-2 text-sm text-violet-800 ring-1 ring-inset ring-violet-200">
          <span>
            Trabajador del fichero: <strong>{form.visitorName}</strong> · {form.company}
          </span>
          <Button size="sm" variant="ghost" onClick={clearWorker}>
            <X className="h-3.5 w-3.5" /> Cambiar
          </Button>
        </div>
      ) : (
        !visit && <WorkerLookup onPick={pickWorker} />
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Nombre y apellidos" htmlFor="v-name">
          <Input id="v-name" required maxLength={100} readOnly={!!workerId} value={form.visitorName} onChange={(e) => set('visitorName', e.target.value)} />
        </Field>
        <Field label="DNI / NIE" htmlFor="v-doc">
          <Input id="v-doc" required maxLength={30} readOnly={!!workerId} value={form.document} onChange={(e) => set('document', e.target.value.toUpperCase())} />
        </Field>
        <Field label="Empresa" htmlFor="v-company">
          <Input id="v-company" maxLength={100} readOnly={!!workerId} value={form.company} onChange={(e) => set('company', e.target.value)} />
        </Field>
        <Field label="Tipo" htmlFor="v-type">
          <Select id="v-type" value={form.visitorType} onChange={(e) => set('visitorType', e.target.value)}>
            <Options labels={VISITOR_TYPE_LABEL} />
          </Select>
        </Field>
      </div>
      <Field label="Motivo" htmlFor="v-reason">
        <Input id="v-reason" required maxLength={255} value={form.reason} onChange={(e) => set('reason', e.target.value)} placeholder="Revisión de extintores, descarga de mercancía…" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="A quién visita" htmlFor="v-host">
          <Input id="v-host" maxLength={100} value={form.host} onChange={(e) => set('host', e.target.value)} placeholder="Jefe de mantenimiento" />
        </Field>
        <Field label="Nº de tarjeta" htmlFor="v-badge">
          <Input id="v-badge" maxLength={30} value={form.badge} onChange={(e) => set('badge', e.target.value)} />
        </Field>
        <Field label="Matrícula" htmlFor="v-plate">
          <Input id="v-plate" maxLength={20} value={form.vehiclePlate} onChange={(e) => set('vehiclePlate', e.target.value.toUpperCase())} />
        </Field>
      </div>
      <Field label="Observaciones" htmlFor="v-notes">
        <Textarea id="v-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}

/**
 * Buscador del fichero de contratas: se escribe parte del nombre, la empresa o el DNI
 * y se elige de la lista. Quien ya está dentro aparece, pero no se puede elegir.
 */
function WorkerLookup({ onPick }: { onPick: (w: ContractorWorker) => void }) {
  const [text, setText] = useState('');
  const [q, setQ] = useState('');

  // Espera 250 ms desde la última tecla antes de preguntar al servidor
  useEffect(() => {
    const t = setTimeout(() => setQ(text.trim()), 250);
    return () => clearTimeout(t);
  }, [text]);

  const { data: results = [], isFetching } = useQuery({
    queryKey: ['workers', 'lookup', q],
    queryFn: () => workersApi.lookup(q),
    enabled: q.length >= 2,
  });

  return (
    <div className="rounded-lg border border-dashed border-slate-300 p-3">
      <Field label="Buscar en el fichero de contratas" htmlFor="v-lookup" hint="Nombre, empresa o DNI (con o sin puntos). Si no aparece, rellena los datos a mano.">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <Input id="v-lookup" autoFocus autoComplete="off" className="pl-9" value={text} onChange={(e) => setText(e.target.value)} placeholder="Ej.: Isabel, Eulen, 34863…" />
        </div>
      </Field>
      {q.length >= 2 && (
        <ul className="mt-2 max-h-56 divide-y divide-slate-100 overflow-y-auto rounded-md ring-1 ring-slate-200">
          {results.length === 0 && <li className="px-3 py-2 text-sm text-slate-500">{isFetching ? 'Buscando…' : 'No hay nadie en el fichero con ese dato.'}</li>}
          {results.map((w) => (
            <li key={w.id}>
              <button
                type="button"
                disabled={w.inside}
                onClick={() => onPick(w)}
                className="flex w-full items-center justify-between gap-3 px-3 py-2 text-left text-sm hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-60"
              >
                <span>
                  <span className="font-medium text-slate-900">{w.fullName}</span>
                  <span className="ml-2 font-mono text-xs text-slate-500">{w.document}</span>
                  <span className="block text-xs text-slate-500">{w.company}</span>
                </span>
                {w.inside && (
                  <Badge tone="green" dot>
                    Ya está dentro
                  </Badge>
                )}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
