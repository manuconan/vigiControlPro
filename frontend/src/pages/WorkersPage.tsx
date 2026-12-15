import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Plus } from 'lucide-react';
import { workersApi } from '../api/endpoints';
import type { ContractorWorker } from '../api/types';
import { FilterBar, FilterSelect, SearchInput } from '../components/Filters';
import { Badge } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Textarea } from '../components/ui/Form';
import { Check, DeleteButton, EditButton, FormModal } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const INVALIDATE = ['workers'];
const ACTIVE_OPTIONS = { true: 'Activos', false: 'Dados de baja' };

/**
 * Fichero de trabajadores de contratas (solo ADMIN).
 * Cada trabajador se da de alta una vez; después, al registrar su entrada en
 * «Contratas y visitas», basta con escribir su nombre o su DNI.
 */
export function WorkersPage() {
  const list = useListParams([], 'fullName,asc');
  const [editing, setEditing] = useState<ContractorWorker | 'new' | null>(null);
  const [deleting, setDeleting] = useState<ContractorWorker | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['workers', 'list', list.query],
    queryFn: () => workersApi.search(list.query),
    placeholderData: keepPreviousData,
  });
  const { data: companies = [] } = useQuery({ queryKey: ['workers', 'companies'], queryFn: workersApi.companies });

  const remove = useApiMutation((id: number) => workersApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Trabajador eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Fichero de trabajadores de contratas"
        description="Limpieza, mantenimiento, cafetería… Se dan de alta una vez y luego se eligen al registrar la entrada."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Nuevo trabajador
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Nombre, DNI o empresa…" />
            </div>
            <FilterSelect
              value={list.get('company')}
              onChange={(company) => list.setFilters({ company })}
              placeholder="Todas las empresas"
              options={Object.fromEntries(companies.map((c) => [c, c]))}
            />
            <FilterSelect value={list.get('active')} onChange={(active) => list.setFilters({ active })} placeholder="Activos y de baja" options={ACTIVE_OPTIONS} />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState
            title="No hay trabajadores"
            description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Da de alta a los trabajadores habituales de cada contrata.'}
          />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="fullName" sort={list.sort} onSort={list.setSort}>
                      Nombre
                    </SortHeader>
                    <SortHeader field="document" sort={list.sort} onSort={list.setSort}>
                      DNI / NIE
                    </SortHeader>
                    <SortHeader field="company" sort={list.sort} onSort={list.setSort}>
                      Empresa
                    </SortHeader>
                    <th className={thClass}>Estado</th>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((w) => (
                    <tr key={w.id} className="hover:bg-slate-50">
                      <td className={tdClass}>
                        <p className="font-medium text-slate-900">{w.fullName}</p>
                        {w.notes && <p className="text-xs text-slate-500">{w.notes}</p>}
                      </td>
                      <td className={`${tdClass} font-mono text-xs`}>{w.document}</td>
                      <td className={tdClass}>{w.company}</td>
                      <td className={tdClass}>
                        <div className="flex flex-wrap gap-1">
                          {w.active ? <Badge tone="green">Activo</Badge> : <Badge tone="gray">De baja</Badge>}
                          {w.inside && (
                            <Badge tone="blue" dot>
                              Dentro ahora
                            </Badge>
                          )}
                        </div>
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex items-center justify-end gap-1">
                          <EditButton onClick={() => setEditing(w)} />
                          <DeleteButton onClick={() => setDeleting(w)} />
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

      {editing && <WorkerFormModal worker={editing === 'new' ? undefined : editing} companies={companies} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar trabajador"
        message={
          deleting && (
            <>
              Se eliminará a <strong>{deleting.fullName}</strong> del fichero. Si ya tiene entradas registradas no se podrá borrar: en ese caso
              edítalo y desmarca «Activo».
            </>
          )
        }
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function WorkerFormModal({ worker, companies, onClose }: { worker?: ContractorWorker; companies: string[]; onClose: () => void }) {
  const [form, setForm] = useState({
    fullName: worker?.fullName ?? '',
    document: worker?.document ?? '',
    company: worker?.company ?? '',
    active: worker?.active ?? true,
    notes: worker?.notes ?? '',
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(() => (worker ? workersApi.update(worker.id, form) : workersApi.create(form)), {
    invalidate: INVALIDATE,
    success: worker ? 'Cambios guardados' : `${form.fullName} dado de alta`,
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="worker-form"
      title={worker ? 'Editar trabajador' : 'Nuevo trabajador'}
      submitLabel={worker ? 'Guardar cambios' : 'Dar de alta'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Nombre y apellidos" htmlFor="w-name">
        <Input id="w-name" required maxLength={100} value={form.fullName} onChange={(e) => set('fullName', e.target.value)} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="DNI / NIE" htmlFor="w-doc" hint="Con o sin puntos y guion: se guarda sin ellos">
          <Input id="w-doc" required maxLength={30} value={form.document} onChange={(e) => set('document', e.target.value.toUpperCase())} />
        </Field>
        <Field label="Empresa" htmlFor="w-company">
          {/* datalist: sugiere las empresas ya usadas para no escribir "Eulen", "EULEN" y "Eulen S.A." */}
          <Input id="w-company" required maxLength={100} list="w-companies" value={form.company} onChange={(e) => set('company', e.target.value)} />
          <datalist id="w-companies">
            {companies.map((c) => (
              <option key={c} value={c} />
            ))}
          </datalist>
        </Field>
      </div>
      <Field label="Observaciones" htmlFor="w-notes">
        <Textarea id="w-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" placeholder="Turno de mañana, puertas automáticas…" />
      </Field>
      {worker && <Check checked={form.active} onChange={(v) => set('active', v)} label="Activo (sigue viniendo a la tienda)" />}
    </FormModal>
  );
}
