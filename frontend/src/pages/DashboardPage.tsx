import { useState, type ReactNode } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { AlertOctagon, AlertTriangle, ArrowRight, CalendarClock, FilePlus2 } from 'lucide-react';
import { DailyBarChart, RankingBars } from '../components/Charts';
import { AlertsPanel } from '../components/AlertsPanel';
import { incidentsApi, shiftsApi } from '../api/endpoints';
import { useAuth } from '../auth/AuthContext';
import { Card } from '../components/ui/Table';
import { IncidentStatusBadge, PriorityBadge, ShiftStatusBadge } from '../components/ui/Badges';
import { Spinner } from '../components/ui/Spinner';
import { TYPE_LABEL, ZONE_LABEL } from '../lib/labels';
import { formatDay, formatRelative, formatTime, isoDate } from '../lib/format';
import { humanize } from '../lib/useApiMutation';


function StatCard({ label, value, icon, tone, to }: { label: string; value?: number; icon: ReactNode; tone: string; to: string }) {
  return (
    <Link to={to} className="group">
      <Card className="flex items-center gap-4 p-5 transition-shadow group-hover:shadow-md">
        <div className={`flex h-11 w-11 items-center justify-center rounded-lg ${tone}`}>{icon}</div>
        <div>
          <p className="text-sm text-slate-500">{label}</p>
          <p className="text-2xl font-semibold text-slate-900">{value ?? <Spinner className="h-5 w-5" />}</p>
        </div>
      </Card>
    </Link>
  );
}

