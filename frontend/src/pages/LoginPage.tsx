import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { Button } from '../components/ui/Button';
import { Field, FormError, Input } from '../components/ui/Form';
import { ApiError } from '../api/client';

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const redirectTo = (location.state as { from?: string } | null)?.from ?? '/';

  if (user) return <Navigate to={redirectTo} replace />;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await login(username, password);
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Error inesperado');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen">
      <div className="relative hidden w-1/2 flex-col justify-between bg-slate-900 p-12 text-white lg:flex">
        <div className="flex items-center gap-3">
          <ShieldCheck className="h-8 w-8 text-brand-500" />
          <span className="text-lg font-semibold">VigiControl Pro</span>
        </div>
        <div>
          <h2 className="text-3xl font-semibold leading-tight">
            Toda la seguridad del centro,
            <br />
            en un solo lugar.
          </h2>
          <p className="mt-4 max-w-md text-slate-400">
            Registra incidencias, coordina intervenciones y planifica los turnos del equipo de vigilancia.
          </p>
        </div>
        <p className="text-xs text-slate-500">© {new Date().getFullYear()} VigiControl Pro</p>
      </div>

      <div className="flex flex-1 items-center justify-center px-4 py-12 sm:px-8">
        <div className="w-full max-w-sm">
          <div className="mb-8 flex items-center gap-2 lg:hidden">
            <ShieldCheck className="h-7 w-7 text-brand-600" />
            <span className="font-semibold">VigiControl Pro</span>
          </div>
          <h1 className="text-2xl font-semibold text-slate-900">Iniciar sesión</h1>
          <p className="mt-1 text-sm text-slate-500">
            Accede con tu usuario del equipo de seguridad.
          </p>

          <form onSubmit={submit} className="mt-8 space-y-5">
            <FormError message={error} />
            <Field label="Usuario" htmlFor="username">
              <Input id="username" autoComplete="username" required value={username} onChange={(e) => setUsername(e.target.value)} />
            </Field>
            <Field label="Contraseña" htmlFor="password">
              <Input
                id="password"
                type="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </Field>
            <Button type="submit" className="w-full" loading={loading}>
              Entrar
            </Button>
          </form>

          <p className="mt-6 text-center text-sm text-slate-500">
            ¿No tienes cuenta? Pídesela al administrador del equipo.
          </p>
        </div>
      </div>
    </div>
  );
}
