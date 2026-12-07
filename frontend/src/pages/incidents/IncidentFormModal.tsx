import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { incidentsApi } from '../../api/endpoints';
import type { Incident, IncidentInput, IncidentPriority, IncidentType, StoreZone } from '../../api/types';
import { Button } from '../../components/ui/Button';
import { Field, FormError, Select, Textarea } from '../../components/ui/Form';
import { Modal } from '../../components/ui/Modal';
import { PRIORITY_LABEL, TYPE_LABEL, ZONE_LABEL } from '../../lib/labels';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';

const MAX = 500;

/** Alta y edición de incidencias. Se monta solo cuando está abierto, así el estado empieza limpio. */
export function IncidentFormModal({ incident, onClose }: { incident?: Incident; onClose: () => void }) {
  const navigate = useNavigate();
  const [form, setForm] = useState<IncidentInput>(
    incident
      ? { description: incident.description, priority: incident.priority, type: incident.type, zone: incident.zone }
      : { description: '', priority: 'MEDIA', type: 'OTRO', zone: 'PASILLO_VENTA' },
  );

  const save = useApiMutation((input: IncidentInput) => (incident ? incidentsApi.update(incident.id, input) : incidentsApi.create(input)), {
    invalidate: ['incidents', 'incident'],
    success: incident ? 'Incidencia actualizada' : 'Incidencia registrada',
    toastErrors: false,
    onSuccess: (saved) => {
      onClose();
      if (!incident) navigate(`/incidencias/${saved.id}`);
    },
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    save.mutate({ ...form, description: form.description.trim() });
  };

  return (
    <Modal
      open
      title={incident ? `Editar incidencia #${incident.id}` : 'Registrar incidencia'}
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form="incident-form" loading={save.isPending}>
            {incident ? 'Guardar cambios' : 'Registrar'}
          </Button>
        </>
      }
    >
      <form id="incident-form" onSubmit={submit} className="space-y-4">
        <FormError message={save.error ? errorMessage(save.error) : null} />
        <Field label="Descripción" htmlFor="description" hint={`${form.description.length}/${MAX} caracteres`}>
          <Textarea
            id="description"
            required
            maxLength={MAX}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            placeholder="¿Qué ha ocurrido? Indica personas implicadas, objetos y cualquier dato útil."
          />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Tipo" htmlFor="type">
            <Select id="type" value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value as IncidentType })}>
              {Object.entries(TYPE_LABEL).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Prioridad" htmlFor="priority">
            <Select id="priority" value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value as IncidentPriority })}>
              {Object.entries(PRIORITY_LABEL).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </Select>
          </Field>
        </div>
        <Field label="Zona de la tienda" htmlFor="zone">
          <Select id="zone" value={form.zone} onChange={(e) => setForm({ ...form, zone: e.target.value as StoreZone })}>
            {Object.entries(ZONE_LABEL).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </Select>
        </Field>
      </form>
    </Modal>
  );
}