export function DashboardPage() {
  const { user } = useAuth();
  const today = isoDate(new Date());

  const [days, setDays] = useState(14);
  const stats = useQuery({
    queryKey: ['incidents', 'stats', days],
    queryFn: () => incidentsApi.stats(days),
    placeholderData: keepPreviousData,
  });
  const latest = useQuery({
    queryKey: ['incidents', 'latest'],
    queryFn: () => incidentsApi.search({ size: 6, sort: 'createdAt,desc' }),
  });
  const shifts = useQuery({
    queryKey: ['my-shifts', 'upcoming-dashboard', today],
    queryFn: () => shiftsApi.mine({ from: today, status: ['PROGRAMADO', 'EN_CURSO'], size: 4, sort: 'startTime,asc' }),
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Hola, {user?.username}</h1>
          <p className="mt-1 text-sm text-slate-500">Resumen de la actividad de seguridad del centro.</p>
        </div>
        <Link
          to="/incidencias?nueva=1"
          className="inline-flex h-9 items-center gap-2 rounded-md bg-brand-600 px-3.5 text-sm font-medium text-white shadow-sm hover:bg-brand-700"
        >
          <FilePlus2 className="h-4 w-4" /> Registrar incidencia
        </Link>
      </div>

      <AlertsPanel />

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard
          label="Incidencias activas"
          value={stats.data?.active}
          icon={<AlertTriangle className="h-5 w-5 text-amber-600" />}
          tone="bg-amber-50"
          to="/incidencias?status=ABIERTA&status=EN_CURSO"
        />
        <StatCard
          label="Críticas sin resolver"
          value={stats.data?.criticalActive}
          icon={<AlertOctagon className="h-5 w-5 text-red-600" />}
          tone="bg-red-50"
          to="/incidencias?status=ABIERTA&status=EN_CURSO&priority=CRITICA"
        />
        <StatCard
          label="Registradas hoy"
          value={stats.data?.today}
          icon={<FilePlus2 className="h-5 w-5 text-brand-600" />}
          tone="bg-brand-50"
          to={`/incidencias?from=${today}`}
        />
      </div>

      <div className="grid gap-6 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <div className="flex items-center justify-between gap-3 border-b border-slate-200 px-5 py-4">
            <div>
              <h2 className="text-sm font-semibold text-slate-900">Incidencias registradas por día</h2>
              {stats.data && (
                <p className="text-xs text-slate-500">
                  {stats.data.daily.reduce((s, d) => s + d.count, 0)} en los últimos {stats.data.days} días
                </p>
              )}
            </div>
            <div className="flex rounded-md p-0.5 ring-1 ring-inset ring-slate-200" role="group" aria-label="Periodo">
              {[7, 14, 30].map((d) => (
                <button
                  key={d}
                  onClick={() => setDays(d)}
                  aria-pressed={days === d}
                  className={`rounded px-2.5 py-1 text-xs font-medium ${days === d ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-100'}`}
                >
                  {d} días
                </button>
              ))}
            </div>
          </div>
          <div className="px-5 pb-4 pt-6">
            {stats.data ? (
              <DailyBarChart data={stats.data.daily} linkFor={(date) => `/incidencias?from=${date}&to=${date}`} />
            ) : (
              <div className="flex h-48 items-center justify-center">
                <Spinner className="h-6 w-6" />
              </div>
            )}
          </div>
        </Card>

        <Card>
          <div className="border-b border-slate-200 px-5 py-4">
            <h2 className="text-sm font-semibold text-slate-900">Zonas con más incidencias</h2>
            <p className="text-xs text-slate-500">Últimos {days} días</p>
          </div>
          <div className="px-3 py-3">
            {!stats.data ? (
              <div className="flex h-40 items-center justify-center">
                <Spinner className="h-6 w-6" />
              </div>
            ) : stats.data.byZone.length === 0 ? (
              <p className="py-10 text-center text-sm text-slate-500">Sin incidencias en este periodo.</p>
            ) : (
              <RankingBars
                items={stats.data.byZone.slice(0, 6).map((z) => ({
                  key: z.zone,
                  label: ZONE_LABEL[z.zone],
                  count: z.count,
                  to: `/incidencias?zone=${z.zone}&from=${stats.data.daily[0].date}`,
                }))}
              />
            )}
          </div>
        </Card>
      </div>

      <div className="grid gap-6 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4">
            <h2 className="text-sm font-semibold text-slate-900">Últimas incidencias</h2>
            <Link to="/incidencias" className="inline-flex items-center gap-1 text-sm font-medium text-brand-600 hover:text-brand-700">
              Ver todas <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
          {latest.isLoading ? (
            <div className="flex justify-center py-10">
              <Spinner className="h-6 w-6" />
            </div>
          ) : latest.data?.content.length ? (
            <ul className="divide-y divide-slate-100">
              {latest.data.content.map((incident) => (
                <li key={incident.id}>
                  <Link to={`/incidencias/${incident.id}`} className="flex items-start gap-4 px-5 py-3.5 hover:bg-slate-50">
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-slate-900">{incident.description}</p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        {TYPE_LABEL[incident.type]} · {ZONE_LABEL[incident.zone]} · {formatRelative(incident.createdAt)}
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-2">
                      <PriorityBadge priority={incident.priority} />
                      <IncidentStatusBadge status={incident.status} />
                    </div>
                  </Link>
                </li>
              ))}
            </ul>
          ) : (
            <p className="px-5 py-10 text-center text-sm text-slate-500">Todavía no hay incidencias registradas.</p>
          )}
        </Card>

        <Card>
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4">
            <h2 className="text-sm font-semibold text-slate-900">Mis próximos turnos</h2>
            <Link to="/mis-turnos" className="inline-flex items-center gap-1 text-sm font-medium text-brand-600 hover:text-brand-700">
              Ver <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
          {shifts.isLoading ? (
            <div className="flex justify-center py-10">
              <Spinner className="h-6 w-6" />
            </div>
          ) : shifts.data?.content.length ? (
            <ul className="divide-y divide-slate-100">
              {shifts.data.content.map((shift) => (
                <li key={shift.id} className="flex items-center gap-3 px-5 py-3.5">
                  <CalendarClock className="h-5 w-5 shrink-0 text-slate-400" />
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-medium capitalize text-slate-900">{formatDay(shift.startTime)}</p>
                    <p className="text-xs text-slate-500">
                      {formatTime(shift.startTime)}–{formatTime(shift.endTime)} · {humanize(shift.shiftType)} · {ZONE_LABEL[shift.zone]}
                    </p>
                  </div>
                  <ShiftStatusBadge status={shift.status} />
                </li>
              ))}
            </ul>
          ) : (
            <p className="px-5 py-10 text-center text-sm text-slate-500">No tienes turnos programados.</p>
          )}
        </Card>
      </div>
    </div>
  );
}
