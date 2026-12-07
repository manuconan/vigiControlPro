import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { shiftsApi, usersApi } from '../../api/endpoints';
import type { Shift, ShiftStatus } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect } from '../../components/Filters';
import { Button } from '../../components/ui/Button';
import { ShiftStatusBadge } from '../../components/ui/Badges';
import { ConfirmDialog } from '../../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { SHIFT_STATUS_LABEL, SHIFT_TRANSITIONS, ZONE_LABEL } from '../../lib/labels';
import { formatDay, formatTime } from '../../lib/format';
import { humanize, useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';
import { ShiftFormModal } from './ShiftFormModal';

const MULTI = ['status'];
const ACTION_LABEL: Record<ShiftStatus, string> = {
  PROGRAMADO: 'Programar',
  EN_CURSO: 'Iniciar',
  FINALIZADO: 'Finalizar',
  CANCELADO: 'Cancelar',
};

export function ShiftsPage() {
  const { isAdmin } = useAuth();
  const list = useListParams(MULTI, 'startTime,desc');
  const [editing, setEditing] = useState<Shift | 'new' | null>(null);
  const [deleting, setDeleting] = useState<Shift | null>(null);

  const users = useQuery({ queryKey: ['assignable'], queryFn: usersApi.assignable, staleTime: 60_000 });
  const userOptions = Object.fromEntries((users.data ?? []).map((u) => [String(u.id), u.username]));

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['shifts', 'list', list.query],
    queryFn: () => shiftsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const setStatus = useApiMutation(({ id, status }: { id: number; status: ShiftStatus }) => shiftsApi.setStatus(id, status), {
    invalidate: ['shifts', 'my-shifts'],
    success: 'Estado del turno actualizado',
  });
  const remove = useApiMutation((id: number) => shiftsApi.remove(id), {
    invalidate: ['shifts', 'my-shifts'],
    success: 'Turno eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Planificación de turnos"
        description="Asigna y controla los turnos del equipo."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Nuevo turno
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-3">
            <FilterSelect value={list.get('userId')} onChange={(userId) => list.setFilters({ userId })} placeholder="Todo el equipo" options={userOptions} />
            <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <ChipGroup label="Estado" options={SHIFT_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay turnos" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Crea el primer turno con el botón de arriba.'} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="startTime" sort={list.sort} onSort={list.setSort}>
                      Fecha
                    </SortHeader>
                    <th className={thClass}>Horario</th>
                    <th className={thClass}>Vigilante</th>
                    <th className={thClass}>Tipo</th>
                    <SortHeader field="zone" sort={list.sort} onSort={list.setSort}>
                      Zona
                    </SortHeader>
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((shift) => (
                    <tr key={shift.id} className="hover:bg-slate-50">
                      <td className={`${tdClass} whitespace-nowrap font-medium capitalize text-slate-900`}>{formatDay(shift.startTime)}</td>
                      <td className={`${tdClass} whitespace-nowrap text-slate-600`}>
                        {formatTime(shift.startTime)}–{formatTime(shift.endTime)}
                      </td>
                      <td className={tdClass}>{shift.username}</td>
                      <td className={tdClass}>{humanize(shift.shiftType)}</td>
                      <td className={`${tdClass} whitespace-nowrap`}>{ZONE_LABEL[shift.zone]}</td>
                      <td className={tdClass}>
                        <ShiftStatusBadge status={shift.status} />
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex justify-end gap-1">
                          {SHIFT_TRANSITIONS[shift.status].map((next) => (
                            <Button
                              key={next}
                              size="sm"
                              variant="ghost"
                              disabled={setStatus.isPending}
                              onClick={() => setStatus.mutate({ id: shift.id, status: next })}
                            >
                              {ACTION_LABEL[next]}
                            </Button>
                          ))}
                          {shift.status === 'PROGRAMADO' && (
                            <Button size="sm" variant="ghost" onClick={() => setEditing(shift)} aria-label="Editar turno" title="Editar">
                              <Pencil className="h-4 w-4" />
                            </Button>
                          )}
                          {isAdmin && (
                            <Button
                              size="sm"
                              variant="ghost"
                              className="text-red-600 hover:bg-red-50 hover:text-red-700"
                              onClick={() => setDeleting(shift)}
                              aria-label="Eliminar turno"
                              title="Eliminar"
                            >
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          )}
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

      {editing && <ShiftFormModal shift={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar turno"
        message={deleting && `Se eliminará el turno de ${deleting.username} del ${formatDay(deleting.startTime)}.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}
