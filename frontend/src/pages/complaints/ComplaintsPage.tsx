import { useEffect, useRef, useState, type ReactNode } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { ImagePlus, Lock, Plus, Trash2 } from 'lucide-react';
import { complaintsApi } from '../../api/endpoints';
import type { ComplaintDetail, ComplaintPhoto, ComplaintSummary } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { DateRange, FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Badge } from '../../components/ui/Badges';
import { Button } from '../../components/ui/Button';
import { Field, Input, Textarea } from '../../components/ui/Form';
import { Check, DeleteButton, FormModal } from '../../components/ui/Kit';
import { ConfirmDialog, Modal } from '../../components/ui/Modal';
import { Spinner } from '../../components/ui/Spinner';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { formatDateTime, formatMoney, nowInput, orNull, toDateTimeInput } from '../../lib/format';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';

const INVALIDATE = ['complaints'];
const REPEAT_OPTIONS = { true: 'Solo reincidentes', false: 'No reincidentes' };
const MAX_PHOTO_MB = 5;

/**
 * Casos de denuncias. Solo lo ven el ADMIN y los usuarios a los que él da permiso.
 * Ocultar el menú no es seguridad: quien lo protege de verdad es el servidor (403).
 */
export function ComplaintsPage() {
  const { canSeeComplaints, isAdmin } = useAuth();
  const list = useListParams([], 'occurredAt,desc');
  const [editing, setEditing] = useState<ComplaintDetail | 'new' | null>(null);
  const [viewing, setViewing] = useState<number | null>(null);
  const [deleting, setDeleting] = useState<ComplaintSummary | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['complaints', 'list', list.query],
    queryFn: () => complaintsApi.search(list.query),
    placeholderData: keepPreviousData,
    enabled: canSeeComplaints,
  });

  const remove = useApiMutation((id: number) => complaintsApi.remove(id), {
    invalidate: INVALIDATE,
    success: 'Caso eliminado',
    onSuccess: () => setDeleting(null),
  });

  if (!canSeeComplaints) {
    return (
      <Card className="p-8 text-center">
        <Lock className="mx-auto h-8 w-8 text-slate-400" />
        <p className="mt-3 font-medium text-slate-900">Acceso restringido</p>
        <p className="mt-1 text-sm text-slate-500">Los casos de denuncias solo los ve quien autoriza el administrador.</p>
      </Card>
    );
  }

  return (
    <>
      <PageHeader
        title="Casos de denuncias"
        description="Acceso restringido: confidencial. No compartas capturas ni fotos fuera de la aplicación."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Nuevo caso
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Nº de caso, hechos, nombre o DNI…" />
            </div>
            <FilterSelect value={list.get('repeatOffender')} onChange={(repeatOffender) => list.setFilters({ repeatOffender })} placeholder="Todos" options={REPEAT_OPTIONS} />
            <DateRange from={list.get('from')} to={list.get('to')} onChange={(from, to) => list.setFilters({ from, to })} />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay casos" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : undefined} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="caseNumber" sort={list.sort} onSort={list.setSort}>
                      Nº de caso
                    </SortHeader>
                    <SortHeader field="occurredAt" sort={list.sort} onSort={list.setSort}>
                      Fecha
                    </SortHeader>
                    <th className={thClass}>Qué se denuncia</th>
                    <th className={thClass}>Persona</th>
                    <SortHeader field="amount" sort={list.sort} onSort={list.setSort}>
                      Importe
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((c) => (
                    <tr key={c.id} className="cursor-pointer hover:bg-slate-50" onClick={() => setViewing(c.id)}>
                      <td className={`${tdClass} font-mono text-xs font-medium text-slate-900`}>{c.caseNumber}</td>
                      <td className={`${tdClass} whitespace-nowrap`}>{formatDateTime(c.occurredAt)}</td>
                      <td className={tdClass}>
                        <p className="line-clamp-2 max-w-sm text-slate-700">{c.facts}</p>
                      </td>
                      <td className={tdClass}>
                        {c.suspectName ?? '—'}
                        {c.suspectDocument && <p className="font-mono text-xs text-slate-500">{c.suspectDocument}</p>}
                        {c.repeatOffender && (
                          <p className="mt-0.5">
                            <Badge tone="red">Reincidente</Badge>
                          </p>
                        )}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap font-medium`}>{formatMoney(c.amount)}</td>
                      <td className={`${tdClass} text-right`} onClick={(e) => e.stopPropagation()}>
                        <div className="flex items-center justify-end gap-1">
                          <Button size="sm" variant="secondary" onClick={() => setViewing(c.id)}>
                            Ver
                          </Button>
                          {isAdmin && <DeleteButton onClick={() => setDeleting(c)} />}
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

      {viewing !== null && (
        <ComplaintDetailModal
          id={viewing}
          onEdit={(c) => {
            setViewing(null);
            setEditing(c);
          }}
          onClose={() => setViewing(null)}
        />
      )}
      {editing && (
        <ComplaintFormModal
          complaint={editing === 'new' ? undefined : editing}
          onSaved={(c) => setViewing(c.id)}
          onClose={() => setEditing(null)}
        />
      )}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar caso"
        message={deleting && `Se eliminará el caso ${deleting.caseNumber} con todas sus fotos. No se puede deshacer.`}
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

// ---------------------------------------------------------------------- detalle

function ComplaintDetailModal({ id, onEdit, onClose }: { id: number; onEdit: (c: ComplaintDetail) => void; onClose: () => void }) {
  const { isAdmin } = useAuth();
  const fileInput = useRef<HTMLInputElement>(null);
  const [deletingPhoto, setDeletingPhoto] = useState<ComplaintPhoto | null>(null);

  const { data: c, isLoading } = useQuery({ queryKey: ['complaints', 'detail', id], queryFn: () => complaintsApi.get(id) });

  const upload = useApiMutation((file: File) => complaintsApi.uploadPhoto(id, file), {
    invalidate: INVALIDATE,
    success: 'Foto añadida',
  });
  const removePhoto = useApiMutation((photoId: number) => complaintsApi.removePhoto(id, photoId), {
    invalidate: INVALIDATE,
    success: 'Foto eliminada',
    onSuccess: () => setDeletingPhoto(null),
  });

  const onFiles = (files: FileList | null) => {
    Array.from(files ?? []).forEach((file) => upload.mutate(file));
    if (fileInput.current) fileInput.current.value = '';
  };

  return (
    <Modal
      open
      title={c ? `Caso ${c.caseNumber}` : 'Caso'}
      onClose={onClose}
      footer={
        c && (
          <>
            <Button variant="secondary" onClick={onClose}>
              Cerrar
            </Button>
            <Button onClick={() => onEdit(c)}>Editar</Button>
          </>
        )
      }
    >
      {isLoading || !c ? (
        <div className="flex justify-center py-8">
          <Spinner />
        </div>
      ) : (
        <div className="space-y-4 text-sm">
          <dl className="grid grid-cols-2 gap-3">
            <Info label="Fecha de los hechos">{formatDateTime(c.occurredAt)}</Info>
            <Info label="Importe">{formatMoney(c.amount)}</Info>
            <Info label="Persona">{c.suspectName ?? '—'}</Info>
            <Info label="Documento">{c.suspectDocument ?? '—'}</Info>
          </dl>

          <div className="flex flex-wrap gap-2">
            {c.repeatOffender ? <Badge tone="red">Reincidente</Badge> : <Badge tone="gray">Sin reincidencia marcada</Badge>}
            {c.previousCases > 0 && (
              <Badge tone="amber">
                {c.previousCases} caso{c.previousCases > 1 ? 's' : ''} anterior{c.previousCases > 1 ? 'es' : ''} con este documento
              </Badge>
            )}
          </div>

          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Qué se denuncia</p>
            <p className="mt-1 whitespace-pre-line text-slate-800">{c.facts}</p>
          </div>
          {c.notes && (
            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Observaciones</p>
              <p className="mt-1 whitespace-pre-line text-slate-700">{c.notes}</p>
            </div>
          )}

          <div>
            <div className="flex items-center justify-between">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Fotos ({c.photos.length})</p>
              <Button size="sm" variant="secondary" loading={upload.isPending} onClick={() => fileInput.current?.click()}>
                <ImagePlus className="h-3.5 w-3.5" /> Añadir foto
              </Button>
              <input
                ref={fileInput}
                type="file"
                accept="image/jpeg,image/png,image/webp"
                multiple
                hidden
                onChange={(e) => onFiles(e.target.files)}
              />
            </div>
            <p className="mt-1 text-xs text-slate-500">JPG, PNG o WEBP, máximo {MAX_PHOTO_MB} MB cada una.</p>
            {c.photos.length > 0 && (
              <div className="mt-2 grid grid-cols-2 gap-2 sm:grid-cols-3">
                {c.photos.map((p) => (
                  <div key={p.id} className="group relative">
                    <ProtectedImage caseId={c.id} photo={p} />
                    {isAdmin && (
                      <button
                        onClick={() => setDeletingPhoto(p)}
                        className="absolute right-1 top-1 rounded bg-white/90 p-1 text-red-600 opacity-0 shadow group-hover:opacity-100"
                        aria-label="Eliminar foto"
                        title="Eliminar foto"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <p className="text-xs text-slate-400">
            Registrado por {c.registeredBy} el {formatDateTime(c.createdAt)}
            {c.updatedAt !== c.createdAt && ` · modificado el ${formatDateTime(c.updatedAt)}`}
          </p>
        </div>
      )}
      <ConfirmDialog
        open={!!deletingPhoto}
        title="Eliminar foto"
        message="La foto se borrará definitivamente."
        loading={removePhoto.isPending}
        onConfirm={() => deletingPhoto && removePhoto.mutate(deletingPhoto.id)}
        onClose={() => setDeletingPhoto(null)}
      />
    </Modal>
  );
}

function Info({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-0.5 text-slate-900">{children}</dd>
    </div>
  );
}

/**
 * Las fotos necesitan el token: se descargan con fetch y se muestran con una URL
 * temporal del navegador (blob:...), que se libera al cerrar.
 */
function ProtectedImage({ caseId, photo }: { caseId: number; photo: ComplaintPhoto }) {
  const [url, setUrl] = useState<string | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let objectUrl: string | null = null;
    let cancelled = false;
    complaintsApi
      .photo(caseId, photo.id)
      .then((blob) => {
        if (cancelled) return;
        objectUrl = URL.createObjectURL(blob);
        setUrl(objectUrl);
      })
      .catch(() => !cancelled && setFailed(true));
    return () => {
      cancelled = true;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [caseId, photo.id]);

  if (failed) return <div className="flex aspect-square items-center justify-center rounded-md bg-slate-100 text-xs text-slate-500">No se pudo cargar</div>;
  if (!url) return <div className="aspect-square animate-pulse rounded-md bg-slate-100" />;
  return (
    <a href={url} target="_blank" rel="noreferrer" title={`Subida por ${photo.uploadedBy} el ${formatDateTime(photo.uploadedAt)}`}>
      <img src={url} alt="Foto del caso" className="aspect-square w-full rounded-md object-cover ring-1 ring-slate-200" />
    </a>
  );
}

// ---------------------------------------------------------------------- formulario

function ComplaintFormModal({ complaint, onSaved, onClose }: { complaint?: ComplaintDetail; onSaved: (c: ComplaintDetail) => void; onClose: () => void }) {
  const [form, setForm] = useState({
    caseNumber: complaint?.caseNumber ?? '',
    occurredAt: complaint ? toDateTimeInput(complaint.occurredAt) : nowInput(),
    facts: complaint?.facts ?? '',
    amount: complaint ? String(complaint.amount) : '',
    repeatOffender: complaint?.repeatOffender ?? false,
    suspectName: complaint?.suspectName ?? '',
    suspectDocument: complaint?.suspectDocument ?? '',
    notes: complaint?.notes ?? '',
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(
    () => {
      const input = {
        ...form,
        // "12,50" (coma española) -> 12.5
        amount: Number(form.amount.replace(',', '.')) || 0,
        suspectName: orNull(form.suspectName),
        suspectDocument: orNull(form.suspectDocument),
        notes: orNull(form.notes),
      };
      return complaint ? complaintsApi.update(complaint.id, input) : complaintsApi.create(input);
    },
    {
      invalidate: INVALIDATE,
      success: complaint ? 'Cambios guardados' : 'Caso registrado: ya puedes añadir las fotos',
      toastErrors: false,
      onSuccess: (c) => {
        onClose();
        onSaved(c);
      },
    },
  );

  return (
    <FormModal
      id="complaint-form"
      title={complaint ? `Editar caso ${complaint.caseNumber}` : 'Nuevo caso de denuncia'}
      submitLabel={complaint ? 'Guardar cambios' : 'Registrar caso'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Nº de caso / atestado" htmlFor="c-number">
          <Input id="c-number" required maxLength={50} value={form.caseNumber} onChange={(e) => set('caseNumber', e.target.value)} />
        </Field>
        <Field label="Fecha y hora de los hechos" htmlFor="c-when">
          <Input id="c-when" type="datetime-local" required max={nowInput()} value={form.occurredAt} onChange={(e) => set('occurredAt', e.target.value)} />
        </Field>
      </div>
      <Field label="Qué se denuncia" htmlFor="c-facts">
        <Textarea id="c-facts" required maxLength={2000} value={form.facts} onChange={(e) => set('facts', e.target.value)} placeholder="Productos, cómo ocurrió, si hubo retención, quién intervino…" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Importe (€)" htmlFor="c-amount">
          <Input id="c-amount" required inputMode="decimal" pattern="[0-9]+([.,][0-9]{1,2})?" value={form.amount} onChange={(e) => set('amount', e.target.value)} placeholder="0,00" />
        </Field>
        <Field label="Nombre (si consta)" htmlFor="c-name">
          <Input id="c-name" maxLength={100} value={form.suspectName} onChange={(e) => set('suspectName', e.target.value)} />
        </Field>
        <Field label="DNI / NIE (si consta)" htmlFor="c-doc">
          <Input id="c-doc" maxLength={30} value={form.suspectDocument} onChange={(e) => set('suspectDocument', e.target.value.toUpperCase())} />
        </Field>
      </div>
      <Check checked={form.repeatOffender} onChange={(v) => set('repeatOffender', v)} label="Reincidente" />
      <Field label="Observaciones" htmlFor="c-notes">
        <Textarea id="c-notes" maxLength={1000} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}

