import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Plus } from 'lucide-react';
import { packagingApi } from '../../api/endpoints';
import type { PackagingFind, StoreSection, StoreZone } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { DateRange, FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Button } from '../../components/ui/Button';
import { Field, Input, Select, Textarea } from '../../components/ui/Form';
import { DeleteButton, EditButton, FormModal, Options } from '../../components/ui/Kit';
import { ConfirmDialog } from '../../components/ui/Modal';
import { Card, EmptyState, LoadingRows, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { SECTION_LABEL, ZONE_LABEL } from '../../lib/labels';
import { formatDateTime, formatMoney, nowInput, toDateTimeInput } from '../../lib/format';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';

const INVALIDATE = ['thefts', 'packaging'];
const NO_MULTI: string[] = [];

export function PackagingTab() {
  const { isManager } = useAuth();
  const list = useListParams(NO_MULTI, 'foundAt,desc');
  const [editing, setEditing] = useState<PackagingFind | 'new' | null>(null);
  const [deleting, setDeleting] = useState<PackagingFind | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['packaging', 'list', list.query],
    queryFn: () => packagingApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => packagingApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Hallazgo eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <p className="mb-4 text-sm text-slate-500">
        Apunta cada blíster, caja o envoltorio vacío que encontréis: dónde estaba y de qué sección es. Así se ve en qué rincones abren el producto y qué secciones sufren más.
      </p>
      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="flex flex-col gap-3 lg:flex-row lg:items-center">
            <div className="flex-1">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Sitio, producto, observaciones…" />
            </div>
            <div className="grid gap-3 sm:grid-cols-3 lg:w-[38rem]">
              <FilterSelect value={list.get('section')} onChange={(section) => list.setFilters({ section })} placeholder="Todas las secciones" options={SECTION_LABEL} />
              <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
              <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
            </div>
            <Button onClick={() => setEditing('new')}>
              <Plus className="h-4 w-4" /> Registrar hallazgo
            </Button>
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay envoltorios registrados" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Cuando encontréis un blíster vacío, regístralo aquí.'} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="foundAt" sort={list.sort} onSort={list.setSort}>
                      Cuándo
                    </SortHeader>
                    <th className={thClass}>Dónde apareció</th>
                    <SortHeader field="section" sort={list.sort} onSort={list.setSort}>
                      Sección
                    </SortHeader>
                    <th className={thClass}>Producto</th>
                    <SortHeader field="quantity" sort={list.sort} onSort={list.setSort} className="text-right">
                      Uds.
                    </SortHeader>
                    <SortHeader field="estimatedValue" sort={list.sort} onSort={list.setSort} className="text-right">
                      Valor
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((f) => (
                    <tr key={f.id} className="align-top hover:bg-slate-50">
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {formatDateTime(f.foundAt)}
                        <p className="text-xs text-slate-400">por {f.registeredBy}</p>
                      </td>
                      <td className={tdClass}>
                        <p className="text-slate-900">{f.location}</p>
                        <p className="text-xs text-slate-500">{ZONE_LABEL[f.zone]}</p>
                      </td>
                      <td className={tdClass}>{SECTION_LABEL[f.section]}</td>
                      <td className={tdClass}>
                        <p className="max-w-xs text-slate-700">{f.product || <span className="text-slate-400">—</span>}</p>
                        {f.notes && <p className="max-w-xs truncate text-xs text-slate-400" title={f.notes}>{f.notes}</p>}
                      </td>
                      <td className={`${tdClass} text-right tabular-nums`}>{f.quantity}</td>
                      <td className={`${tdClass} whitespace-nowrap text-right`}>{f.estimatedValue != null ? formatMoney(f.estimatedValue) : <span className="text-slate-400">—</span>}</td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex justify-end gap-1">
                          <EditButton onClick={() => setEditing(f)} />
                          {isManager && <DeleteButton onClick={() => setDeleting(f)} />}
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

      {editing && <PackagingFormModal find={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar hallazgo"
        message={deleting && `Se eliminará el envoltorio encontrado en "${deleting.location}" el ${formatDateTime(deleting.foundAt)}.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function PackagingFormModal({ find, onClose }: { find?: PackagingFind; onClose: () => void }) {
  const [form, setForm] = useState({
    foundAt: find ? toDateTimeInput(find.foundAt) : nowInput(),
    zone: find?.zone ?? ('PASILLO_VENTA' as StoreZone),
    location: find?.location ?? '',
    section: find?.section ?? ('HERRAMIENTAS' as StoreSection),
    product: find?.product ?? '',
    quantity: find ? String(find.quantity) : '1',
    estimatedValue: find?.estimatedValue != null ? String(find.estimatedValue) : '',
    notes: find?.notes ?? '',
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(
    () => {
      const value = form.estimatedValue.trim() ? Number(form.estimatedValue.replace(',', '.')) : null;
      const input = { ...form, quantity: Number(form.quantity) || 1, estimatedValue: value != null && !Number.isNaN(value) ? value : null };
      return find ? packagingApi.update(find.id, input) : packagingApi.create(input);
    },
    { invalidate: INVALIDATE, success: find ? 'Cambios guardados' : 'Hallazgo registrado', toastErrors: false, onSuccess: onClose },
  );

  return (
    <FormModal
      id="packaging-form"
      title={find ? 'Editar hallazgo' : 'Registrar blíster / envoltorio'}
      submitLabel={find ? 'Guardar cambios' : 'Registrar'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Cuándo se encontró" htmlFor="p-when">
          <Input id="p-when" type="datetime-local" required max={nowInput()} value={form.foundAt} onChange={(e) => set('foundAt', e.target.value)} />
        </Field>
        <Field label="Zona" htmlFor="p-zone">
          <Select id="p-zone" value={form.zone} onChange={(e) => set('zone', e.target.value as StoreZone)}>
            <Options labels={ZONE_LABEL} />
          </Select>
        </Field>
      </div>
      <Field label="Sitio exacto" htmlFor="p-loc" hint="Pasillo, lineal, estantería… Escríbelo siempre igual para que se agrupe bien (p. ej. «Pasillo 12, baldas de jardín»).">
        <Input id="p-loc" required maxLength={150} value={form.location} onChange={(e) => set('location', e.target.value)} placeholder="Pasillo 7, detrás de los palés" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Sección del producto" htmlFor="p-section">
          <Select id="p-section" value={form.section} onChange={(e) => set('section', e.target.value as StoreSection)}>
            <Options labels={SECTION_LABEL} />
          </Select>
        </Field>
        <Field label="Producto (si se sabe)" htmlFor="p-product">
          <Input id="p-product" maxLength={200} value={form.product} onChange={(e) => set('product', e.target.value)} placeholder="Brocas, auriculares, cerradura…" />
        </Field>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Unidades / envoltorios" htmlFor="p-qty">
          <Input id="p-qty" type="number" min={1} max={999} required value={form.quantity} onChange={(e) => set('quantity', e.target.value)} />
        </Field>
        <Field label="Valor estimado (€, opcional)" htmlFor="p-value">
          <Input id="p-value" inputMode="decimal" value={form.estimatedValue} onChange={(e) => set('estimatedValue', e.target.value)} />
        </Field>
      </div>
      <Field label="Observaciones" htmlFor="p-notes">
        <Textarea id="p-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}
