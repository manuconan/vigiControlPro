import { useState } from 'react';
import { assetsApi } from '../../api/endpoints';
import type { Asset, AssetCategory, AssetGroup, AssetInput, AssetLoan, AssetStatus, ReturnCondition, StoreZone } from '../../api/types';
import { Field, Input, Select, Textarea } from '../../components/ui/Form';
import { FormModal, Options } from '../../components/ui/Kit';
import { ASSET_CATEGORY_LABEL, ASSET_STATUS_LABEL, EPI_CATEGORY_LABEL, ZONE_LABEL } from '../../lib/labels';
import { formatDateTime } from '../../lib/format';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';

const INVALIDATE = ['assets', 'alerts'];

// ---------------------------------------------------------------------------------- Alta / edición

export function AssetFormModal({ group, asset, onClose }: { group: AssetGroup; asset?: Asset; onClose: () => void }) {
  const isEpis = group === 'EPIS';
  const [form, setForm] = useState({
    code: asset?.code ?? '',
    name: asset?.name ?? '',
    category: asset?.category ?? ((isEpis ? 'ARNES' : 'LLAVE') as AssetCategory),
    zone: asset?.zone ?? '',
    storageLocation: asset?.storageLocation ?? '',
    serialNumber: asset?.serialNumber ?? '',
    nextInspection: asset?.nextInspection ?? '',
    expiryDate: asset?.expiryDate ?? '',
    notes: asset?.notes ?? '',
  });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation((input: AssetInput) => (asset ? assetsApi.update(asset.id, input) : assetsApi.create(input)), {
    invalidate: INVALIDATE,
    success: asset ? 'Cambios guardados' : 'Dado de alta',
    toastErrors: false,
    onSuccess: onClose,
  });

  const submit = () =>
    save.mutate({
      code: form.code.trim(),
      name: form.name.trim(),
      category: form.category,
      zone: (form.zone || null) as StoreZone | null,
      storageLocation: form.storageLocation,
      serialNumber: form.serialNumber,
      nextInspection: form.nextInspection || null,
      expiryDate: form.expiryDate || null,
      notes: form.notes,
    });

  return (
    <FormModal
      id="asset-form"
      title={asset ? `Editar ${asset.code}` : isEpis ? 'Nuevo equipo (EPI)' : 'Nueva llave'}
      submitLabel={asset ? 'Guardar cambios' : 'Dar de alta'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={submit}
      onClose={onClose}
    >
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Código" htmlFor="a-code" hint="Lo que pone en la etiqueta">
          <Input id="a-code" required maxLength={30} value={form.code} onChange={(e) => set('code', e.target.value.toUpperCase())} placeholder={isEpis ? 'ARN-01' : 'LL-ALM-01'} />
        </Field>
        <div className="sm:col-span-2">
          <Field label="Nombre" htmlFor="a-name">
            <Input id="a-name" required maxLength={100} value={form.name} onChange={(e) => set('name', e.target.value)} placeholder={isEpis ? 'Arnés anticaídas talla L' : 'Llave puerta almacén'} />
          </Field>
        </div>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        {isEpis && (
          <Field label="Tipo" htmlFor="a-cat">
            <Select id="a-cat" value={form.category} onChange={(e) => set('category', e.target.value)}>
              <Options labels={EPI_CATEGORY_LABEL} />
            </Select>
          </Field>
        )}
        <Field label="Zona (opcional)" htmlFor="a-zone">
          <Select id="a-zone" value={form.zone} onChange={(e) => set('zone', e.target.value)}>
            <Options labels={ZONE_LABEL} empty="—" />
          </Select>
        </Field>
        <Field label="Dónde se guarda" htmlFor="a-loc">
          <Input id="a-loc" maxLength={100} value={form.storageLocation} onChange={(e) => set('storageLocation', e.target.value)} placeholder="Cajetín de seguridad, gancho 4" />
        </Field>
        {isEpis && (
          <Field label="Nº de serie" htmlFor="a-serial">
            <Input id="a-serial" maxLength={60} value={form.serialNumber} onChange={(e) => set('serialNumber', e.target.value)} />
          </Field>
        )}
      </div>
      {isEpis && (
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Próxima revisión" htmlFor="a-insp" hint="Pasada esta fecha no se podrá entregar">
            <Input id="a-insp" type="date" value={form.nextInspection} onChange={(e) => set('nextInspection', e.target.value)} />
          </Field>
          <Field label="Fecha de caducidad" htmlFor="a-exp">
            <Input id="a-exp" type="date" value={form.expiryDate} onChange={(e) => set('expiryDate', e.target.value)} />
          </Field>
        </div>
      )}
      <Field label="Observaciones" htmlFor="a-notes">
        <Textarea id="a-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}

// ---------------------------------------------------------------------------------- Entregar

export function LoanModal({ asset, onClose }: { asset: Asset; onClose: () => void }) {
  const isKey = asset.category === 'LLAVE';
  const [form, setForm] = useState({ holderName: '', holderCompany: '', holderDocument: '', reason: '', dueAt: '' });
  const set = (key: keyof typeof form, value: string) => setForm((f) => ({ ...f, [key]: value }));

  const lend = useApiMutation(() => assetsApi.lend(asset.id, { ...form, dueAt: form.dueAt || null }), {
    invalidate: INVALIDATE,
    success: `${asset.code} entregado a ${form.holderName}`,
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="loan-form"
      title={`Entregar ${asset.code} · ${asset.name}`}
      submitLabel="Registrar entrega"
      loading={lend.isPending}
      error={lend.error ? errorMessage(lend.error) : null}
      onSubmit={() => lend.mutate()}
      onClose={onClose}
    >
      <Field label="¿Quién se lo lleva?" htmlFor="l-name">
        <Input id="l-name" required maxLength={100} value={form.holderName} onChange={(e) => set('holderName', e.target.value)} placeholder="Nombre y apellidos" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Empresa / departamento" htmlFor="l-company">
          <Input id="l-company" maxLength={100} value={form.holderCompany} onChange={(e) => set('holderCompany', e.target.value)} placeholder={isKey ? 'Mantenimiento' : 'Contrata, empresa…'} />
        </Field>
        <Field label="DNI / NIE" htmlFor="l-doc">
          <Input id="l-doc" maxLength={30} value={form.holderDocument} onChange={(e) => set('holderDocument', e.target.value.toUpperCase())} />
        </Field>
      </div>
      <Field label="Motivo" htmlFor="l-reason">
        <Input id="l-reason" maxLength={255} value={form.reason} onChange={(e) => set('reason', e.target.value)} placeholder={isKey ? 'Apertura de cuadro eléctrico' : 'Trabajos en altura en estanterías'} />
      </Field>
      <Field label="Devolver antes de (opcional)" htmlFor="l-due" hint="Si pasa esta hora y no se ha devuelto, saldrá como «Con retraso» en el panel.">
        <Input id="l-due" type="datetime-local" value={form.dueAt} onChange={(e) => set('dueAt', e.target.value)} />
      </Field>
    </FormModal>
  );
}

// ---------------------------------------------------------------------------------- Recoger

export function ReturnModal({
  asset,
  loan,
  onClose,
}: {
  asset: Pick<Asset, 'code' | 'name' | 'category'>;
  loan: AssetLoan;
  onClose: () => void;
}) {
  const [condition, setCondition] = useState<ReturnCondition>('CORRECTO');
  const [notes, setNotes] = useState('');

  const giveBack = useApiMutation(() => assetsApi.returnLoan(loan.id, condition, notes), {
    invalidate: INVALIDATE,
    success: condition === 'DANADO' ? `${asset.code} recogido y marcado como no apto` : `${asset.code} recogido`,
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="return-form"
      title={`Recoger ${asset.code} · ${asset.name}`}
      submitLabel="Registrar devolución"
      loading={giveBack.isPending}
      error={giveBack.error ? errorMessage(giveBack.error) : null}
      onSubmit={() => giveBack.mutate()}
      onClose={onClose}
    >
      <p className="rounded-md bg-slate-50 px-3 py-2 text-sm text-slate-600">
        Lo tiene <strong className="text-slate-900">{loan.holderName}</strong>
        {loan.holderCompany && ` (${loan.holderCompany})`} desde {formatDateTime(loan.deliveredAt)}.
      </p>
      <fieldset className="space-y-2">
        <legend className="text-sm font-medium text-slate-700">¿En qué estado se devuelve?</legend>
        {(
          [
            ['CORRECTO', 'Correcto', 'Vuelve a estar disponible.'],
            ['DANADO', 'Dañado o incompleto', asset.category === 'LLAVE' ? 'Queda como «No apto» hasta que se revise.' : 'Queda como «No apto»: no se podrá entregar hasta que se revise.'],
          ] as const
        ).map(([value, label, hint]) => (
          <label key={value} className="flex cursor-pointer items-start gap-3 rounded-md p-2 ring-1 ring-inset ring-slate-200 has-[:checked]:bg-brand-50 has-[:checked]:ring-brand-600">
            <input type="radio" name="condition" value={value} checked={condition === value} onChange={() => setCondition(value)} className="mt-0.5" />
            <span>
              <span className="block text-sm font-medium text-slate-900">{label}</span>
              <span className="block text-xs text-slate-500">{hint}</span>
            </span>
          </label>
        ))}
      </fieldset>
      <Field label="Observaciones" htmlFor="r-notes">
        <Textarea id="r-notes" maxLength={500} required={condition === 'DANADO'} value={notes} onChange={(e) => setNotes(e.target.value)} className="min-h-[64px]" placeholder={condition === 'DANADO' ? 'Describe el daño' : ''} />
      </Field>
    </FormModal>
  );
}

// ---------------------------------------------------------------------------------- Estado

export function AssetStatusModal({ asset, onClose }: { asset: Asset; onClose: () => void }) {
  const [status, setStatus] = useState<AssetStatus>(asset.status);
  const options = Object.fromEntries(Object.entries(ASSET_STATUS_LABEL).filter(([k]) => k !== 'PRESTADO'));

  const save = useApiMutation(() => assetsApi.setStatus(asset.id, status), {
    invalidate: INVALIDATE,
    success: 'Estado actualizado',
    toastErrors: false,
    onSuccess: onClose,
  });

  return (
    <FormModal
      id="status-form"
      title={`Estado de ${asset.code}`}
      submitLabel="Guardar"
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <Field label="Estado" htmlFor="s-status" hint="«No apto»: pendiente de revisión o reparación. «De baja»: ya no se usa (se conserva el historial).">
        <Select id="s-status" value={status} onChange={(e) => setStatus(e.target.value as AssetStatus)}>
          <Options labels={options} />
        </Select>
      </Field>
      <p className="text-xs text-slate-500">Categoría: {ASSET_CATEGORY_LABEL[asset.category]}</p>
    </FormModal>
  );
}
