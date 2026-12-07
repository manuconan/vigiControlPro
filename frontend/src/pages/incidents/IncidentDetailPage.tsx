import { useState, type FormEvent } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Link, Navigate, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Lock, Pencil, Trash2 } from 'lucide-react';
import { ApiError } from '../../api/client';
import { incidentsApi, interventionsApi } from '../../api/endpoints';
import type { IncidentStatus, Intervention, InterventionStatus } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { Button } from '../../components/ui/Button';
import { IncidentStatusBadge, InterventionStatusBadge, PriorityBadge } from '../../components/ui/Badges';
import { Field, FormError, Select, Textarea } from '../../components/ui/Form';
import { ConfirmDialog } from '../../components/ui/Modal';
import { FullPageSpinner } from '../../components/ui/Spinner';
import { Card } from '../../components/ui/Table';
import {
  INCIDENT_ACTION_LABEL,
  INCIDENT_TRANSITIONS,
  INTERVENTION_ACTION_LABEL,
  INTERVENTION_TRANSITIONS,
  INTERVENTION_TYPES,
  TYPE_LABEL,
  ZONE_LABEL,
} from '../../lib/labels';
import { formatDateTime, formatRelative } from '../../lib/format';
import { errorMessage, humanize, useApiMutation } from '../../lib/useApiMutation';
import { IncidentFormModal } from './IncidentFormModal';

function Detail({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-1 text-sm text-slate-900">{children}</dd>
    </div>
  );
}

export function IncidentDetailPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const { user, isManager, isAdmin } = useAuth();
  const [editing, setEditing] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const incidentQuery = useQuery({
    queryKey: ['incident', id],
    queryFn: () => incidentsApi.get(id),
    enabled: Number.isFinite(id),
  });
  const interventionsQuery = useQuery({
    queryKey: ['interventions', 'incident', id],
    queryFn: () => interventionsApi.search({ incidentId: id, size: 100, sort: 'createdAt,asc' }),
    enabled: Number.isFinite(id),
  });

  const changeStatus = useApiMutation((status: IncidentStatus) => incidentsApi.setStatus(id, status), {
    invalidate: ['incident', 'incidents'],
    success: 'Estado de la incidencia actualizado',
  });
  const remove = useApiMutation(() => incidentsApi.remove(id), {
    invalidate: ['incidents'],
    success: 'Incidencia eliminada',
    onSuccess: () => navigate('/incidencias', { replace: true }),
  });

  if (!Number.isFinite(id) || (incidentQuery.error instanceof ApiError && incidentQuery.error.status === 404)) {
    return <Navigate to="/404" replace />;
  }
  if (incidentQuery.isLoading) return <FullPageSpinner />;
  if (!incidentQuery.data) {
    return <p className="py-20 text-center text-sm text-slate-500">{errorMessage(incidentQuery.error)}</p>;
  }

  const incident = incidentQuery.data;
  const closed = incident.status === 'CERRADA';
  const interventions = interventionsQuery.data?.content ?? [];

  return (
    <div className="space-y-6">
      <div>
        <Link to="/incidencias" className="inline-flex items-center gap-1 text-sm text-slate-500 hover:text-slate-800">
          <ArrowLeft className="h-4 w-4" /> Incidencias
        </Link>
        <div className="mt-2 flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl font-semibold text-slate-900">Incidencia #{incident.id}</h1>
              <IncidentStatusBadge status={incident.status} />
              <PriorityBadge priority={incident.priority} />
            </div>
            <p className="mt-1 text-sm text-slate-500">
              Registrada por <strong className="font-medium text-slate-700">{incident.reportedBy}</strong> {formatRelative(incident.createdAt)}
            </p>
          </div>
          {isManager && (
            <div className="flex gap-2">
              <Button variant="secondary" onClick={() => setEditing(true)} disabled={closed} title={closed ? 'Reábrela para editarla' : undefined}>
                <Pencil className="h-4 w-4" /> Editar
              </Button>
              <Button
                variant="secondary"
                onClick={() => setDeleting(true)}
                disabled={interventions.length > 0}
                title={interventions.length > 0 ? 'Tiene intervenciones: ciérrala en lugar de borrarla' : undefined}
              >
                <Trash2 className="h-4 w-4" /> Eliminar
              </Button>
            </div>
          )}
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Card className="p-5">
            <h2 className="text-sm font-semibold text-slate-900">Descripción</h2>
            <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-slate-700">{incident.description}</p>
          </Card>

          <Card>
            <div className="border-b border-slate-200 px-5 py-4">
              <h2 className="text-sm font-semibold text-slate-900">Intervenciones ({interventions.length})</h2>
            </div>
            {interventionsQuery.isLoading ? null : interventions.length === 0 ? (
              <p className="px-5 py-8 text-center text-sm text-slate-500">Aún no se ha registrado ninguna actuación.</p>
            ) : (
              <ol className="divide-y divide-slate-100">
                {interventions.map((intervention) => (
                  <InterventionItem
                    key={intervention.id}
                    intervention={intervention}
                    canEdit={isManager || intervention.username === user?.username}
                    canDelete={isAdmin}
                  />
                ))}
              </ol>
            )}
            {closed ? (
              <p className="flex items-center gap-2 border-t border-slate-200 bg-slate-50 px-5 py-3 text-sm text-slate-500 rounded-b-xl">
                <Lock className="h-4 w-4" /> La incidencia está cerrada: no admite nuevas intervenciones.
              </p>
            ) : (
              <NewInterventionForm incidentId={incident.id} />
            )}
          </Card>
        </div>

        <div className="space-y-6">
          <Card className="p-5">
            <dl className="space-y-4">
              <Detail label="Tipo">{TYPE_LABEL[incident.type]}</Detail>
              <Detail label="Zona">{ZONE_LABEL[incident.zone]}</Detail>
              <Detail label="Creada">{formatDateTime(incident.createdAt)}</Detail>
              <Detail label="Última modificación">{formatDateTime(incident.updatedAt)}</Detail>
            </dl>
          </Card>

          {isManager && INCIDENT_TRANSITIONS[incident.status].length > 0 && (
            <Card className="p-5">
              <h2 className="text-sm font-semibold text-slate-900">Cambiar estado</h2>
              <div className="mt-3 flex flex-col gap-2">
                {INCIDENT_TRANSITIONS[incident.status].map((next) => (
                  <Button
                    key={next}
                    variant={next === 'RESUELTA' ? 'primary' : 'secondary'}
                    loading={changeStatus.isPending && changeStatus.variables === next}
                    disabled={changeStatus.isPending}
                    onClick={() => changeStatus.mutate(next)}
                  >
                    {INCIDENT_ACTION_LABEL[next]}
                  </Button>
                ))}
              </div>
            </Card>
          )}
        </div>
      </div>

      {editing && <IncidentFormModal incident={incident} onClose={() => setEditing(false)} />}
      <ConfirmDialog
        open={deleting}
        title="Eliminar incidencia"
        message={`Se eliminará la incidencia #${incident.id}. Esta acción no se puede deshacer.`}
        loading={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setDeleting(false)}
      />
    </div>
  );
}

