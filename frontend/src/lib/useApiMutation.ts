import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ApiError } from '../api/client';
import { useToast } from '../components/ui/Toast';

export const errorMessage = (error: unknown) => (error instanceof ApiError ? error.message : 'Error inesperado');

interface Options<TVars, TData> {
  /** Mensaje del aviso verde al terminar bien */
  success?: string | ((data: TData, vars: TVars) => string);
  /** Prefijos de claves de React Query que hay que recargar */
  invalidate?: string[];
  onSuccess?: (data: TData, vars: TVars) => void;
  /** false en formularios: el error se muestra dentro del propio formulario */
  toastErrors?: boolean;
}

/** useMutation + recarga de listados + avisos, para no repetirlo en cada página */
export function useApiMutation<TVars = void, TData = unknown>(
  mutationFn: (vars: TVars) => Promise<TData>,
  { success, invalidate = [], onSuccess, toastErrors = true }: Options<TVars, TData> = {},
) {
  const queryClient = useQueryClient();
  const toast = useToast();

  return useMutation<TData, unknown, TVars>({
    mutationFn,
    onSuccess: (data, vars) => {
      invalidate.forEach((key) => queryClient.invalidateQueries({ queryKey: [key] }));
      if (success) toast.success(typeof success === 'function' ? success(data, vars) : success);
      onSuccess?.(data, vars);
    },
    onError: (error) => {
      if (toastErrors) toast.error(errorMessage(error));
    },
  });
}

/** "ASISTENCIA" -> "Asistencia" */
export const humanize = (value: string) => value.charAt(0) + value.slice(1).toLowerCase().replace(/_/g, ' ');
