import clsx from 'clsx';
import type { IncidentPriority, IncidentStatus, InterventionStatus, Role, ShiftStatus } from '../../api/types';
import {
  INCIDENT_STATUS_LABEL,
  INTERVENTION_STATUS_LABEL,
  PRIORITY_LABEL,
  ROLE_LABEL,
  SHIFT_STATUS_LABEL,
} from '../../lib/labels';

export type Tone ='gray' | 'blue' | 'amber' | 'green' | 'red' | 'violet' | 'orange';

const TONES: Record<Tone, string> = {
  gray: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  blue: 'bg-blue-50 text-blue-700 ring-blue-600/20',
  amber: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  green: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  red: 'bg-red-50 text-red-700 ring-red-600/20',
  violet: 'bg-violet-50 text-violet-700 ring-violet-600/20',
  orange: 'bg-orange-50 text-orange-700 ring-orange-600/20',
};

export function Badge({ tone, children, dot }: { tone: Tone; children: React.ReactNode; dot?: boolean }) {
  return (
    <span className={clsx('inline-flex items-center gap-1.5 whitespace-nowrap rounded-md px-2 py-0.5 text-xs font-medium ring-1 ring-inset', TONES[tone])}>
      {dot && <span className="h-1.5 w-1.5 rounded-full bg-current" />}
      {children}
    </span>
  );
}

const INCIDENT_STATUS_TONE: Record<IncidentStatus, Tone> = { ABIERTA: 'blue', EN_CURSO: 'amber', RESUELTA: 'green', CERRADA: 'gray' };
const PRIORITY_TONE: Record<IncidentPriority, Tone> = { BAJA: 'gray', MEDIA: 'blue', ALTA: 'orange', CRITICA: 'red' };
const INTERVENTION_TONE: Record<InterventionStatus, Tone> = { ABIERTA: 'blue', EN_CURSO: 'amber', FINALIZADA: 'green', CANCELADA: 'gray' };
const SHIFT_TONE: Record<ShiftStatus, Tone> = { PROGRAMADO: 'blue', EN_CURSO: 'amber', FINALIZADO: 'green', CANCELADO: 'gray' };
const ROLE_TONE: Record<Role, Tone> = { ROLE_ADMIN: 'violet', ROLE_SUPERVISOR: 'blue', ROLE_VIGILANTE: 'gray' };

export const IncidentStatusBadge = ({ status }: { status: IncidentStatus }) => (
  <Badge tone={INCIDENT_STATUS_TONE[status]} dot>
    {INCIDENT_STATUS_LABEL[status]}
  </Badge>
);

export const PriorityBadge = ({ priority }: { priority: IncidentPriority }) => (
  <Badge tone={PRIORITY_TONE[priority]}>{PRIORITY_LABEL[priority]}</Badge>
);

export const InterventionStatusBadge = ({ status }: { status: InterventionStatus }) => (
  <Badge tone={INTERVENTION_TONE[status]} dot>
    {INTERVENTION_STATUS_LABEL[status]}
  </Badge>
);

export const ShiftStatusBadge = ({ status }: { status: ShiftStatus }) => (
  <Badge tone={SHIFT_TONE[status]} dot>
    {SHIFT_STATUS_LABEL[status]}
  </Badge>
);

export const RoleBadge = ({ role }: { role: Role }) => <Badge tone={ROLE_TONE[role]}>{ROLE_LABEL[role]}</Badge>;
