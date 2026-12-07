import { useState, type FormEvent } from 'react';
import { useQuery } from '@tanstack/react-query';
import { shiftsApi, usersApi } from '../../api/endpoints';
import type { Shift, ShiftInput, StoreZone } from '../../api/types';
import { Button } from '../../components/ui/Button';
import { Field, FormError, Input, Select } from '../../components/ui/Form';
import { Modal } from '../../components/ui/Modal';
import { ROLE_LABEL, SHIFT_TYPES, ZONE_LABEL } from '../../lib/labels';
import { isoDate, toDateTimeInput } from '../../lib/format';
import { errorMessage, humanize, useApiMutation } from '../../lib/useApiMutation';

interface FormState {
  userId: string;
  shiftType: string;
  zone: StoreZone;
  startTime: string;
  endTime: string;
}

/** Mañana a las 07:00 -> 15:00, como valor por defecto */
function defaultTimes() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  const day = isoDate(d);
  return { startTime: `${day}T07:00`, endTime: `${day}T15:00` };
}

export function ShiftFormModal({ shift, onClose }: { shift?: Shift; onClose: () => void }) {
  const users = useQuery({ queryKey: ['assignable'], queryFn: usersApi.assignable, staleTime: 60_000 });
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState<FormState>(
    shift
      ? {
          userId: String(shift.userId),
          shiftType: shift.shiftType,
          zone: shift.zone,
          startTime: toDateTimeInput(shift.startTime),
          endTime: toDateTimeInput(shift.endTime),
        }
      : { userId: '', shiftType: SHIFT_TYPES[0], zone: 'ENTRADA_PRINCIPAL', ...defaultTimes() },
  );

  const save = useApiMutation((input: ShiftInput) => (shift ? shiftsApi.update(shift.id, input) : shiftsApi.create(input)), {
    invalidate: ['shifts', 'my-shifts'],
    success: shift ? 'Turno actualizado' : 'Turno creado',
    toastErrors: false,
    onSuccess: onClose,
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    if (form.endTime <= form.startTime) {
      setError('La hora de fin debe ser posterior a la de inicio');
      return;
    }
    save.mutate({ ...form, userId: Number(form.userId) });
  };

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) => setForm((f) => ({ ...f, [key]: value }));

  return (
    <Modal
      open
      title={shift ? `Editar turno #${shift.id}` : 'Nuevo turno'}
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form="shift-form" loading={save.isPending}>
            {shift ? 'Guardar cambios' : 'Crear turno'}
          </Button>
        </>
      }
    >
      <form id="shift-form" onSubmit={submit} className="space-y-4">
        <FormError message={error ?? (save.error ? errorMessage(save.error) : null)} />
        <Field label="Vigilante" htmlFor="userId">
          <Select id="userId" required value={form.userId} onChange={(e) => set('userId', e.target.value)} disabled={users.isLoading}>
            <option value="">{users.isLoading ? 'Cargando…' : 'Selecciona una persona'}</option>
            {users.data?.map((u) => (
              <option key={u.id} value={u.id}>
                {u.username} ({ROLE_LABEL[u.role]})
              </option>
            ))}
          </Select>
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Inicio" htmlFor="startTime">
            <Input id="startTime" type="datetime-local" required value={form.startTime} onChange={(e) => set('startTime', e.target.value)} />
          </Field>
          <Field label="Fin" htmlFor="endTime">
            <Input id="endTime" type="datetime-local" required min={form.startTime} value={form.endTime} onChange={(e) => set('endTime', e.target.value)} />
          </Field>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Tipo de turno" htmlFor="shiftType">
            <Select id="shiftType" value={form.shiftType} onChange={(e) => set('shiftType', e.target.value)}>
              {SHIFT_TYPES.map((t) => (
                <option key={t} value={t}>
                  {humanize(t)}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Zona" htmlFor="shift-zone">
            <Select id="shift-zone" value={form.zone} onChange={(e) => set('zone', e.target.value as StoreZone)}>
              {Object.entries(ZONE_LABEL).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </Select>
          </Field>
        </div>
        <p className="text-xs text-slate-500">El sistema impide asignar dos turnos que se solapen a la misma persona.</p>
      </form>
    </Modal>
  );
}
