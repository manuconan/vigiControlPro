import { useState, type FormEvent } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { usersApi } from '../../api/endpoints';
import type { Role, User, UserUpdateInput } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import { FilterBar, FilterSelect, SearchInput } from '../../components/Filters';
import { Badge, RoleBadge } from '../../components/ui/Badges';
import { Button } from '../../components/ui/Button';
import { Field, FormError, Input, Select } from '../../components/ui/Form';
import { ConfirmDialog, Modal } from '../../components/ui/Modal';
import { Card, EmptyState, LoadingRows, PageHeader, Pagination, SortHeader, tdClass, thClass } from '../../components/ui/Table';
import { ROLE_LABEL } from '../../lib/labels';
import { formatDateTime } from '../../lib/format';
import { errorMessage, useApiMutation } from '../../lib/useApiMutation';
import { useListParams } from '../../lib/useListParams';

const ENABLED_OPTIONS = { true: 'Activos', false: 'Desactivados' };

export function UsersPage() {
  const { user: me } = useAuth();
  const list = useListParams([], 'username,asc');
  const [editing, setEditing] = useState<User | 'new' | null>(null);
  const [deleting, setDeleting] = useState<User | null>(null);

  const { data, isLoading, isFetching } = useQuery({
    queryKey: ['users', 'list', list.query],
    queryFn: () => usersApi.search(list.query),
    placeholderData: keepPreviousData,
  });

  const remove = useApiMutation((id: number) => usersApi.remove(id), {
    invalidate: ['users', 'assignable'],
    success: 'Usuario eliminado',
    onSuccess: () => setDeleting(null),
  });

  return (
    <>
      <PageHeader
        title="Usuarios"
        description="Cuentas con acceso a la aplicación y sus permisos."
        actions={
          <Button onClick={() => setEditing('new')}>
            <Plus className="h-4 w-4" /> Nuevo usuario
          </Button>
        }
      />

      <Card>
        <FilterBar activeFilters={list.activeFilters} onClear={list.clear}>
          <div className="grid gap-3 md:grid-cols-3">
            <SearchInput value={list.get('q')} onChange={(q) => list.setFilters({ q })} placeholder="Buscar por nombre de usuario" />
            <FilterSelect value={list.get('role')} onChange={(role) => list.setFilters({ role })} placeholder="Todos los roles" options={ROLE_LABEL} />
            <FilterSelect value={list.get('enabled')} onChange={(enabled) => list.setFilters({ enabled })} placeholder="Activos y desactivados" options={ENABLED_OPTIONS} />
          </div>
        </FilterBar>

        {isLoading ? (
          <LoadingRows />
        ) : !data || data.content.length === 0 ? (
          <EmptyState title="No hay usuarios" description={list.activeFilters ? 'Prueba a quitar algún filtro.' : undefined} />
        ) : (
          <>
            <div className={`overflow-x-auto transition-opacity ${isFetching ? 'opacity-60' : ''}`}>
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-medium uppercase tracking-wide text-slate-500">
                  <tr>
                    <SortHeader field="username" sort={list.sort} onSort={list.setSort}>
                      Usuario
                    </SortHeader>
                    <SortHeader field="role" sort={list.sort} onSort={list.setSort}>
                      Rol
                    </SortHeader>
                    <SortHeader field="enabled" sort={list.sort} onSort={list.setSort}>
                      Estado
                    </SortHeader>
                    <SortHeader field="createdAt" sort={list.sort} onSort={list.setSort}>
                      Alta
                    </SortHeader>
                    <th className={`${thClass} text-right`}>Acciones</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {data.content.map((u) => (
                    <tr key={u.id} className="hover:bg-slate-50">
                      <td className={tdClass}>
                        <div className="flex items-center gap-3">
                          <div className="flex h-8 w-8 items-center justify-center rounded-full bg-slate-100 text-xs font-semibold uppercase text-slate-600">
                            {u.username.slice(0, 2)}
                          </div>
                          <span className="font-medium text-slate-900">{u.username}</span>
                          {u.id === me?.id && <span className="text-xs text-slate-400">(tú)</span>}
                        </div>
                      </td>
                      <td className={tdClass}>
                        <div className="flex flex-wrap items-center gap-1">
                          <RoleBadge role={u.role} />
                          {u.complaintsAccess && u.role !== 'ROLE_ADMIN' && <Badge tone="orange">Denuncias</Badge>}
                        </div>
                      </td>
                      <td className={tdClass}>
                        {u.enabled ? (
                          <Badge tone="green" dot>
                            Activo
                          </Badge>
                        ) : (
                          <Badge tone="gray" dot>
                            Desactivado
                          </Badge>
                        )}
                      </td>
                      <td className={`${tdClass} whitespace-nowrap text-slate-600`}>{formatDateTime(u.createdAt)}</td>
                      <td className={`${tdClass} text-right`}>
                        <div className="flex justify-end gap-1">
                          <Button size="sm" variant="ghost" onClick={() => setEditing(u)} aria-label={`Editar ${u.username}`} title="Editar">
                            <Pencil className="h-4 w-4" />
                          </Button>
                          {u.id !== me?.id && (
                            <Button
                              size="sm"
                              variant="ghost"
                              className="text-red-600 hover:bg-red-50 hover:text-red-700"
                              onClick={() => setDeleting(u)}
                              aria-label={`Eliminar ${u.username}`}
                              title="Eliminar"
                            >
                              <Trash2 className="h-4 w-4" />
                            </Button>
                          )}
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

      {editing && <UserFormModal user={editing === 'new' ? undefined : editing} isSelf={editing !== 'new' && editing.id === me?.id} onClose={() => setEditing(null)} />}
      <ConfirmDialog
        open={!!deleting}
        title="Eliminar usuario"
        message={
          <>
            Se eliminará la cuenta <strong>{deleting?.username}</strong>. Si tiene incidencias, intervenciones o turnos registrados no se podrá
            borrar: en ese caso desactívala.
          </>
        }
        loading={remove.isPending}
        onConfirm={() => deleting && remove.mutate(deleting.id)}
        onClose={() => setDeleting(null)}
      />
    </>
  );
}

function UserFormModal({ user, isSelf, onClose }: { user?: User; isSelf: boolean; onClose: () => void }) {
  const [username, setUsername] = useState(user?.username ?? '');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>(user?.role ?? 'ROLE_VIGILANTE');
  const [enabled, setEnabled] = useState(user?.enabled ?? true);
  const [complaintsAccess, setComplaintsAccess] = useState(user?.complaintsAccess ?? false);

  const save = useApiMutation(
    () => {
      if (!user) return usersApi.create({ username: username.trim(), password, roleName: role, complaintsAccess });
      const changes: UserUpdateInput = {};
      if (username.trim() !== user.username) changes.username = username.trim();
      if (password) changes.password = password;
      if (role !== user.role) changes.roleName = role;
      if (enabled !== user.enabled) changes.enabled = enabled;
      if (complaintsAccess !== user.complaintsAccess) changes.complaintsAccess = complaintsAccess;
      return usersApi.update(user.id, changes);
    },
    {
      invalidate: ['users', 'assignable'],
      success: user ? 'Usuario actualizado' : 'Usuario creado',
      toastErrors: false,
      onSuccess: onClose,
    },
  );

  const submit = (e: FormEvent) => {
    e.preventDefault();
    save.mutate();
  };

  return (
    <Modal
      open
      title={user ? `Editar ${user.username}` : 'Nuevo usuario'}
      onClose={onClose}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form="user-form" loading={save.isPending}>
            {user ? 'Guardar cambios' : 'Crear usuario'}
          </Button>
        </>
      }
    >
      <form id="user-form" onSubmit={submit} className="space-y-4">
        <FormError message={save.error ? errorMessage(save.error) : null} />
        <Field label="Usuario" htmlFor="u-username" hint="3–50 caracteres: letras, números, punto, guion y guion bajo">
          <Input
            id="u-username"
            required
            minLength={3}
            maxLength={50}
            pattern="[a-zA-Z0-9._\-]+"
            autoComplete="off"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
          />
        </Field>
        <Field label={user ? 'Nueva contraseña' : 'Contraseña'} htmlFor="u-password" hint={user ? 'Déjala vacía para no cambiarla' : 'Mínimo 8 caracteres'}>
          <Input
            id="u-password"
            type="password"
            required={!user}
            minLength={8}
            maxLength={100}
            autoComplete="new-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </Field>
        <Field label="Rol" htmlFor="u-role" hint={isSelf ? 'No puedes cambiar tu propio rol' : undefined}>
          <Select id="u-role" value={role} disabled={isSelf} onChange={(e) => setRole(e.target.value as Role)}>
            {Object.entries(ROLE_LABEL).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </Select>
        </Field>
        <label className="flex items-start gap-3">
          <input
            type="checkbox"
            className="mt-0.5 h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-600"
            checked={role === 'ROLE_ADMIN' || complaintsAccess}
            disabled={role === 'ROLE_ADMIN'}
            onChange={(e) => setComplaintsAccess(e.target.checked)}
          />
          <span className="text-sm">
            <span className="font-medium text-slate-900">Acceso a casos de denuncias</span>
            <span className="block text-slate-500">
              {role === 'ROLE_ADMIN'
                ? 'Los administradores siempre tienen acceso.'
                : 'Datos personales y fotos: dáselo solo a quien lo necesite. Se puede retirar en cualquier momento.'}
            </span>
          </span>
        </label>
        {user && (
          <label className="flex items-start gap-3">
            <input
              type="checkbox"
              className="mt-0.5 h-4 w-4 rounded border-slate-300 text-brand-600 focus:ring-brand-600"
              checked={enabled}
              disabled={isSelf}
              onChange={(e) => setEnabled(e.target.checked)}
            />
            <span className="text-sm">
              <span className="font-medium text-slate-900">Cuenta activa</span>
              <span className="block text-slate-500">Una cuenta desactivada no puede iniciar sesión, pero conserva su historial.</span>
            </span>
          </label>
        )}
      </form>
    </Modal>
  );
}
