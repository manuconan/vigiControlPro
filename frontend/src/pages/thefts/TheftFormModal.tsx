import { useState } from 'react';
import { theftsApi } from '../../api/endpoints';
import type { AgeRange, StoreSection, StoreZone, SuspectSex, Theft, TheftMethod } from '../../api/types';
import { Field, Input, Select, Textarea } from '../../components/ui/Form';
import { Check, FormModal, Options } from '../../components/ui/Kit';
import { AGE_LABEL, METHOD_LABEL, SECTION_LABEL, SEX_LABEL, ZONE_LABEL } from '../../lib/labels';
import { nowInput, toDateTimeInput } from '../../lib/format';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';

const COUNT_LABEL = { '1': 'Una persona', '2': 'Dos (pareja)', '3': 'Tres', '4': 'Cuatro', '5': 'Cinco o más' };

export function TheftFormModal({ theft, onClose }: { theft?: Theft; onClose: () => void }) {
  const [form, setForm] = useState({
    occurredAt: theft ? toDateTimeInput(theft.occurredAt) : nowInput(),
    zone: theft?.zone ?? ('CAJAS' as StoreZone),
    section: (theft?.section ?? '') as StoreSection | '',
    products: theft?.products ?? '',
    recoveredValue: theft ? String(theft.recoveredValue) : '0',
    lostValue: theft ? String(theft.lostValue) : '0',
    detained: theft?.detained ?? false,
    policeNotified: theft?.policeNotified ?? false,
    complaintNumber: theft?.complaintNumber ?? '',
    suspectSex: (theft?.suspectSex ?? '') as SuspectSex | '',
    suspectAge: (theft?.suspectAge ?? '') as AgeRange | '',
    suspectsCount: theft?.suspectsCount ? String(Math.min(theft.suspectsCount, 5)) : '',
    method: (theft?.method ?? '') as TheftMethod | '',
    repeatOffender: theft?.repeatOffender ?? false,
    suspectDescription: theft?.suspectDescription ?? '',
    incidentId: theft?.incidentId ? String(theft.incidentId) : '',
    notes: theft?.notes ?? '',
  });
  const set = <K extends keyof typeof form>(key: K, value: (typeof form)[K]) => setForm((f) => ({ ...f, [key]: value }));

  const save = useApiMutation(
    () => {
      const input = {
        ...form,
        section: form.section || null,
        suspectSex: form.suspectSex || null,
        suspectAge: form.suspectAge || null,
        method: form.method || null,
        // conserva un recuento mayor de 5 ya guardado si no se ha tocado
        suspectsCount: form.suspectsCount
          ? theft?.suspectsCount && theft.suspectsCount > 5 && form.suspectsCount === '5'
            ? theft.suspectsCount
            : Number(form.suspectsCount)
          : null,
        recoveredValue: Number(form.recoveredValue.replace(',', '.')) || 0,
        lostValue: Number(form.lostValue.replace(',', '.')) || 0,
        incidentId: form.incidentId ? Number(form.incidentId) : null,
      };
      return theft ? theftsApi.update(theft.id, input) : theftsApi.create(input);
    },
    { invalidate: ['thefts'], success: theft ? 'Cambios guardados' : 'Hurto registrado', toastErrors: false, onSuccess: onClose },
  );

  return (
    <FormModal
      id="theft-form"
      title={theft ? 'Editar hurto' : 'Registrar hurto'}
      submitLabel={theft ? 'Guardar cambios' : 'Registrar'}
      loading={save.isPending}
      error={save.error ? errorMessage(save.error) : null}
      onSubmit={() => save.mutate()}
      onClose={onClose}
    >
      <div className="grid gap-4 sm:grid-cols-3">
        <Field label="Cuándo" htmlFor="t-when">
          <Input id="t-when" type="datetime-local" required max={nowInput()} value={form.occurredAt} onChange={(e) => set('occurredAt', e.target.value)} />
        </Field>
        <Field label="Zona" htmlFor="t-zone">
          <Select id="t-zone" value={form.zone} onChange={(e) => set('zone', e.target.value as StoreZone)}>
            <Options labels={ZONE_LABEL} />
          </Select>
        </Field>
        <Field label="Sección del producto" htmlFor="t-section">
          <Select id="t-section" value={form.section} onChange={(e) => set('section', e.target.value as StoreSection | '')}>
            <Options labels={SECTION_LABEL} empty="Sin indicar" />
          </Select>
        </Field>
      </div>
      <Field label="Productos" htmlFor="t-products">
        <Textarea id="t-products" required maxLength={500} value={form.products} onChange={(e) => set('products', e.target.value)} className="min-h-[64px]" placeholder="2 taladros percutores, 1 caja de brocas…" />
      </Field>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Valor recuperado (€)" htmlFor="t-rec">
          <Input id="t-rec" inputMode="decimal" required value={form.recoveredValue} onChange={(e) => set('recoveredValue', e.target.value)} />
        </Field>
        <Field label="Valor perdido (€)" htmlFor="t-lost">
          <Input id="t-lost" inputMode="decimal" required value={form.lostValue} onChange={(e) => set('lostValue', e.target.value)} />
        </Field>
      </div>
      <div className="flex flex-wrap gap-6">
        <Check checked={form.detained} onChange={(v) => set('detained', v)} label="Hubo retención" />
        <Check checked={form.policeNotified} onChange={(v) => set('policeNotified', v)} label="Se avisó a la policía / denuncia" />
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Nº de denuncia / atestado" htmlFor="t-complaint">
          <Input id="t-complaint" maxLength={50} value={form.complaintNumber} onChange={(e) => set('complaintNumber', e.target.value)} />
        </Field>
        <Field label="Nº de incidencia (opcional)" htmlFor="t-inc">
          <Input id="t-inc" type="number" min={1} value={form.incidentId} onChange={(e) => set('incidentId', e.target.value)} />
        </Field>
      </div>

      <fieldset className="rounded-lg border border-slate-200 p-4">
        <legend className="px-1 text-sm font-medium text-slate-900">Perfil del autor</legend>
        <p className="mb-3 text-xs text-slate-500">
          Solo lo que se ve y es útil para prevenir. Todo es opcional: si no lo sabes, déjalo en blanco y saldrá como "No consta".
        </p>
        <div className="grid gap-4 sm:grid-cols-3">
          <Field label="Sexo" htmlFor="t-sex">
            <Select id="t-sex" value={form.suspectSex} onChange={(e) => set('suspectSex', e.target.value as SuspectSex | '')}>
              <Options labels={SEX_LABEL} empty="No consta" />
            </Select>
          </Field>
          <Field label="Edad aproximada" htmlFor="t-age">
            <Select id="t-age" value={form.suspectAge} onChange={(e) => set('suspectAge', e.target.value as AgeRange | '')}>
              <Options labels={AGE_LABEL} empty="No consta" />
            </Select>
          </Field>
          <Field label="Cuántos eran" htmlFor="t-count">
            <Select id="t-count" value={form.suspectsCount} onChange={(e) => set('suspectsCount', e.target.value)}>
              <Options labels={COUNT_LABEL} empty="No consta" />
            </Select>
          </Field>
        </div>
        <div className="mt-4 grid gap-4 sm:grid-cols-2 sm:items-end">
          <Field label="Cómo lo hizo" htmlFor="t-method">
            <Select id="t-method" value={form.method} onChange={(e) => set('method', e.target.value as TheftMethod | '')}>
              <Options labels={METHOD_LABEL} empty="No consta" />
            </Select>
          </Field>
          <div className="pb-2">
            <Check checked={form.repeatOffender} onChange={(v) => set('repeatOffender', v)} label="Ya conocido / reincidente" />
          </div>
        </div>
        <div className="mt-4">
          <Field label="Descripción física y ropa" htmlFor="t-suspect" hint="Para reconocerle si vuelve. No anotes datos innecesarios.">
            <Textarea id="t-suspect" maxLength={500} value={form.suspectDescription} onChange={(e) => set('suspectDescription', e.target.value)} className="min-h-[64px]" />
          </Field>
        </div>
      </fieldset>

      <Field label="Observaciones" htmlFor="t-notes">
        <Textarea id="t-notes" maxLength={500} value={form.notes} onChange={(e) => set('notes', e.target.value)} className="min-h-[64px]" />
      </Field>
    </FormModal>
  );
}
