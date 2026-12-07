import { Link } from 'react-router-dom';

export function NotFoundPage() {
  return (
    <div className="py-24 text-center">
      <p className="text-sm font-semibold text-brand-600">404</p>
      <h1 className="mt-2 text-2xl font-semibold text-slate-900">Página no encontrada</h1>
      <p className="mt-2 text-sm text-slate-500">La dirección no existe o ya no está disponible.</p>
      <Link to="/" className="mt-6 inline-block text-sm font-medium text-brand-600 hover:text-brand-700">
        Volver al panel
      </Link>
    </div>
  );
}
