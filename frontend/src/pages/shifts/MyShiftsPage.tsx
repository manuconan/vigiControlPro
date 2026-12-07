import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { CalendarClock } from 'lucide-react';
import clsx from 'clsx';
import { shiftsApi } from '../../api/endpoints';
import { ShiftStatusBadge } from '../../components/ui/Badges';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination } from '../../components/ui/Table';
import { ZONE_LABEL } from '../../lib/labels';
import { formatDay, formatTime, isoDate } from '../../lib/format';
import { humanize } from '../../lib/useApiMutation';

type View = 'upcoming' | 'history';

export function MyShiftsPage() {
  const [view, setView] = useState<View>('upcoming');
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);

  const today = new Date();
  const yesterday = new Date(today.getTime() - 86_400_000);
  const params =
    view === 'upcoming'
      ? { from: isoDate(today), sort: 'startTime,asc', page, size }
      : { to: isoDate(yesterday), sort: 'startTime,desc', page, size };

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['my-shifts', params],
    queryFn: () => shiftsApi.mine(params),
    placeholderData: keepPreviousData,
  });

  const switchView = (v: View) => {
    setView(v);
    setPage(0);
  };

  return (
    <>
      <PageHeader title="Mis turnos" description="Tus turnos asignados. Si necesitas un cambio, habla con tu supervisor." />

      <Card>
        <div className="flex gap-1 border-b border-slate-200 px-4" role="tablist">
          {(
            [
              ['upcoming', 'Próximos'],
              ['history', 'Historial'],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              role="tab"
              aria-selected={view === key}
              onClick={() => switchView(key)}
              className={clsx(
                '-mb-px border-b-2 px-3 py-3 text-sm font-medium',
                view === key ? 'border-brand-600 text-brand-700' : 'border-transparent text-slate-500 hover:text-slate-800',
              )}
            >
              {label}
            </button>
          ))}
        </div>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title={view === 'upcoming' ? 'No tienes turnos próximos' : 'Aún no hay turnos pasados'} />
        ) : (
          <>
            <ul className={clsx('divide-y divide-slate-100 transition-opacity', isFetching && 'opacity-60')}>
              {data.content.map((shift) => (
                <li key={shift.id} className="flex items-center gap-4 px-5 py-4">
                  <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg bg-brand-50">
                    <CalendarClock className="h-5 w-5 text-brand-600" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-medium capitalize text-slate-900">{formatDay(shift.startTime)}</p>
                    <p className="text-sm text-slate-500">
                      {formatTime(shift.startTime)}–{formatTime(shift.endTime)} · {humanize(shift.shiftType)} · {ZONE_LABEL[shift.zone]}
                    </p>
                  </div>
                  <ShiftStatusBadge status={shift.status} />
                </li>
              ))}
            </ul>
            <Pagination
              page={data}
              onPage={setPage}
              size={size}
              onSize={(s) => {
                setSize(s);
                setPage(0);
              }}
            />
          </>
        )}
      </Card>
    </>
  );
}
