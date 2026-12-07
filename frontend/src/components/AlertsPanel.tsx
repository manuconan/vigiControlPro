import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { BookOpenText, Flame, Footprints, HardHat, KeyRound, PackageSearch, UserCheck, Wrench } from 'lucide-react';
import clsx from 'clsx';
import { alertsApi } from '../api/endpoints';
import { formatRelative } from '../lib/format';
import { Card } from './ui/Table';
import { Spinner } from './ui/Spinner';

/** Resumen de los avisos (se refresca cada minuto); también lo usa el menú lateral */
export function useAlerts() {
  return useQuery({ queryKey: ['alerts'], queryFn: alertsApi.get, refetchInterval: 60_000, staleTime: 20_000 });
}

function Tile({
  to,
  icon,
  label,
  value,
  warning,
  note,
}: {
  to: string;
  icon: ReactNode;
  label: string;
  value: number;
  /** Texto en rojo si hay algo que atender */
  warning?: string | false;
  note?: string;
}) {
  return (
    <Link
      to={to}
      className={clsx(
        'group flex items-start gap-3 rounded-lg p-3 ring-1 ring-inset transition-colors',
        warning ? 'bg-red-50/60 ring-red-200 hover:bg-red-50' : 'ring-slate-200 hover:bg-slate-50',
      )}
    >
      <div className={clsx('mt-0.5 shrink-0', warning ? 'text-red-600' : 'text-slate-400 group-hover:text-slate-600')}>{icon}</div>
      <div className="min-w-0">
        <p className="text-xs text-slate-500">{label}</p>
        <p className="text-lg font-semibold leading-tight text-slate-900">{value}</p>
        {warning ? <p className="text-xs font-medium text-red-600">{warning}</p> : note ? <p className="text-xs text-slate-400">{note}</p> : null}
      </div>
    </Link>
  );
}

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`;

export function AlertsPanel() {
  const { data } = useAlerts();
  const icon = 'h-5 w-5';

  return (
    <Card>
      <div className="border-b border-slate-200 px-5 py-4">
        <h2 className="text-sm font-semibold text-slate-900">Control del turno</h2>
        <p className="text-xs text-slate-500">Lo que hay ahora mismo fuera, dentro o pendiente. En rojo, lo que requiere atención.</p>
      </div>
      {!data ? (
        <div className="flex justify-center py-10">
          <Spinner className="h-6 w-6" />
        </div>
      ) : (
        <div className="grid gap-3 p-4 sm:grid-cols-2 lg:grid-cols-4">
          <Tile
            to="/relevo?unread=true"
            icon={<BookOpenText className={icon} />}
            label="Novedades sin leer"
            value={data.handoverUnread}
            warning={data.handoverUnreadImportant > 0 && plural(data.handoverUnreadImportant, 'importante', 'importantes')}
            note="Libro de relevo"
          />
          <Tile
            to="/llaves?status=PRESTADO"
            icon={<KeyRound className={icon} />}
            label="Llaves entregadas"
            value={data.keysOut}
            warning={data.keysOverdue > 0 && `${data.keysOverdue} con retraso`}
            note={data.keysOut === 0 ? 'Todas en su sitio' : undefined}
          />
          <Tile
            to={data.episNotUsable > 0 ? '/epis?attention=true' : '/epis?status=PRESTADO'}
            icon={<HardHat className={icon} />}
            label="Arneses y EPIs entregados"
            value={data.episOut}
            warning={
              (data.episOverdue > 0 || data.episNotUsable > 0) &&
              [data.episOverdue > 0 && `${data.episOverdue} con retraso`, data.episNotUsable > 0 && `${data.episNotUsable} no aptos o caducados`]
                .filter(Boolean)
                .join(' · ')
            }
          />
          <Tile to="/visitas" icon={<UserCheck className={icon} />} label="Contratas y visitas dentro" value={data.visitorsInside} />
          <Tile
            to="/objetos-perdidos?status=EN_CUSTODIA"
            icon={<PackageSearch className={icon} />}
            label="Objetos en custodia"
            value={data.lostItemsInCustody}
            warning={data.lostItemsLong > 0 && `${data.lostItemsLong} desde hace más de 30 días`}
          />
          <Tile
            to="/mantenimiento?status=PENDIENTE&status=EN_PROCESO"
            icon={<Wrench className={icon} />}
            label="Avisos a mantenimiento abiertos"
            value={data.maintenancePending}
          />
          <Tile
            to="/rondas"
            icon={<Footprints className={icon} />}
            label="Rondas en curso"
            value={data.patrolsInProgress}
            note={data.lastPatrolFinishedAt ? `Última terminada ${formatRelative(data.lastPatrolFinishedAt)}` : 'Aún no hay rondas'}
          />
          <Tile
            to="/contra-incendios?attention=true"
            icon={<Flame className={icon} />}
            label="Contra incendios: a revisar"
            value={data.fireReviewOverdue + data.fireUnchecked + data.fireDeficiencies}
            warning={
              data.fireDeficiencies + data.fireReviewOverdue + data.fireUnchecked > 0 &&
              [
                data.fireDeficiencies > 0 && `${data.fireDeficiencies} con deficiencia`,
                data.fireUnchecked > 0 && `${data.fireUnchecked} sin comprobar este mes`,
                data.fireReviewOverdue > 0 && plural(data.fireReviewOverdue, 'revisión vencida', 'revisiones vencidas'),
              ]
                .filter(Boolean)
                .join(' · ')
            }
            note="Todo al día"
          />
        </div>
      )}
    </Card>
  );
}
