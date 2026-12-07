import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Plus, Repeat2 } from 'lucide-react';
import { theftsApi } from '../../api/endpoints';
import type { Theft } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Badge } from '../../components/ui/Badges';
import { Button } from '../../components/ui/Button';
import { DeleteButton, EditButton, MiniStat, Tabs } from '../../components/ui/Kit';
import { ConfirmDialog } from '../../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { AGE_LABEL, METHOD_LABEL, SECTION_LABEL, SEX_LABEL, ZONE_LABEL } from '../../lib/labels';
import { formatDateTime, formatMoney } from '../../lib/format';
import { useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';
import { AnalysisTab } from './AnalysisTab';
import { PackagingTab } from './PackagingTab';
import { TheftFormModal } from './TheftFormModal';

type View = 'hurtos' | 'envoltorios' | 'analisis';

export function TheftsPage() {
  const [view, setView] = useState<View>('hurtos');
  const [, setSearchParams] = useSearchParams();

  const changeView = (v: View) => {
    setView(v);
    setSearchParams(new URLSearchParams(), { replace: true });
  };

  return (
    <>
      <PageHeader
        title="Hurtos y retenciones"
        description="Hurtos detectados, envoltorios y blísteres encontrados en tienda, y el análisis de dónde, cuándo y cómo roban."
      />
      <Tabs
        value={view}
        onChange={changeView}
        tabs={{ hurtos: 'Hurtos e intervenciones', envoltorios: 'Blísteres y envoltorios', analisis: 'Análisis y perfil' }}
      />
      {view === 'hurtos' && <TheftList />}
      {view === 'envoltorios' && <PackagingTab />}
      {view === 'analisis' && <AnalysisTab />}
    </>
  );
}

const INVALIDATE = ['thefts'];
const NO_MULTI: string[] = [];
const FLAGS = { detained: 'Con retención', policeNotified: 'Con aviso a policía' };

/** "Hombre · 26 a 35 · en pareja" */
function profileText(t: Theft) {
  const parts = [
    t.suspectSex && SEX_LABEL[t.suspectSex],
    t.suspectAge && `${AGE_LABEL[t.suspectAge]} años`.replace('Menor de 18 años', 'Menor'),
    t.suspectsCount && (t.suspectsCount === 1 ? 'solo/a' : t.suspectsCount === 2 ? 'en pareja' : `grupo de ${t.suspectsCount}`),
  ].filter(Boolean);
  return parts.join(' · ');
}

function TheftList() {
  const { isManager } = useAuth();
  const list = useListParams(NO_MULTI,'occurredAt,desc');
  const [editing, setEditing] = useState<Theft | 'new' | null>(null);
  const [deleting, setDeleting] = useState<Theft | null>(null);

  const stats = useQuery({ queryKey: ['thefts', 'stats'], queryFn: () => theftsApi.stats(30) });
  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['thefts', 'list', list.query],
    queryFn: () => theftsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => theftsApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Registro eliminado',
    onSuccess: () => setDeleting(null),
  });

  const flags = (['detained', 'policeNotified'] as const).filter((k) => list.get(k) === 'true');
  const s = stats.data;
  const topZone = s?.byZone.reduce<(typeof s.byZone)[number] | undefined>((top, z) => (!top || z.count > top.count ? z : top), undefined);

  return (
    <>
      <div className="mb-6 grid grid-cols-2 gap-4 lg:grid-cols-4">
        <MiniStat label="Hurtos (30 días)" value={s ? s.count : '—'} hint={s ? `${s.detained} con retención` : undefined} />
        <MiniStat label="Recuperado" value={s ? formatMoney(s.recoveredValue) : '—'} tone="green" />
        <MiniStat label="Perdido" value={s ? formatMoney(s.lostValue) : '—'} tone="red" />
        <MiniStat label="Zona con más casos" value={topZone ? ZONE_LABEL[topZone.zone] : '—'} hint={topZone ? `${topZone.count} caso${topZone.count === 1 ? '' : 's'}` : undefined} />
      </div>

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="flex flex-col gap-3 lg:flex-row lg:items-center">
            <div className="flex-1">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Productos, descripción, nº de denuncia…" />
            </div>
            <div className="grid gap-3 sm:grid-cols-3 lg:w-[38rem]">
              <FilterSelect value={list.get('section')} onChange={(section) => list.setFilters({ section })} placeholder="Todas las secciones" options={SECTION_LABEL} />
              <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
              <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
            </div>
            <Button onClick={() => setEditing('new')}>
              <Plus className="h-4 w-4" /> Registrar hurto
            </Button>
          </div>
          <ChipGroup label="Mostrar" options={FLAGS} selected={flags} onToggle={(k) => list.setFilters({ [k]: list.get(k) ? null : 'true' })} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay hurtos registrados" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Ojalá siga así.'} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="occurredAt" sort={list.sort} onSort={list.setSort}>
                      Cuándo y dónde
                    </SortHeader>
                    <th className={thClass}>Productos</th>
                    <th className={thClass}>Autor</th>
                    <SortHeader field="recoveredValue" sort={list.sort} onSort={list.setSort} className="text-right">
                      Recuperado
                    </SortHeader>
                    <SortHeader field="lostValue" sort={list.sort} onSort={list.setSort} className="text-right">
                      Perdido
                    </SortHeader>
                    <th className={thClass}>Actuación</th>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((t) => (
                    <tr key={t.id} className="align-top hover:bg-slate-50">
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {formatDateTime(t.occurredAt)}
                        <p className="text-xs text-slate-500">{ZONE_LABEL[t.zone]}</p>
                        <p className="text-xs text-slate-400">por {t.registeredBy}</p>
                      </td>
                      <td className={tdClass}>
                        <p className="max-w-xs text-slate-900">{t.products}</p>
                        {t.section && <p className="text-xs text-slate-500">Sección: {SECTION_LABEL[t.section]}</p>}
                        {t.incidentId && (
                          <Link to={`/incidencias/${t.incidentId}`} className="text-xs text-brand-600 hover:underline">
                            Incidencia #{t.incidentId}
                          </Link>
                        )}
                      </td>
                      <td className={tdClass}>
                        {profileText(t) ? <p className="text-slate-700">{profileText(t)}</p> : <p className="text-slate-400">—</p>}
                        {t.method && <p className="text-xs text-slate-500">{METHOD_LABEL[t.method]}</p>}
                        {t.repeatOffender && (
                          <span className="mt-0.5 inline-flex items-center gap-1 text-xs font-medium text-red-600">
                            <Repeat2 className="h-3 w-3" /> Reincidente
                          </span>
                        )}
                        {t.suspectDescription && (
                          <p className="max-w-xs truncate text-xs text-slate-400" title={t.suspectDescription}>
                            {t.suspectDescription}
                          </p>
                        )}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap text-right text-emerald-700`}>{formatMoney(t.recoveredValue)}</td>
                      <td className={`${tdClass} whitespace-nowrap text-right text-red-600`}>{formatMoney(t.lostValue)}</td>
                      <td className={tdClass}>
                        <div className="flex flex-col items-start gap-1">
                          {t.detained && <Badge tone="violet">Retención</Badge>}
                          {t.policeNotified && <Badge tone="blue">Policía avisada</Badge>}
                          {t.complaintNumber && <span className="text-xs text-slate-500">Denuncia {t.complaintNumber}</span>}
                          {!t.detained && !t.policeNotified && <span className="text-slate-400">—</span>}
                        </div>
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex justify-end gap-1">
                          <EditButton onClick={() => setEditing(t)} />
                          {isManager && <DeleteButton onClick={() => setDeleting(t)} />}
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

      {editing && <TheftFormModal theft={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar registro"
        message={deleting && `Se eliminará el hurto del ${formatDateTime(deleting.occurredAt)} (${deleting.products}).`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}
