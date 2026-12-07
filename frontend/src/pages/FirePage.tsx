import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { ClipboardCheck, Plus } from 'lucide-react';
import clsx from 'clsx';
import { fireApi } from '../api/endpoints';
import type { FireCheckResult, FireEquipment, FireEquipmentType, StoreZone } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, FilterBar, FilterSelect, SearchInput } from '../components/Filters';
import { Badge } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Select, Textarea } from '../components/ui/Form';
import { Check, DeleteButton, EditButton, FormModal, Options } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { FIRE_TYPE_LABEL, ZONE_LABEL } from '../lib/labels';
import { formatDate, formatDateTime } from '../lib/format';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const MULTI = ['type'];
const INVALIDATE = ['fire', 'alerts'];
const ACTIVE_OPTIONS = { true: 'Solo activos', false: 'Solo retirados' };

export function FirePage() {
  const { isManager, isAdmin } = useAuth();
  const list = useListParams(MULTI, 'code,asc');
  const [editing, setEditing] = useState<FireEquipment | 'new' | null>(null);
  const [checking, setChecking] = useState<FireEquipment | null>(null);
  const [deleting, setDeleting] = useState<FireEquipment | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['fire', 'list', list.query],
    queryFn: () => fireApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => fireApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Equipo eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Protección contra incendios"
        description="Extintores, BIEs, salidas y puertas cortafuegos: comprobación mensual del vigilante y revisiones de la empresa mantenedora."
        actions={
          isManager && (
            <Button onClick={() => setEditing('new')}>
              <Plus className="h-4 w-4" /> Nuevo equipo
            </Button>
          )
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Código, ubicación…" />
            </div>
            <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
            <FilterSelect value={list.get('active')} onChange={(active) => list.setFilters({ active })} placeholder="Activos y retirados" options={ACTIVE_OPTIONS} />
          </div>
          <div className="flex flex-wrap items-center gap-x-6 gap-y-2">
            <ChipGroup label="Tipo" options={FIRE_TYPE_LABEL} selected={list.getAll('type')} onToggle={(v) => list.toggle('type', v)} />
            <ChipGroup
              label="Avisos"
              options={{ true: 'Requieren atención' }}
              selected={list.get('attention') ? ['true'] : []}
              onToggle={() => list.setFilters({ attention: list.get('attention') ? null : 'true' })}
            />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState
            title={list.activeFilters ? 'No hay resultados' : 'No hay equipos registrados'}
            description={list.activeFilters ? 'Prueba a quitar algún filtro.' : isManager ? 'Da de alta los extintores, BIEs y salidas de la tienda.' : 'Pide a un supervisor que los dé de alta.'}
          />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="code" sort={list.sort} onSort={list.setSort}>
                      Código
                    </SortHeader>
                    <SortHeader field="type" sort={list.sort} onSort={list.setSort}>
                      Tipo
                    </SortHeader>
                    <SortHeader field="location" sort={list.sort} onSort={list.setSort}>
                      Ubicación
                    </SortHeader>
                    <th className={thClass}>Última comprobación</th>
                    <SortHeader field="nextReview" sort={list.sort} onSort={list.setSort}>
                      Revisión oficial
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((eq) => (
                    <tr key={eq.id} className={clsx('align-top hover:bg-slate-50', !eq.active && 'opacity-60')}>
                      <td className={`${tdClass} whitespace-nowrap font-mono text-xs font-semibold text-slate-900`}>
                        {eq.code}
                        {!eq.active && <p className="font-sans font-normal text-slate-500">Retirado</p>}
                      </td>
                      <td className={tdClass}>{FIRE_TYPE_LABEL[eq.type]}</td>
                      <td className={tdClass}>
                        <p className="text-slate-900">{eq.location}</p>
                        <p className="text-xs text-slate-500">{ZONE_LABEL[eq.zone]}</p>
                      </td>
                      <td className={tdClass}>
                        {eq.lastCheck ? (
                          <>
                            <div className="flex items-center gap-2">
                              {eq.lastCheck.result === 'OK' ? <Badge tone="green">Correcto</Badge> : <Badge tone="red">Deficiencia</Badge>}
                              <span className={clsx('text-xs', eq.checkOverdue ? 'font-semibold text-red-600' : 'text-slate-500')}>{formatDateTime(eq.lastCheck.checkedAt)}</span>
                            </div>
                            {eq.lastCheck.notes && (
                              <p className="mt-0.5 max-w-xs truncate text-xs text-slate-500" title={eq.lastCheck.notes}>
                                {eq.lastCheck.notes}
                              </p>
                            )}
                          </>
                        ) : (
                          <span className={clsx('text-xs', eq.active ? 'font-semibold text-red-600' : 'text-slate-400')}>Nunca comprobado</span>
                        )}
                        {eq.lastCheck && eq.checkOverdue && <p className="text-xs font-medium text-red-600">Toca comprobar (más de 30 días)</p>}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>
                        <span className={eq.reviewOverdue ? 'font-semibold text-red-600' : 'text-slate-600'}>{formatDate(eq.nextReview)}</span>
                        {eq.reviewOverdue && <p className="text-xs text-red-600">Vencida</p>}
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex justify-end gap-1">
                          {eq.active && (
                            <Button size="sm" variant="secondary" onClick={() => setChecking(eq)}>
                              <ClipboardCheck className="h-3.5 w-3.5" /> Comprobar
                            </Button>
                          )}
                          {isManager && <EditButton onClick={() => setEditing(eq)} />}
                          {isAdmin && <DeleteButton onClick={() => setDeleting(eq)} />}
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

      {editing && <EquipmentFormModal equipment={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {checking && <CheckModal equipment={checking} onClose={() => setChecking(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar equipo"
        message={deleting && `Se eliminará ${deleting.code} y todas sus comprobaciones. Si solo se ha retirado, mejor edítalo y desmarca «Activo».`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function CheckModal({ equipment, onClose }: { equipment: FireEquipment; onClose: () => void }) {
  const [result, setResult] = useState<FireCheckResult>('OK');
  const [notes, setNotes] = useState('');
  const history = useQuery({ queryKey: ['fire', 'checks', equipment.id], queryFn: () => fireApi.checks(equipment.id) });

  const save = useApiMutation(() => fireApi.check(equipment.id, result, notes), {
    invalidate: INVALIDATE,
    success: `Comprobación de ${equipment.code} registrada`,
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="fire-check"
      title={`Comprobar ${equipment.code} · ${FIRE_TYPE_LABEL[equipment.type]}`}
      submitLabel="Registrar comprobación"
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <p className="text-sm text-slate-600">{equipment.location}</p>
      <div className="grid grid-cols-2 gap-2">
        {(
          [
            ['OK', 'Correcto', 'Accesible, señalizado, precinto y presión OK'],
            ['DEFICIENCIA', 'Deficiencia', 'Obstruido, sin precinto, descargado, dañado…'],
          ] as const
        ).map(([value, label, hint]) => (
          <label
            key={value}
            className={clsx(
              'cursor-pointer rounded-md p-3 ring-1 ring-inset',
              result === value ? (value === 'OK' ? 'bg-emerald-50 ring-emerald-600' : 'bg-red-50 ring-red-600') : 'ring-slate-200',
            )}
          >
            <input type="radio" name="result" className="sr-only" checked={result === value} onChange={() => setResult(value)} />
            <span className="block text-sm font-medium text-slate-900">{label}</span>
            <span className="block text-xs text-slate-500">{hint}</span>
          </label>
        ))}
      </div>
      <Field label={result === 'DEFICIENCIA' ? '¿Qué le pasa?' : 'Observaciones (opcional)'} htmlFor="fc-notes">
        <Textarea id="fc-notes" required={result === 'DEFICIENCIA'} maxLength={500} value={notes} onChange={(e) => setNotes(e.target.value)} className="min-h-[64px]" />
      </Field>
      {result === 'DEFICIENCIA' && <p className="text-xs text-slate-500">Recuerda avisar a mantenimiento (Avisos a mantenimiento) para que lo reparen.</p>}
      {history.data && history.data.content.length > 0 && (
        <div>
          <p className="mb-1 text-xs font-medium uppercase tracking-wide text-slate-500">Últimas comprobaciones</p>
          <ul className="divide-y divide-slate-100 rounded-md text-xs ring-1 ring-slate-200">
            {history.data.content.map((c) => (
              <li key={c.id} className="flex items-start justify-between gap-2 px-3 py-1.5">
                <span>
                  {formatDateTime(c.checkedAt)} · {c.checkedBy}
                  {c.notes && <span className="block text-slate-500">{c.notes}</span>}
                </span>
                {c.result === 'OK' ? <Badge tone="green">OK</Badge> : <Badge tone="red">Deficiencia</Badge>}
              </li>
            ))}
          </ul>
        </div>
      )}
    </FormModal>
  );
}

function EquipmentFormModal({ equipment, onClose }: { equipment?: FireEquipment; onClose: () => void }) {
  const [form, setForm] = useState({
    code: equipment?.code ?? '',
    type: equipment?.type ?? ('EXTINTOR' as FireEquipmentType),
    location: equipment?.location ?? '',
    zone: equipment?.zone ?? ('PASILLO_VENTA' as StoreZone),
    nextReview: equipment?.nextReview ?? '',
    active: equipment?.active ?? true,
    notes: equipment?.notes ?? '',
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(
    () => {
      const input = { ...form, code: form.code.trim(), nextReview: form.nextReview || null };
      return equipment ? fireApi.update(equipment.id, input) : fireApi.create(input);
    },
    { invalidate: INVALIDATE, success: equipment ? 'Cambios guardados' : 'Equipo dado de alta', toastErrors: false, onSuccess: onClose },
  );

  return (
    <FormModal
      id="fire-form"
      title={equipment ? `Editar ${equipment.code}` : 'Nuevo equipo contra incendios'}
      submitLabel={equipment ? 'Guardar cambios' : 'Dar de alta'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Código" htmlFor="fe-code" hint="El de la etiqueta o el plano">
          <Input id="fe-code" required maxLength={30} value={form.code} onChange={(e) => set('code', e.target.value.toUpperCase())} placeholder="EXT-12" />
        </Field>
        <Field label="Tipo" htmlFor="fe-type">
          <Select id="fe-type" value={form.type} onChange={(e) => set('type', e.target.value as FireEquipmentType)}>
            <Options labels={FIRE_TYPE_LABEL} />
          </Select>
        </Field>
      </div>
      <Field label="Ubicación" htmlFor="fe-loc">
        <Input id="fe-loc" required maxLength={150} value={form.location} onChange={(e) => set('location', e.target.value)} placeholder="Pasillo 14, junto a pinturas" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Zona" htmlFor="fe-zone">
          <Select id="fe-zone" value={form.zone} onChange={(e) => set('zone', e.target.value as StoreZone)}>
            <Options labels={ZONE_LABEL} />
          </Select>
        </Field>
        <Field label="Próxima revisión oficial" htmlFor="fe-review" hint="La de la empresa mantenedora">
          <Input id="fe-review" type="date" value={form.nextReview} onChange={(e) => set('nextReview', e.target.value)} />
        </Field>
      </div>
      <Field label="Observaciones" htmlFor="fe-notes">
        <Textarea id="fe-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
      <Check checked={form.active} onChange={(v) => set('active', v)} label="Activo (instalado en tienda)" />
    </FormModal>
  );
}
