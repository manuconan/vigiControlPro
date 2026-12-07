import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { AlertTriangle, CheckCircle2, Flag, Footprints, Plus } from 'lucide-react';
import clsx from 'clsx';
import { patrolsApi, usersApi } from '../api/endpoints';
import type { Patrol, PatrolPoint, PatrolStatus, StoreZone } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect } from '../components/Filters';
import { Badge, type Tone } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Select, Textarea } from '../components/ui/Form';
import { Check, DeleteButton, EditButton, FormModal, Options, Tabs } from '../components/ui/Kit';
import { ConfirmDialog, Modal } from '../components/ui/Modal';
import { Spinner } from '../components/ui/Spinner';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { PATROL_STATUS_LABEL, ZONE_LABEL } from '../lib/labels';
import { formatDateTime, formatTime } from '../lib/format';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const INVALIDATE = ['patrols', 'alerts'];
const STATUS_TONE: Record<PatrolStatus, Tone> = { EN_CURSO: 'amber', COMPLETADA: 'green', INCOMPLETA: 'orange' };

export const PatrolStatusBadge = ({ status }: { status: PatrolStatus }) => (
  <Badge tone={STATUS_TONE[status]} dot>
    {PATROL_STATUS_LABEL[status]}
  </Badge>
);

