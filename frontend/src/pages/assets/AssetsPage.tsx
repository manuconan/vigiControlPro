import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { AlertTriangle, ArrowDownToLine, ArrowUpFromLine, Plus, SlidersHorizontal } from 'lucide-react';
import { assetsApi } from '../../api/endpoints';
import type { Asset, AssetGroup, AssetLoan, AssetStatus } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Badge, type Tone } from '../../components/ui/Badges';
import { Button } from '../../components/ui/Button';
import { DeleteButton, EditButton, Tabs } from '../../components/ui/Kit';
import { ConfirmDialog } from '../../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { ASSET_CATEGORY_LABEL, ASSET_STATUS_LABEL, EPI_CATEGORY_LABEL, ZONE_LABEL } from '../../lib/labels';
import { formatDate, formatDateTime } from '../../lib/format';
import { useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';
import { AssetFormModal, AssetStatusModal, LoanModal, ReturnModal } from './AssetModals';

const STATUS_TONE: Record<AssetStatus, Tone> = { DISPONIBLE: 'green', PRESTADO: 'blue', NO_APTO: 'red', BAJA: 'gray' };

export const AssetStatusBadge = ({ status }: { status: AssetStatus }) => (
  <Badge tone={STATUS_TONE[status]} dot>
    {ASSET_STATUS_LABEL[status]}
  </Badge>
);

const TEXT = {
  LLAVES: {
    title: 'Control de llaves',
    description: 'Quién tiene cada llave, desde cuándo y cuándo tiene que devolverla.',
    item: 'llave',
    newLabel: 'Nueva llave',
    search: 'Buscar por código, nombre o ubicación…',
  },
  EPIS: {
    title: 'Arneses y EPIs',
    description: 'Entrega y recogida de arneses, líneas de vida y cascos, con revisiones y caducidades.',
    item: 'equipo',
    newLabel: 'Nuevo equipo',
    search: 'Buscar por código, nombre, nº de serie…',
  },
} as const;

type View = 'inventario' | 'movimientos';

export function AssetsPage({ group }: { group: AssetGroup }) {
  const [view, setView] = useState<View>('inventario');
  const [, setSearchParams] = useSearchParams();
  const text = TEXT[group];

  const changeView = (v: View) => {
    setView(v);
    setSearchParams(new URLSearchParams(), { replace: true });
  };

  return (
    <>
      <PageHeader title={text.title} description={text.description} />
      <Tabs
        value={view}
        onChange={changeView}
        tabs={{ inventario: 'Inventario', movimientos: 'Entregas y devoluciones' }}
      />
      {view === 'inventario' ? <Inventory group={group} /> : <Loans group={group} />}
    </>
  );
}

// ---------------------------------------------------------------------------------- Inventario

const INVENTORY_MULTI = ['status', 'category'];

function Inventory({ group }: { group: AssetGroup }) {
  const { isManager } = useAuth();
  const text = TEXT[group];
  const defaults = useMemo(() => ({ group }), [group]);
  const list = useListParams(INVENTORY_MULTI, 'code,asc', defaults);

  const [editing, setEditing] = useState<Asset | 'new' | null>(null);
  const [lending, setLending] = useState<Asset | null>(null);
  const [returning, setReturning] = useState<Asset | null>(null);
  const [statusOf, setStatusOf] = useState<Asset | null>(null);
  const [deleting, setDeleting] = useState<Asset | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['assets', 'list', list.query],
    queryFn: () => assetsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => assetsApi.remove(id), {
    invalidate: ['assets', 'alerts'],
    success: 'Eliminado del inventario',
    onSuccess: () => setDeleting(null),
  });

  const isEpis = group === 'EPIS';

  return (
    <>
      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="flex flex-col gap-3 md:flex-row md:items-center">
            <div className="flex-1">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder={text.search} />
            </div>
            <div className="md:w-56">
              <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
            </div>
            {isManager && (
              <Button onClick={() => setEditing('new')}>
                <Plus className="h-4 w-4" /> {text.newLabel}
              </Button>
            )}
          </div>
          <div className="flex flex-wrap items-center gap-x-6 gap-y-2">
            <ChipGroup label="Estado" options={ASSET_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
            {isEpis && (
              <ChipGroup label="Tipo" options={EPI_CATEGORY_LABEL as Record<string, string>} selected={list.getAll('category')} onToggle={(v) => list.toggle('category', v)} />
            )}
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
            title={list.activeFilters ? 'No hay resultados' : `Todavía no hay ningún ${text.item} registrado`}
            description={list.activeFilters ? 'Prueba a quitar algún filtro.' : isManager ? `Da de alta el primero con «${text.newLabel}».` : 'Pide a un supervisor que lo dé de alta.'}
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
                    <SortHeader field="name" sort={list.sort} onSort={list.setSort}>
                      {isEpis ? 'Equipo' : 'Llave'}
                    </SortHeader>
                    <th className={thClass}>Ubicación</th>
                    {isEpis && (
                      <SortHeader field="nextInspection" sort={list.sort} onSort={list.setSort}>
                        Revisión / caducidad
                      </SortHeader>
                    )}
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <th className={thClass}>Lo tiene</th>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((asset) => {
                    const loan = asset.currentLoan;
                    const blocked = asset.expired || asset.inspectionOverdue;
                    return (
                      <tr key={asset.id} className="hover:bg-slate-50">
                        <td className={`${tdClass} whitespace-nowrap font-mono text-xs font-semibold text-slate-900`}>{asset.code}</td>
                        <td className={tdClass}>
                          <p className="font-medium text-slate-900">{asset.name}</p>
                          <p className="text-xs text-slate-500">
                            {isEpis && ASSET_CATEGORY_LABEL[asset.category]}
                            {isEpis && asset.serialNumber && ` · Nº ${asset.serialNumber}`}
                            {asset.notes && <span className="block max-w-xs truncate" title={asset.notes}>{asset.notes}</span>}
                          </p>
                        </td>
                        <td className={`${tdClass} text-slate-600`}>
                          {asset.storageLocation ?? '—'}
                          {asset.zone && <p className="text-xs text-slate-400">{ZONE_LABEL[asset.zone]}</p>}
                        </td>
                        {isEpis && (
                          <td className={`${tdClass} whitespace-nowrap text-xs`}>
                            <p className={asset.inspectionOverdue ? 'font-medium text-red-600' : 'text-slate-600'}>Revisión: {formatDate(asset.nextInspection)}</p>
                            <p className={asset.expired ? 'font-medium text-red-600' : 'text-slate-500'}>Caduca: {formatDate(asset.expiryDate)}</p>
                          </td>
                        )}
                        <td className={tdClass}>
                          <div className="flex flex-col items-start gap-1">
                            <AssetStatusBadge status={asset.status} />
                            {asset.expired && <Badge tone="red">Caducado</Badge>}
                            {asset.inspectionOverdue && <Badge tone="orange">Revisión vencida</Badge>}
                          </div>
                        </td>
                        <td className={tdClass}>
                          {loan ? (
                            <div>
                              <p className="font-medium text-slate-900">{loan.holderName}</p>
                              <p className="text-xs text-slate-500">
                                {loan.holderCompany && `${loan.holderCompany} · `}desde {formatDateTime(loan.deliveredAt)}
                              </p>
                              {loan.dueAt && (
                                <p className={`text-xs ${loan.overdue ? 'font-semibold text-red-600' : 'text-slate-500'}`}>
                                  {loan.overdue && <AlertTriangle className="mr-1 inline h-3 w-3" />}
                                  Devolver antes de {formatDateTime(loan.dueAt)}
                                </p>
                              )}
                            </div>
                          ) : (
                            <span className="text-slate-400">—</span>
                          )}
                        </td>
                        <td className={`${tdClass} text-right`}>
                          <div className="flex items-center justify-end gap-1">
                            {asset.status === 'DISPONIBLE' && (
                              <Button
                                size="sm"
                                onClick={() => setLending(asset)}
                                disabled={blocked}
                                title={blocked ? 'No se puede entregar: está caducado o con la revisión vencida' : 'Registrar la entrega'}
                              >
                                <ArrowUpFromLine className="h-3.5 w-3.5" /> Entregar
                              </Button>
                            )}
                            {asset.status === 'PRESTADO' && loan && (
                              <Button size="sm" variant="secondary" onClick={() => setReturning(asset)}>
                                <ArrowDownToLine className="h-3.5 w-3.5" /> Recoger
                              </Button>
                            )}
                            {isManager && (
                              <>
                                {asset.status !== 'PRESTADO' && (
                                  <Button size="sm" variant="ghost" onClick={() => setStatusOf(asset)} title="Cambiar estado" aria-label="Cambiar estado">
                                    <SlidersHorizontal className="h-4 w-4" />
                                  </Button>
                                )}
                                <EditButton onClick={() => setEditing(asset)} />
                                <DeleteButton onClick={() => setDeleting(asset)} />
                              </>
                            )}
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
          </>
        )}
      </Card>

      {editing && <AssetFormModal group={group} asset={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {lending && <LoanModal asset={lending} onClose={() => setLending(null)} />}
      {returning && returning.currentLoan && <ReturnModal asset={returning} loan={returning.currentLoan} onClose={() => setReturning(null)} />}
      {statusOf && <AssetStatusModal asset={statusOf} onClose={() => setStatusOf(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar del inventario"
        message={
          deleting && (
            <>
              Se eliminará <strong>{deleting.code}</strong> ({deleting.name}). Solo se puede si nunca se ha entregado; si tiene historial, márcalo
              «De baja».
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

// ---------------------------------------------------------------------------------- Movimientos

const OPEN_OPTIONS = { true: 'Solo los que están fuera', false: 'Solo los devueltos' };

function loanBadge(loan: AssetLoan) {
  if (!loan.returnedAt) return loan.overdue ? <Badge tone="red" dot>Con retraso</Badge> : <Badge tone="blue" dot>Fuera</Badge>;
  return loan.returnCondition === 'DANADO' ? <Badge tone="orange">Devuelto dañado</Badge> : <Badge tone="green">Devuelto</Badge>;
}

function Loans({ group }: { group: AssetGroup }) {
  const defaults = useMemo(() => ({ group }), [group]);
  const list = useListParams([], 'deliveredAt,desc', defaults);
  const [returning, setReturning] = useState<AssetLoan | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['assets', 'loans', list.query],
    queryFn: () => assetsApi.loans(list.query),
    placeholderData: keepPreviousData,
  });

  return (
    <Card>
      <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
        <div className="grid gap-3 md:grid-cols-3">
          <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Persona, empresa, DNI o código…" />
          <FilterSelect value={list.get('open')} onChange={(open) => list.setFilters({ open })} placeholder="Todos los movimientos" options={OPEN_OPTIONS} />
          <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
        </div>
        <ChipGroup
          label="Avisos"
          options={{ true: 'Con retraso' }}
          selected={list.get('overdue') ? ['true'] : []}
          onToggle={() => list.setFilters({ overdue: list.get('overdue') ? null : 'true' })}
        />
      </FilterBar>

      {isLoading ? (
        <LoadingRows />
      ) : !data || data.content.length === 0 ? (
        <EmptyState title="No hay movimientos" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Aquí aparecerá cada entrega y devolución.'} />
      ) : (
        <>
          <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
            <table className="min-w-full text-sm">
              <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                <tr>
                  <th className={thClass}>Material</th>
                  <th className={thClass}>Persona</th>
                  <SortHeader field="deliveredAt" sort={list.sort} onSort={list.setSort}>
                    Entregado
                  </SortHeader>
                  <SortHeader field="dueAt" sort={list.sort} onSort={list.setSort}>
                    Devolver antes de
                  </SortHeader>
                  <SortHeader field="returnedAt" sort={list.sort} onSort={list.setSort}>
                    Devuelto
                  </SortHeader>
                  <th className={thClass}>Estado</th>
                  <th className={`${thClass} text-right`} />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((loan) => (
                  <tr key={loan.id} className="hover:bg-slate-50">
                    <td className={tdClass}>
                      <p className="font-mono text-xs font-semibold text-slate-900">{loan.assetCode}</p>
                      <p className="text-xs text-slate-500">{loan.assetName}</p>
                    </td>
                    <td className={tdClass}>
                      <p className="font-medium text-slate-900">{loan.holderName}</p>
                      <p className="text-xs text-slate-500">{[loan.holderCompany, loan.holderDocument].filter(Boolean).join(' · ') || '—'}</p>
                      {loan.reason && <p className="max-w-xs truncate text-xs text-slate-400" title={loan.reason}>{loan.reason}</p>}
                    </td>
                    <td className={`${tdClass} whitespace-nowrap`}>
                      {formatDateTime(loan.deliveredAt)}
                      <p className="text-xs text-slate-400">por {loan.deliveredBy}</p>
                    </td>
                    <td className={`${tdClass} whitespace-nowrap ${loan.overdue ? 'font-medium text-red-600' : 'text-slate-600'}`}>{formatDateTime(loan.dueAt)}</td>
                    <td className={`${tdClass} whitespace-nowrap`}>
                      {loan.returnedAt ? (
                        <>
                          {formatDateTime(loan.returnedAt)}
                          <p className="text-xs text-slate-400">recogido por {loan.receivedBy}</p>
                          {loan.notes && <p className="max-w-xs truncate text-xs text-slate-500" title={loan.notes}>{loan.notes}</p>}
                        </>
                      ) : (
                        <span className="text-slate-400">—</span>
                      )}
                    </td>
                    <td className={tdClass}>{loanBadge(loan)}</td>
                    <td className={`${tdClass} text-right`}>
                      {!loan.returnedAt && (
                        <Button size="sm" variant="secondary" onClick={() => setReturning(loan)}>
                          <ArrowDownToLine className="h-3.5 w-3.5" /> Recoger
                        </Button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
        </>
      )}
      {returning && (
        <ReturnModal
          asset={{ code: returning.assetCode, name: returning.assetName, category: returning.assetCategory }}
          loan={returning}
          onClose={() => setReturning(null)}
        />
      )}
    </Card>
  );
}
