import { Navigate, Outlet, useLocation } from 'react-router-dom';
import type { Role } from '../api/types';
import { useAuth } from './AuthContext';
import { FullPageSpinner } from '../components/ui/Spinner';

/** Protege rutas: sin sesión -> /login; sin el rol necesario -> inicio. */
export function RequireAuth({ roles }: { roles?: Role[] }) {
  const { user, initializing, hasRole } = useAuth();
  const location = useLocation();

  if (initializing) return <FullPageSpinner />;
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
  if (roles && !hasRole(...roles)) return <Navigate to="/" replace />;

  return <Outlet />;
}