function duration(from: string, to: string | null) {
  const minutes = Math.max(0, Math.round(((to ? new Date(to) : new Date()).getTime() - new Date(from).getTime()) / 60000));
  return minutes < 60 ? `${minutes} min` : `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
}

type View = 'ronda' | 'historial' | 'puntos';

export function PatrolsPage() {
  const { isManager } = useAuth();
  const [view, setView] = useState<View>('ronda');
  const tabs: Partial<Record<View, string>> = { ronda: 'Mi ronda', historial: 'Historial' };
  if (isManager) tabs.puntos = 'Puntos de control';

  return (
    <>
      <PageHeader title="Rondas de vigilancia" description="Recorre los puntos de control y deja constancia de cada uno." />
      <Tabs value={view} onChange={setView} tabs={tabs as Record<View, string>} />
      {view === 'ronda' && <CurrentPatrol />}
      {view === 'historial' && <History />}
      {view === 'puntos' && isManager && <Points />}
    </>
  );
}

// ---------------------------------------------------------------------------------- Ronda en curso

function CurrentPatrol() {
  const current = useQuery({ queryKey: ['patrols', 'current'], queryFn: patrolsApi.current });
  const points = useQuery({ queryKey: ['patrols', 'points', true], queryFn: () => patrolsApi.points(true) });
  const [anomalyFor, setAnomalyFor] = useState<number | null>(null);
  const [anomalyText, setAnomalyText] = useState('');
  const [finishing, setFinishing] = useState(false);
  const [finishNotes, setFinishNotes] = useState('');

  const start = useApiMutation(() => patrolsApi.start(), { invalidate: INVALIDATE, success: 'Ronda iniciada' });
  const check = useApiMutation(
    ({ id, pointId, ok, notes }: { id: number; pointId: number; ok: boolean; notes: string }) => patrolsApi.check(id, pointId, ok, notes),
    {
      invalidate: INVALIDATE,
      onSuccess: () => {
        setAnomalyFor(null);
        setAnomalyText('');
      },
    },
  );
  const finish = useApiMutation((id: number) => patrolsApi.finish(id, finishNotes), {
    invalidate: INVALIDATE,
    success: (p) => (p.status === 'COMPLETADA' ? 'Ronda completada' : 'Ronda terminada (incompleta)'),
    onSuccess: () => {
      setFinishing(false);
      setFinishNotes('');
    },
  });

  if (current.isLoading) return <LoadingRows />;

  const patrol = current.data;
  if (!patrol) {
    const count = points.data?.length ?? 0;
    return (
      <Card className="flex flex-col items-center px-6 py-12 text-center">
        <Footprints className="h-10 w-10 text-slate-300" />
        <p className="mt-3 text-sm font-medium text-slate-700">No tienes ninguna ronda en curso</p>
        <p className="mt-1 text-sm text-slate-500">
          {points.isLoading ? 'Cargando puntos…' : count === 0 ? 'No hay puntos de control activos: un supervisor tiene que crearlos.' : `La ronda tiene ${count} punto${count === 1 ? '' : 's'} de control.`}
        </p>
        <Button className="mt-5" onClick={() => start.mutate()} loading={start.isPending} disabled={count === 0}>
          <Flag className="h-4 w-4" /> Iniciar ronda
        </Button>
      </Card>
    );
  }

  const list = patrol.points ?? [];
  const done = list.filter((p) => p.checked).length;
  const pct = list.length ? Math.round((done / list.length) * 100) : 0;

  return (
    <>
      <Card className="mb-4 p-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm font-medium text-slate-900">
              Ronda iniciada a las {formatTime(patrol.startedAt)} · {duration(patrol.startedAt, null)}
            </p>
            <p className="text-xs text-slate-500">
              {done} de {list.length} puntos revisados{patrol.anomalies > 0 && ` · ${patrol.anomalies} con incidencias`}
            </p>
          </div>
          <Button onClick={() => setFinishing(true)} variant={done === list.length ? 'primary' : 'secondary'}>
            <Flag className="h-4 w-4" /> Terminar ronda
          </Button>
        </div>
        <div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-100">
          <div className="h-full rounded-full bg-brand-600 transition-all" style={{ width: `${pct}%` }} />
        </div>
      </Card>

      <Card>
        <ul className="divide-y divide-slate-100">
          {list.map((p, index) => (
            <li key={p.pointId} className={clsx('px-4 py-3', p.checked && p.ok === false && 'bg-red-50/60')}>
              <div className="flex flex-wrap items-center gap-3">
                <span
                  className={clsx(
                    'flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-semibold',
                    !p.checked ? 'bg-slate-100 text-slate-500' : p.ok ? 'bg-emerald-100 text-emerald-700' : 'bg-red-100 text-red-700',
                  )}
                >
                  {!p.checked ? index + 1 : p.ok ? <CheckCircle2 className="h-4 w-4" /> : <AlertTriangle className="h-4 w-4" />}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-medium text-slate-900">{p.name}</p>
                  <p className="text-xs text-slate-500">
                    {ZONE_LABEL[p.zone]}
                    {p.instructions && ` · ${p.instructions}`}
                  </p>
                  {p.checked && (
                    <p className={clsx('text-xs', p.ok ? 'text-emerald-700' : 'font-medium text-red-700')}>
                      {formatTime(p.checkedAt!)} · {p.ok ? 'Correcto' : 'Incidencia'}
                      {p.notes && `: ${p.notes}`}
                    </p>
                  )}
                </div>
                <div className="flex gap-1">
                  <Button
                    size="sm"
                    variant={p.checked && p.ok ? 'primary' : 'secondary'}
                    disabled={check.isPending}
                    onClick={() => check.mutate({ id: patrol.id, pointId: p.pointId, ok: true, notes: '' })}
                  >
                    <CheckCircle2 className="h-3.5 w-3.5" /> Correcto
                  </Button>
                  <Button
                    size="sm"
                    variant={p.checked && p.ok === false ? 'danger' : 'secondary'}
                    onClick={() => {
                      setAnomalyFor(p.pointId);
                      setAnomalyText(p.notes ?? '');
                    }}
                  >
                    <AlertTriangle className="h-3.5 w-3.5" /> Incidencia
                  </Button>
                </div>
              </div>
              {anomalyFor === p.pointId && (
                <form
                  className="mt-3 flex flex-col gap-2 sm:flex-row"
                  onSubmit={(e) => {
                    e.preventDefault();
                    check.mutate({ id: patrol.id, pointId: p.pointId, ok: false, notes: anomalyText });
                  }}
                >
                  <Input autoFocus required maxLength={255} value={anomalyText} onChange={(e) => setAnomalyText(e.target.value)} placeholder="¿Qué has encontrado? (puerta abierta, luz fundida…)" />
                  <div className="flex gap-2">
                    <Button type="submit" variant="danger" loading={check.isPending}>
                      Guardar
                    </Button>
                    <Button variant="ghost" onClick={() => setAnomalyFor(null)}>
                      Cancelar
                    </Button>
                  </div>
                </form>
              )}
            </li>
          ))}
        </ul>
      </Card>

      {finishing && (
        <FormModal
          id="finish-form"
          title="Terminar ronda"
          submitLabel="Terminar"
          loading={finish.isPending}
          error={finish.error ? errorMessage(finish.error) : null}
          onSubmit={() => finish.mutate(patrol.id)}
          onClose={() => setFinishing(false)}
        >
          {done < list.length ? (
            <p className="rounded-md bg-amber-50 px-3 py-2 text-sm text-amber-800 ring-1 ring-inset ring-amber-200">
              Faltan {list.length - done} punto{list.length - done === 1 ? '' : 's'} por revisar: la ronda quedará como <strong>incompleta</strong>.
            </p>
          ) : (
            <p className="rounded-md bg-emerald-50 px-3 py-2 text-sm text-emerald-800 ring-1 ring-inset ring-emerald-200">Todos los puntos revisados.</p>
          )}
          <Field label="Observaciones (opcional)" htmlFor="f-notes">
            <Textarea id="f-notes" maxLength={500} value={finishNotes} onChange={(e) => setFinishNotes(e.target.value)} className="min-h-[64px]" />
          </Field>
        </FormModal>
      )}
    </>
  );
}

// ---------------------------------------------------------------------------------- Historial

const MULTI = ['status'];

function History() {
  const { isManager, isAdmin } = useAuth();
  const list = useListParams(MULTI, 'startedAt,desc');
  const [viewing, setViewing] = useState<number | null>(null);
  const [deleting, setDeleting] = useState<Patrol | null>(null);

  const users = useQuery({ queryKey: ['assignable'], queryFn: usersApi.assignable, staleTime: 60_000, enabled: isManager });
  const userOptions = Object.fromEntries((users.data ?? []).map((u) => [String(u.id), u.username]));

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['patrols', 'list', list.query],
    queryFn: () => patrolsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => patrolsApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Ronda eliminada',
    onSuccess: () => setDeleting(null),
  });

  return (
    <Card>
      <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
        <div className="grid gap-3 md:grid-cols-3">
          {isManager && <FilterSelect value={list.get('userId')} onChange={(userId) => list.setFilters({ userId })} placeholder="Todo el equipo" options={userOptions} />}
          <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
        </div>
        <div className="flex flex-wrap items-center gap-x-6 gap-y-2">
          <ChipGroup label="Estado" options={PATROL_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
          <ChipGroup
            label="Avisos"
            options={{ true: 'Con incidencias' }}
            selected={list.get('withAnomalies') ? ['true'] : []}
            onToggle={() => list.setFilters({ withAnomalies: list.get('withAnomalies') ? null : 'true' })}
          />
        </div>
      </FilterBar>

      {isLoading ? (
        <LoadingRows />
      ) : !data || data.content.length === 0 ? (
        <EmptyState title="No hay rondas" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Las rondas terminadas aparecerán aquí.'} />
      ) : (
        <>
          <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
            <table className="min-w-full text-sm">
              <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                <tr>
                  <SortHeader field="startedAt" sort={list.sort} onSort={list.setSort}>
                    Inicio
                  </SortHeader>
                  <th className={thClass}>Vigilante</th>
                  <th className={thClass}>Duración</th>
                  <th className={thClass}>Puntos</th>
                  <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                    Estado
                  </SortHeader>
                  <th className={`${thClass} text-right`} />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((p) => (
                  <tr key={p.id} className="cursor-pointer hover:bg-slate-50" onClick={() => setViewing(p.id)}>
                    <td className={`${tdClass} whitespace-nowrap`}>{formatDateTime(p.startedAt)}</td>
                    <td className={tdClass}>{p.username}</td>
                    <td className={`${tdClass} whitespace-nowrap text-slate-600`}>{duration(p.startedAt, p.finishedAt)}</td>
                    <td className={tdClass}>
                      {p.checkedPoints} revisados
                      {p.anomalies > 0 && (
                        <span className="ml-2 font-medium text-red-600">
                          <AlertTriangle className="mr-0.5 inline h-3.5 w-3.5" />
                          {p.anomalies} incidencia{p.anomalies === 1 ? '' : 's'}
                        </span>
                      )}
                    </td>
                    <td className={tdClass}>
                      <PatrolStatusBadge status={p.status} />
                    </td>
                    <td className={`${tdClass} text-right`} onClick={(e) => e.stopPropagation()}>
                      {isAdmin && p.status !== 'EN_CURSO' && <DeleteButton onClick={() => setDeleting(p)} />}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
        </>
      )}
      {viewing && <PatrolDetail id={viewing} onClose={() => setViewing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar ronda"
        message={deleting && `Se eliminará la ronda de ${deleting.username} del ${formatDateTime(deleting.startedAt)}.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </Card>
  );
}

