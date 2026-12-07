import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { PackageCheck, Plus } from 'lucide-react';
import { lostItemsApi } from '../api/endpoints';
import type { LostItem, LostItemCategory, LostItemStatus, StoreZone } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../components/Filters';
import { Badge, type Tone } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Select, Textarea } from '../components/ui/Form';
import { DeleteButton, EditButton, FormModal, Options } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { LOST_CATEGORY_LABEL, LOST_STATUS_LABEL, ZONE_LABEL } from '../lib/labels';
import { formatDateTime, nowInput, toDateTimeInput } from '../lib/format';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const MULTI = ['status'];
const STATUS_TONE: Record<LostItemStatus, Tone> = { EN_CUSTODIA: 'amber', ENTREGADO: 'green', ENVIADO_AYUNTAMIENTO: 'blue', DESECHADO: 'gray' };
const INVALIDATE = ['lost-items', 'alerts'];

export function LostItemsPage() {
  const { isManager } = useAuth();
  const list = useListParams(MULTI, 'foundAt,desc');
  const [editing, setEditing] = useState<LostItem | 'new' | null>(null);
  const [resolving, setResolving] = useState<LostItem | null>(null);
  const [deleting, setDeleting] = useState<LostItem | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['lost-items', 'list', list.query],
    queryFn: () => lostItemsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => lostItemsApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Registro eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Objetos perdidos"
        description="Registro de lo que se encuentra en tienda, dónde se guarda y a quién se entrega."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Registrar objeto
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar en descripción, dueño, DNI…" />
            </div>
            <FilterSelect value={list.get('category')} onChange={(category) => list.setFilters({ category })} placeholder="Todas las categorías" options={LOST_CATEGORY_LABEL} />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <div className="flex flex-wrap items-center gap-x-6 gap-y-2">
            <ChipGroup label="Estado" options={LOST_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
            <ChipGroup
              label="Avisos"
              options={{ true: 'Más de 30 días en custodia' }}
              selected={list.get('longInCustody') ? ['true'] : []}
              onToggle={() => list.setFilters({ longInCustody: list.get('longInCustody') ? null : 'true' })}
            />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay objetos" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Registra el primero con el botón de arriba.'} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className={thClass}>#</th>
                    <th className={thClass}>Objeto</th>
                    <SortHeader field="foundAt" sort={list.sort} onSort={list.setSort}>
                      Encontrado
                    </SortHeader>
                    <th className={thClass}>Guardado en</th>
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((item) => (
                    <tr key={item.id} className="hover:bg-slate-50">
                      <td className={`${tdClass} font-mono text-xs text-slate-500`}>{item.id}</td>
                      <td className={tdClass}>
                        <p className="max-w-sm font-medium text-slate-900">{item.description}</p>
                        <p className="text-xs text-slate-500">{LOST_CATEGORY_LABEL[item.category]}</p>
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {formatDateTime(item.foundAt)}
                        <p className="text-xs text-slate-500">
                          {ZONE_LABEL[item.foundZone]}
                          {item.foundBy && ` · ${item.foundBy}`}
                        </p>
                      </td>
                      <td className={`${tdClass} text-slate-600`}>{item.storageLocation ?? '—'}</td>
                      <td className={tdClass}>
                        <div className="flex flex-col items-start gap-1">
                          <Badge tone={STATUS_TONE[item.status]} dot>
                            {LOST_STATUS_LABEL[item.status]}
                          </Badge>
                          {item.status === 'EN_CUSTODIA' ? (
                            <span className={`text-xs ${item.longInCustody ? 'font-semibold text-red-600' : 'text-slate-500'}`}>
                              {item.daysInCustody === 0 ? 'Desde hoy' : `${item.daysInCustody} día${item.daysInCustody === 1 ? '' : 's'}`}
                            </span>
                          ) : (
                            <span className="text-xs text-slate-500">
                              {formatDateTime(item.resolvedAt)}
                              {item.ownerName && (
                                <>
                                  <br />a {item.ownerName}
                                  {item.ownerDocument && ` (${item.ownerDocument})`}
                                </>
                              )}
                            </span>
                          )}
                        </div>
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex items-center justify-end gap-1">
                          {item.status === 'EN_CUSTODIA' && (
                            <>
                              <Button size="sm" onClick={() => setResolving(item)}>
                                <PackageCheck className="h-3.5 w-3.5" /> Entregar / cerrar
                              </Button>
                              <EditButton onClick={() => setEditing(item)} />
                            </>
                          )}
                          {isManager && <DeleteButton onClick={() => setDeleting(item)} />}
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

      {editing && <LostItemFormModal item={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {resolving && <ResolveModal item={resolving} onClose={() => setResolving(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar registro"
        message={deleting && `Se eliminará el registro #${deleting.id} (${deleting.description}).`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function LostItemFormModal({ item, onClose }: { item?: LostItem; onClose: () => void }) {
  const [form, setForm] = useState({
    description: item?.description ?? '',
    category: item?.category ?? ('CARTERA_DOCUMENTACION' as LostItemCategory),
    foundAt: item ? toDateTimeInput(item.foundAt) : nowInput(),
    foundZone: item?.foundZone ?? ('CAJAS' as StoreZone),
    foundBy: item?.foundBy ?? '',
    storageLocation: item?.storageLocation ?? 'Oficina de seguridad',
  });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(() => (item ? lostItemsApi.update(item.id, form) : lostItemsApi.create(form)), {
    invalidate: INVALIDATE,
    success: item ? 'Cambios guardados' : 'Objeto registrado',
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="lost-form"
      title={item ? `Editar objeto #${item.id}` : 'Registrar objeto encontrado'}
      submitLabel={item ? 'Guardar cambios' : 'Registrar'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Descripción" htmlFor="li-desc" hint="Marca, color, contenido… lo necesario para reconocerlo">
        <Textarea id="li-desc" required maxLength={500} value={form.description} onChange={(e) => set('description', e.target.value)} className="min-h-[72px]" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Categoría" htmlFor="li-cat">
          <Select id="li-cat" value={form.category} onChange={(e) => set('category', e.target.value)}>
            <Options labels={LOST_CATEGORY_LABEL} />
          </Select>
        </Field>
        <Field label="Cuándo" htmlFor="li-when">
          <Input id="li-when" type="datetime-local" required max={nowInput()} value={form.foundAt} onChange={(e) => set('foundAt', e.target.value)} />
        </Field>
        <Field label="Dónde se encontró" htmlFor="li-zone">
          <Select id="li-zone" value={form.foundZone} onChange={(e) => set('foundZone', e.target.value)}>
            <Options labels={ZONE_LABEL} />
          </Select>
        </Field>
        <Field label="Quién lo encontró" htmlFor="li-by">
          <Input id="li-by" maxLength={100} value={form.foundBy} onChange={(e) => set('foundBy', e.target.value)} placeholder="Cajera, cliente, vigilante…" />
        </Field>
      </div>
      <Field label="Dónde se guarda" htmlFor="li-store">
        <Input id="li-store" maxLength={100} value={form.storageLocation} onChange={(e) => set('storageLocation', e.target.value)} />
      </Field>
    </FormModal>
  );
}

const RESOLVE_OPTIONS: Partial<Record<LostItemStatus, string>> = {
  ENTREGADO: 'Entregado a su dueño',
  ENVIADO_AYUNTAMIENTO: 'Enviado a objetos perdidos del Ayuntamiento',
  DESECHADO: 'Desechado (perecedero o sin valor)',
};

function ResolveModal({ item, onClose }: { item: LostItem; onClose: () => void }) {
  const [form, setForm] = useState({ status: 'ENTREGADO' as LostItemStatus, ownerName: '', ownerDocument: '', ownerPhone: '', notes: '' });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));
  const toOwner = form.status === 'ENTREGADO';

  const resolve = useApiMutation(() => lostItemsApi.resolve(item.id, form), {
    invalidate: INVALIDATE,
    success: 'Objeto cerrado',
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="resolve-form"
      title={`Objeto #${item.id}: ¿qué se ha hecho con él?`}
      submitLabel="Guardar"
      loading={resolve.isPending}
      error={resolve.error ? errorMessage(resolve.error) : null}
      onSubmit={() => resolve.mutate()}
      onClose={onClose}
    >
      <p className="rounded-md bg-slate-50 px-3 py-2 text-sm text-slate-600">{item.description}</p>
      <Field label="Resultado" htmlFor="rs-status">
        <Select id="rs-status" value={form.status} onChange={(e) => set('status', e.target.value)}>
          <Options labels={RESOLVE_OPTIONS} />
        </Select>
      </Field>
      {toOwner && (
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <Field label="Nombre de quien lo recoge" htmlFor="rs-name">
              <Input id="rs-name" required maxLength={100} value={form.ownerName} onChange={(e) => set('ownerName', e.target.value)} />
            </Field>
          </div>
          <Field label="DNI / NIE" htmlFor="rs-doc" hint="Obligatorio: comprueba el documento">
            <Input id="rs-doc" required maxLength={30} value={form.ownerDocument} onChange={(e) => set('ownerDocument', e.target.value.toUpperCase())} />
          </Field>
          <Field label="Teléfono" htmlFor="rs-phone">
            <Input id="rs-phone" type="tel" maxLength={30} value={form.ownerPhone} onChange={(e) => set('ownerPhone', e.target.value)} />
          </Field>
        </div>
      )}
      <Field label="Observaciones" htmlFor="rs-notes">
        <Textarea id="rs-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}