function InterventionItem({ intervention, canEdit, canDelete }: { intervention: Intervention; canEdit: boolean; canDelete: boolean }) {
  const [confirming, setConfirming] = useState(false);
  const setStatus = useApiMutation((status: InterventionStatus) => interventionsApi.setStatus(intervention.id, status), {
    invalidate: ['interventions'],
    success: 'Intervención actualizada',
  });
  const remove = useApiMutation(() => interventionsApi.remove(intervention.id), {
    invalidate: ['interventions'],
    success: 'Intervención eliminada',
  });

  const transitions = canEdit ? INTERVENTION_TRANSITIONS[intervention.status] : [];

  return (
    <li className="px-5 py-4">
      <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
        <span className="font-medium text-slate-900">{intervention.username}</span>
        <span>·</span>
        <span>{humanize(intervention.type)}</span>
        <span>·</span>
        <time dateTime={intervention.createdAt}>{formatDateTime(intervention.createdAt)}</time>
        <span className="ml-auto">
          <InterventionStatusBadge status={intervention.status} />
        </span>
      </div>
      <p className="mt-1.5 text-sm text-slate-700">{intervention.description}</p>
      {(transitions.length > 0 || canDelete) && (
        <div className="mt-2 flex flex-wrap gap-1.5">
          {transitions.map((next) => (
            <Button
              key={next}
              size="sm"
              variant="ghost"
              disabled={setStatus.isPending}
              loading={setStatus.isPending && setStatus.variables === next}
              onClick={() => setStatus.mutate(next)}
            >
              {INTERVENTION_ACTION_LABEL[next]}
            </Button>
          ))}
          {canDelete && (
            <Button size="sm" variant="ghost" className="text-red-600 hover:bg-red-50 hover:text-red-700" onClick={() => setConfirming(true)}>
              Eliminar
            </Button>
          )}
        </div>
      )}
      <ConfirmDialog
        open={confirming}
        title="Eliminar intervención"
        message="La intervención desaparecerá del historial de la incidencia."
        loading={remove.isPending}
        onConfirm={() => remove.mutate()}
        onClose={() => setConfirming(false)}
      />
    </li>
  );
}

function NewInterventionForm({ incidentId }: { incidentId: number }) {
  const [description, setDescription] = useState('');
  const [type, setType] = useState(INTERVENTION_TYPES[0]);
  const create = useApiMutation(() => interventionsApi.create({ incidentId, type, description: description.trim() }), {
    invalidate: ['interventions', 'incident'],
    success: 'Intervención registrada',
    toastErrors: false,
    onSuccess: () => setDescription(''),
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    create.mutate();
  };

  return (
    <form onSubmit={submit} className="space-y-3 border-t border-slate-200 bg-slate-50/60 px-5 py-4 rounded-b-xl">
      <h3 className="text-sm font-medium text-slate-900">Registrar actuación</h3>
      <FormError message={create.error ? errorMessage(create.error) : null} />
      <div className="grid gap-3 sm:grid-cols-[180px_1fr]">
        <Field label="Tipo" htmlFor="intervention-type">
          <Select id="intervention-type" value={type} onChange={(e) => setType(e.target.value)}>
            {INTERVENTION_TYPES.map((t) => (
              <option key={t} value={t}>
                {humanize(t)}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Qué se ha hecho" htmlFor="intervention-description" hint={`${description.length}/255`}>
          <Textarea
            id="intervention-description"
            required
            minLength={3}
            maxLength={255}
            className="min-h-[72px]"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
        </Field>
      </div>
      <div className="flex justify-end">
        <Button type="submit" loading={create.isPending}>
          Añadir intervención
        </Button>
      </div>
    </form>
  );
}