function PatrolDetail({ id, onClose }: { id: number; onClose: () => void }) {
  const { data } = useQuery({ queryKey: ['patrols', 'detail', id], queryFn: () => patrolsApi.get(id) });
  return (
    <Modal open title={data ? `Ronda de ${data.username} · ${formatDateTime(data.startedAt)}` : 'Ronda'} onClose={onClose}>
      {!data ? (
        <div className="flex justify-center py-8">
          <Spinner className="h-6 w-6" />
        </div>
      ) : (
        <div className="space-y-3 text-sm">
          <div className="flex flex-wrap items-center gap-2">
            <PatrolStatusBadge status={data.status} />
            <span className="text-slate-500">
              {duration(data.startedAt, data.finishedAt)}
              {data.finishedAt && ` · terminada a las ${formatTime(data.finishedAt)}`}
            </span>
          </div>
          {data.notes && <p className="rounded-md bg-slate-50 px-3 py-2 text-slate-700">{data.notes}</p>}
          <ul className="divide-y divide-slate-100 rounded-md ring-1 ring-slate-200">
            {(data.points ?? []).map((p) => (
              <li key={p.pointId} className="flex items-start gap-2 px-3 py-2">
                {!p.checked ? (
                  <span className="mt-0.5 h-4 w-4 rounded-full border-2 border-slate-300" />
                ) : p.ok ? (
                  <CheckCircle2 className="mt-0.5 h-4 w-4 text-emerald-600" />
                ) : (
                  <AlertTriangle className="mt-0.5 h-4 w-4 text-red-600" />
                )}
                <div>
                  <p className={clsx('font-medium', p.checked ? 'text-slate-900' : 'text-slate-400')}>{p.name}</p>
                  <p className="text-xs text-slate-500">
                    {p.checked ? formatTime(p.checkedAt!) : 'Sin revisar'}
                    {p.notes && ` · ${p.notes}`}
                  </p>
                </div>
              </li>
            ))}
          </ul>
        </div>
      )}
    </Modal>
  );
}

