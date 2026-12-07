import { Component, type ErrorInfo, type ReactNode } from 'react';
import { AlertTriangle } from 'lucide-react';

interface Props {
  children: ReactNode;
  /** Al cambiar (p.ej. la ruta) se limpia el error */
  resetKey?: string;
}

interface State {
  error: Error | null;
}

/** Evita que un fallo en una página deje la aplicación en blanco */
export class ErrorBoundary extends Component<Props, State> {
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error('Error de interfaz', error, info.componentStack);
  }

  componentDidUpdate(prev: Props) {
    if (this.state.error && prev.resetKey !== this.props.resetKey) this.setState({ error: null });
  }

  render() {
    if (!this.state.error) return this.props.children;
    return (
      <div className="py-24 text-center">
        <AlertTriangle className="mx-auto h-10 w-10 text-amber-500" />
        <h1 className="mt-3 text-lg font-semibold text-slate-900">Algo ha fallado al mostrar esta página</h1>
        <p className="mt-1 text-sm text-slate-500">Recarga la página. Si vuelve a ocurrir, avisa al administrador.</p>
        <button
          onClick={() => window.location.reload()}
          className="mt-6 rounded-md bg-brand-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-brand-700"
        >
          Recargar
        </button>
      </div>
    );
  }
}
