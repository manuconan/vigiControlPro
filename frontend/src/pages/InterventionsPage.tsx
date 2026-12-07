import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { interventionsApi } from '../api/endpoints';
import { ChipGroup, DateRange, FilterBar, SearchInput } from '../components/Filters';
import { InterventionStatusBadge } from '../components/ui/Badges';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { INTERVENTION_STATUS_LABEL } from '../lib/labels';
import { formatDateTime } from '../lib/format';
import { humanize } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const MULTI = ['status'];

export function InterventionsPage() {
  const list = useListParams(MULTI, 'createdAt,desc');

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['interventions', 'list', list.query],
    queryFn: () => interventionsApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  return (
    <>
      <PageHeader title="Intervenciones" description="Actuaciones del equipo sobre cada incidencia. Para añadir una, entra en la incidencia." />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-3">
            <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar en la descripción" />
            <SearchInput value={list.get('username')} onChange={(username) => list.setFilters({ username })} placeholder="Usuario exacto" />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <ChipGroup label="Estado" options={INTERVENTION_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay intervenciones" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : undefined} />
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
                    <th className={thClass}>Tipo</th>
                    <th className={thClass}>Incidencia</th>
                    <th className={thClass}>Usuario</th>
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <SortHeader field="createdAt" sort={list.sort} onSort={list.setSort}>
                      Fecha
                    </SortHeader>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((i) => (
                    <tr key={i.id} className="hover:bg-slate-50">
                      <td className={`${tdClass} text-slate-500`}>{i.id}</td>
                      <td className={`${tdClass} max-w-sm`}>
                        <p className="truncate text-slate-900" title={i.description}>
                          {i.description}
                        </p>
                      </td>
                      <td className={`${tdClass} whitespace-nowrap`}>{humanize(i.type)}</td>
                      <td className={tdClass}>
                        <Link to={`/incidencias/${i.incidentId}`} className="font-medium text-brand-600 hover:text-brand-700">
                          #{i.incidentId}
                        </Link>
                      </td>
                      <td className={`${tdClass} text-slate-600`}>{i.username}</td>
                      <td className={tdClass}>
                        <InterventionStatusBadge status={i.status} />
                      </td>
                      <td className={`${tdClass} whitespace-nowrap text-slate-600`}>{formatDateTime(i.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={data} onPage={list.setPage} size={list.size} onSize={list.setSize} />
          </>
        )}
      </Card>
    </>
  );
}
