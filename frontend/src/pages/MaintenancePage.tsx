import { useState } from 'react';
import { Link } from 'react-router-dom';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Mail, Plus, RefreshCw } from 'lucide-react';
import { maintenanceApi } from '../api/endpoints';
import type { MaintenanceRequest, MaintenanceStatus, StoreZone } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ChipGroup, DateRange, FilterBar, FilterSelect, SearchInput } from '../components/Filters';
import { Badge, type Tone } from '../components/ui/Badges';
import { Button } from '../components/ui/Button';
import { Field, Input, Select, Textarea } from '../components/ui/Form';
import { DeleteButton, EditButton, FormModal, Options } from '../components/ui/Kit';
import { ConfirmDialog } from '../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../components/ui/Table';
import { MAINTENANCE_STATUS_LABEL, ZONE_LABEL } from '../lib/labels';
import { formatDateTime, nowInput, orNull, toDateTimeInput } from '../lib/format';
import { errorMessage, useApiMutation } from '../lib/useApiMutation';
import { useListParams } from '../lib/useListParams';

const MULTI = ['status'];
const INVALIDATE = ['maintenance', 'alerts'];
const STATUS_TONE: Record<MaintenanceStatus, Tone> = { PENDIENTE: 'amber', EN_PROCESO: 'blue', RESUELTO: 'green' };

/** Abre el programa de correo del equipo con el aviso ya escrito */
function mailtoLink(r: Pick<MaintenanceRequest, 'recipientEmail' | 'subject' | 'body'>) {
  const params = new URLSearchParams();
  params.set('subject', r.subject);
  if (r.body) params.set('body', r.body);
  // URLSearchParams codifica los espacios como "+", que los clientes de correo no entienden
  return `mailto:${r.recipientEmail ?? ''}?${params.toString().replace(/\+/g, '%20')}`;
}