// ---------------------------------------------------------------------------------- Puntos

function Points() {
  const { data, isLoading } = useQuery({ queryKey: ['patrols', 'points', false], queryFn: () => patrolsApi.points(false) });
  const [editing, setEditing] = useState<PatrolPoint | 'new' | null>(null);
  const [deleting, setDeleting] = useState<PatrolPoint | null>(null);

  const remove = useApiMutation((id: number) => patrolsApi.removePoint(id), {
    invalidate: INVALIDATE,
    success: 'Punto eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <Card>
      <div className="flex items-center justify-between border-b border-slate-200 p-4">
        <p className="text-sm text-slate-500">Los puntos se recorren en el orden indicado. Desactiva un punto para quitarlo de las rondas sin perder el historial.</p>
        <Button onClick={() => setEditing('new')}>
          <Plus className="h-4 w-4" /> Nuevo punto
        </Button>
      </div>
      {isLoading ? (
        <LoadingRows />
      ) : !data || data.length === 0 ? (
        <EmptyState title="No hay puntos de control" description="Crea los puntos que hay que revisar en cada ronda (salidas de emergencia, muelle, cuadro eléctrico…)." />
      ) : (
        <div className="overflow-x-auto">
          <table className="min-w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
              <tr>
                <th className={thClass}>Orden</th>
                <th className={thClass}>Punto</th>
                <th className={thClass}>Zona</th>
                <th className={thClass}>Qué revisar</th>
                <th className={thClass}>Estado</th>
                <th className={`${thClass} text-right`}>Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.map((p) => (
                <tr key={p.id} className={clsx('hover:bg-slate-50', !p.active && 'opacity-60')}>
                  <td className={`${tdClass} font-mono text-xs`}>{p.position}</td>
                  <td className={`${tdClass} font-medium text-slate-900`}>{p.name}</td>
                  <td className={tdClass}>{ZONE_LABEL[p.zone]}</td>
                  <td className={`${tdClass} text-slate-600`}>{p.instructions ?? '—'}</td>
                  <td className={tdClass}>{p.active ? <Badge tone="green">Activo</Badge> : <Badge tone="gray">Desactivado</Badge>}</td>
                  <td className={`${tdClass} text-right`}>
                    <div className="flex justify-end gap-1">
                      <EditButton onClick={() => setEditing(p)} />
                      <DeleteButton onClick={() => setDeleting(p)} />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <PointFormModal point={editing === 'new' ? undefined : editing} nextPosition={((data ?? []).reduce((m, p) => Math.max(m, p.position), 0) || 0) + 10} onClose={() => setEditing(null)} />
      )}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar punto"
        message={deleting && `Se eliminará «${deleting.name}». Si ya se ha revisado en alguna ronda no se podrá: desactívalo.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </Card>
  );
}

function PointFormModal({ point, nextPosition, onClose }: { point?: PatrolPoint; nextPosition: number; onClose: () => void }) {
  const [form, setForm] = useState({
    name: point?.name ?? '',
    zone: point?.zone ?? ('SALIDA_EMERGENCIA' as StoreZone),
    instructions: point?.instructions ?? '',
    position: String(point?.position ?? nextPosition),
    active: point?.active ?? true,
  });

  const save = useApiMutation(
    () => {
      const input = { ...form, position: Number(form.position) || 0 };
      return point ? patrolsApi.updatePoint(point.id, input) : patrolsApi.createPoint(input);
    },
    { invalidate: INVALIDATE, success: point ? 'Punto actualizado' : 'Punto creado', toastErrors: false, onSuccess: onClose },
  );

  return (
    <FormModal
      id="point-form"
      title={point ? 'Editar punto de control' : 'Nuevo punto de control'}
      submitLabel={point ? 'Guardar' : 'Crear'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Nombre" htmlFor="p-name">
        <Input id="p-name" required maxLength={100} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Salida de emergencia jardinería" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <div className="sm:col-span-2">
          <Field label="Zona" htmlFor="p-zone">
            <Select id="p-zone" value={form.zone} onChange={(e) => setForm({ ...form, zone: e.target.value as StoreZone })}>
              <Options labels={ZONE_LABEL} />
            </Select>
          </Field>
        </div>
        <Field label="Orden" htmlFor="p-pos">
          <Input id="p-pos" type="number" min={0} max={9999} value={form.position} onChange={(e) => setForm({ ...form, position: e.target.value })} />
        </Field>
      </div>
      <Field label="Qué revisar" htmlFor="p-instr">
        <Input id="p-instr" maxLength={255} value={form.instructions} onChange={(e) => setForm({ ...form, instructions: e.target.value })} placeholder="Puerta cerrada y despejada, barra antipánico OK" />
      </Field>
      <Check checked={form.active} onChange={(active) => setForm({ ...form, active })} label="Activo (se incluye en las rondas)" />
    </FormModal>
  );
}
