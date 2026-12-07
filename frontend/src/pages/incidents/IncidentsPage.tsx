import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Plus } from 'lucide-react';
import { incidentsApi } from '../../api/endpoints';
import { useAuth } from '../../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Button } from '../../components/ui/Button';
import { IncidentStatusBadge, PriorityBadge } from '../../components/ui/Badges';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { INCIDENT_STATUS_LABEL, PRIORITY_LABEL, TYPE_LABEL, ZONE_LABEL } from '../../lib/labels';
import { formatDateTime } from '../../lib/format';
import { useListParams } from '../../lib/useListParams';
import { IncidentFormModal } from './IncidentFormModal';

const MULTI = ['status', 'priority'];

export function IncidentsPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const list = useListParams(MULTI, 'createdAt,desc');
  const [searchParams, setSearchParams] = useSearchParams();

  // ?nueva=1 abre el formulario (enlace "Registrar incidencia" del panel)
  const creating = searchParams.get('nueva') === '1';
  const { nueva: _ignored, ...query } = list.query;
  const setCreating = (open: boolean) =>
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev);
        if (open) next.set('nueva', '1');
        else next.delete('nueva');
        return next;
      },
      { replace: true },
    );

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['incidents', 'list', query],
    queryFn: () => incidentsApi.search(query),
    placeholderData: keepPreviousData,
  });

  const activeFilters = list.activeFilters - (creating ? 1 : 0);

  return (
    <>
      <PageHeader
        title="Incidencias"
        description="Todo lo ocurrido en el centro, de lo más reciente a lo más antiguo."
        actions={
          <Button onClick={() => setCreating(true)}>
            <Plus className="h-4 w-4" /> Nueva incidencia
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
            <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar en la descripción" />
            <FilterSelect value={list.get('type')} onChange={(type) => list.setFilters({ type })} placeholder="Todos los tipos" options={TYPE_LABEL} />
            <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <div className="flex flex-col gap-2 lg:flex-row lg:flex-wrap lg:gap-x-6">
            <ChipGroup label="Estado" options={INCIDENT_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
            <ChipGroup label="Prioridad" options={PRIORITY_LABEL} selected={list.getAll('priority')} onToggle={(v) => list.toggle('priority', v)} />
            <ChipGroup
              label="Autor"
              options={{ mine: 'Solo las mías' }}
              selected={user && list.get('reportedBy') === user.username ? ['mine'] : []}
              onToggle={() => list.setFilters({ reportedBy: list.get('reportedBy') ? null : (user?.username ?? null) })}
            />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState
            title="No hay incidencias"
            description={activeFilters ? 'Prueba a quitar algún filtro.' : 'Cuando se registre una incidencia aparecerá aquí.'}
          />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="id" sort={list.sort} onSort={list.setSort}>
                      #
                    </SortHeader>
                    <th className={thClass}>Descripción</th>
                    <SortHeader field="type" sort={list.sort} onSort={list.setSort}>
                      Tipo
                    </SortHeader>
                    <SortHeader field="zone" sort={list.sort} onSort={list.setSort}>
                      Zona
                    </SortHeader>
                    <th className={thClass}>Prioridad</th>
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <th className={thClass}>Registrada por</th>
                    <SortHeader field="createdAt" sort={list.sort} onSort={list.setSort}>
                      Fecha
                    </SortHeader>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((incident) => (
                    <tr
                      key={incident.id}
                      onClick={() => navigate(`/incidencias/${incident.id}`)}
                      onKeyDown={(e) => e.key === 'Enter' && navigate(`/incidencias/${incident.id}`)}
                      tabIndex={0}
                      className="cursor-pointer hover:bg-slate-50 focus:bg-slate-50 focus:outline-none"
                    >
                      <td className={`${tdClass} text-slate-500`}>{incident.id}</td>
                      <td className={`${tdClass} max-w-xs`}>
                        <p className="truncate font-medium text-slate-900" title={incident.description}>
                          {incident.description}
                        </p>
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>{TYPE_LABEL[incident.type]}</td>
                      <td className={`${tdClass} whitespace-nowrap`}>{ZONE_LABEL[incident.zone]}</td>
                      <td className={tdClass}>
                        <PriorityBadge priority={incident.priority} />
                      </td>
                      <td className={tdClass}>
                        <IncidentStatusBadge status={incident.status} />
                      </td>
                      <td className={`${tdClass} text-slate-600`}>{incident.reportedBy}</td>
                      <td className={`${tdClass} whitespace-nowrap text-slate-600`}>{formatDateTime(incident.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
          </>
        )}
      </Card>

      {creating && <IncidentFormModal onClose={() => setCreating(false)} />}
    </>
  );
}