export function MaintenancePage() {
  const { isManager } = useAuth();
  const list = useListParams(MULTI, 'sentAt,desc');
  const [editing, setEditing] = useState<MaintenanceRequest | 'new' | null>(null);
  const [statusOf, setStatusOf] = useState<MaintenanceRequest | null>(null);
  const [deleting, setDeleting] = useState<MaintenanceRequest | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['maintenance', 'list', list.query],
    queryFn: () => maintenanceApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => maintenanceApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Aviso eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Avisos a mantenimiento"
        description="Registro de los correos enviados a mantenimiento: de qué tema, a quién y cómo va."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Nuevo aviso
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar por tema, destinatario o texto…" />
            </div>
            <FilterSelect value={list.get('zone')} onChange={(zone) => list.setFilters({ zone })} placeholder="Todas las zonas" options={ZONE_LABEL} />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
          <ChipGroup label="Estado" options={MAINTENANCE_STATUS_LABEL} selected={list.getAll('status')} onToggle={(v) => list.toggle('status', v)} />
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay avisos" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : 'Registra aquí cada correo que mandes a mantenimiento.'} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="sentAt" sort={list.sort} onSort={list.setSort}>
                      Enviado
                    </SortHeader>
                    <SortHeader field="subject" sort={list.sort} onSort={list.setSort}>
                      Tema
                    </SortHeader>
                    <SortHeader field="recipient" sort={list.sort} onSort={list.setSort}>
                      A quién
                    </SortHeader>
                    <SortHeader field="status" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((r) => (
                    <tr key={r.id} className="align-top hover:bg-slate-50">
                      <td className={`${tdClass} whitespace-nowrap`}>
                        {formatDateTime(r.sentAt)}
                        <p className="text-xs text-slate-400">por {r.sentBy}</p>
                      </td>
                      <td className={tdClass}>
                        <p className="font-medium text-slate-900">{r.subject}</p>
                        {r.body && (
                          <p className="max-w-md truncate text-xs text-slate-500" title={r.body}>
                            {r.body}
                          </p>
                        )}
                        <p className="text-xs text-slate-400">
                          {r.zone && ZONE_LABEL[r.zone]}
                          {r.incidentId && (
                            <>
                              {r.zone && ' · '}
                              <Link to={`/incidencias/${r.incidentId}`} className="text-brand-600 hover:underline">
                                Incidencia #{r.incidentId}
                              </Link>
                            </>
                          )}
                        </p>
                      </td>
                      <td className={tdClass}>
                        <p className="text-slate-900">{r.recipient}</p>
                        {r.recipientEmail && <p className="text-xs text-slate-500">{r.recipientEmail}</p>}
                      </td>
                      <td className={tdClass}>
                        <Badge tone={STATUS_TONE[r.status]} dot>
                          {MAINTENANCE_STATUS_LABEL[r.status]}
                        </Badge>
                        <p className={`mt-1 text-xs ${r.status !== 'RESUELTO' && r.daysOpen >= 7 ? 'font-semibold text-red-600' : 'text-slate-500'}`}>
                          {r.status === 'RESUELTO'
                            ? `el ${formatDateTime(r.resolvedAt)}`
                            : r.daysOpen === 0
                              ? 'enviado hoy'
                              : `hace ${r.daysOpen} día${r.daysOpen === 1 ? '' : 's'}`}
                        </p>
                        {r.responseNotes && (
                          <p className="max-w-xs truncate text-xs text-slate-500" title={r.responseNotes}>
                            {r.responseNotes}
                          </p>
                        )}
                      </td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex items-center justify-end gap-1">
                          <a
                            href={mailtoLink(r)}
                            className="inline-flex h-8 items-center rounded-md px-2.5 text-slate-600 hover:bg-slate-100 hover:text-slate-900"
                            title="Abrir en el programa de correo (para reenviar o reclamar)"
                            aria-label="Abrir en el correo"
                          >
                            <Mail className="h-4 w-4" />
                          </a>
                          <Button size="sm" variant="secondary" onClick={() => setStatusOf(r)}>
                            <RefreshCw className="h-3.5 w-3.5" /> Seguimiento
                          </Button>
                          <EditButton onClick={() => setEditing(r)} />
                          {isManager && <DeleteButton onClick={() => setDeleting(r)} />}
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

      {editing && <MaintenanceFormModal request={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
      {statusOf && <StatusModal request={statusOf} onClose={() => setStatusOf(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar aviso"
        message={deleting && `Se eliminará el registro «${deleting.subject}» enviado a ${deleting.recipient}.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function MaintenanceFormModal({ request, onClose }: { request?: MaintenanceRequest; onClose: () => void }) {
  const recipients = useQuery({ queryKey: ['maintenance', 'recipients'], queryFn: maintenanceApi.recipients, staleTime: 60_000 });
  const [form, setForm] = useState({
    subject: request?.subject ?? '',
    recipient: request?.recipient ?? '',
    recipientEmail: request?.recipientEmail ?? '',
    body: request?.body ?? '',
    zone: request?.zone ?? '',
    incidentId: request?.incidentId ? String(request.incidentId) : '',
    sentAt: request ? toDateTimeInput(request.sentAt) : nowInput(),
  });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  /** Al elegir un destinatario conocido se rellena su correo */
  const setRecipient = (name: string) => {
    const known = recipients.data?.find((r) => r.name.toLowerCase() === name.trim().toLowerCase());
    setForm((f) => ({ ...f, recipient: name, recipientEmail: known?.email ?? f.recipientEmail }));
  };

  const input = () => ({
    subject: form.subject.trim(),
    recipient: form.recipient.trim(),
    recipientEmail: orNull(form.recipientEmail),
    body: form.body,
    zone: (form.zone || null) as StoreZone | null,
    incidentId: form.incidentId ? Number(form.incidentId) : null,
    sentAt: form.sentAt || null,
  });

  const save = useApiMutation(() => (request ? maintenanceApi.update(request.id, input()) : maintenanceApi.create(input())), {
    invalidate: INVALIDATE,
    success: request ? 'Cambios guardados' : 'Aviso registrado',
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="maint-form"
      title={request ? 'Editar aviso' : 'Nuevo aviso a mantenimiento'}
      submitLabel={request ? 'Guardar cambios' : 'Registrar aviso'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Tema del correo" htmlFor="m-subject">
        <Input id="m-subject" required maxLength={150} value={form.subject} onChange={(e) => set('subject', e.target.value)} placeholder="Puerta automática de la entrada no cierra" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="A quién se ha enviado" htmlFor="m-to">
          <Input id="m-to" required maxLength={100} list="m-recipients" value={form.recipient} onChange={(e) => setRecipient(e.target.value)} placeholder="Mantenimiento tienda" />
          <datalist id="m-recipients">
            {recipients.data?.map((r) => (
              <option key={`${r.name}-${r.email}`} value={r.name}>
                {r.email ?? ''}
              </option>
            ))}
          </datalist>
        </Field>
        <Field label="Correo (opcional)" htmlFor="m-email">
          <Input id="m-email" type="email" maxLength={150} value={form.recipientEmail} onChange={(e) => set('recipientEmail', e.target.value)} placeholder="mantenimiento@empresa.es" />
        </Field>
      </div>
      <Field label="Texto del correo (opcional)" htmlFor="m-body">
        <Textarea id="m-body" maxLength={2000} value={form.body} onChange={(e) => set('body', e.target.value)} />
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Zona" htmlFor="m-zone">
          <Select id="m-zone" value={form.zone} onChange={(e) => set('zone', e.target.value)}>
            <Options labels={ZONE_LABEL} empty="—" />
          </Select>
        </Field>
        <Field label="Nº de incidencia" htmlFor="m-inc" hint="Si viene de una incidencia">
          <Input id="m-inc" type="number" min={1} value={form.incidentId} onChange={(e) => set('incidentId', e.target.value)} />
        </Field>
        <Field label="Enviado el" htmlFor="m-sent">
          <Input id="m-sent" type="datetime-local" max={nowInput()} value={form.sentAt} onChange={(e) => set('sentAt', e.target.value)} />
        </Field>
      </div>
      {!request && (
        <p className="text-xs text-slate-500">
          Consejo: tras registrarlo puedes pulsar el icono <Mail className="inline h-3.5 w-3.5" /> para abrir el correo ya escrito en Outlook u otro
          programa de correo.
        </p>
      )}
    </FormModal>
  );
}

function StatusModal({ request, onClose }: { request: MaintenanceRequest; onClose: () => void }) {
  const [status, setStatus] = useState<MaintenanceStatus>(request.status);
  const [notes, setNotes] = useState(request.responseNotes ?? '');

  const save = useApiMutation(() => maintenanceApi.setStatus(request.id, status, notes), {
    invalidate: INVALIDATE,
    success: 'Seguimiento actualizado',
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="maint-status"
      title={`Seguimiento: ${request.subject}`}
      submitLabel="Guardar"
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Estado" htmlFor="ms-status">
        <Select id="ms-status" value={status} onChange={(e) => setStatus(e.target.value as MaintenanceStatus)}>
          <Options labels={MAINTENANCE_STATUS_LABEL} />
        </Select>
      </Field>
      <Field label="Respuesta / notas" htmlFor="ms-notes" hint="Qué han contestado, cuándo vienen, qué se ha hecho…">
        <Textarea id="ms-notes" maxLength={500} value={notes} onChange={(e) => setNotes(e.target.value)} />
      </Field>
    </FormModal>
  );
}
