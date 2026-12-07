import { useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import type { QueryParams } from '../api/client';

/**
 * Guarda filtros, página, tamaño y orden en la URL (?status=ABIERTA&page=2...).
 * Así un listado filtrado se puede recargar, compartir o volver atrás con el navegador.
 *
 * @param multi   claves que admiten varios valores (status=A&status=B)
 * @param defaultSort orden por defecto, p.ej. "createdAt,desc"
 */
export function useListParams(multi: string[], defaultSort: string, defaults: Record<string, string> = {}) {
  const [searchParams, setSearchParams] = useSearchParams();

  const get = useCallback((key: string) => searchParams.get(key) ?? defaults[key] ?? '', [searchParams, defaults]);
  const getAll = useCallback((key: string) => searchParams.getAll(key), [searchParams]);

  const page = Number(searchParams.get('page') ?? 0);
  const size = Number(searchParams.get('size') ?? 20);
  const sort = searchParams.get('sort') ?? defaultSort;

  /** Cambia uno o varios filtros y vuelve a la primera página */
  const setFilters = useCallback(
    (changes: Record<string, string | string[] | null>) => {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          Object.entries(changes).forEach(([key, value]) => {
            next.delete(key);
            if (Array.isArray(value)) value.forEach((v) => next.append(key, v));
            else if (value) next.set(key, value);
          });
          if (!('page' in changes)) next.delete('page');
          return next;
        },
        { replace: true },
      );
    },
    [setSearchParams],
  );

  const toggle = useCallback(
    (key: string, value: string) => {
      const current = searchParams.getAll(key);
      setFilters({ [key]: current.includes(value) ? current.filter((v) => v !== value) : [...current, value] });
    },
    [searchParams, setFilters],
  );

  const clear = useCallback(() => setSearchParams(new URLSearchParams(), { replace: true }), [setSearchParams]);

  /** Parámetros listos para enviar al backend */
  const query: QueryParams = useMemo(() => {
    const q: QueryParams = { page, size, sort };
    const keys = new Set([...searchParams.keys(), ...Object.keys(defaults)]);
    keys.forEach((key) => {
      if (['page', 'size', 'sort'].includes(key)) return;
      q[key] = multi.includes(key) ? searchParams.getAll(key) : (searchParams.get(key) ?? defaults[key]);
    });
    return q;
  }, [searchParams, page, size, sort, multi, defaults]);

  const activeFilters = [...searchParams.keys()].filter((k) => !['page', 'size', 'sort'].includes(k)).length;

  return {
    get,
    getAll,
    page,
    size,
    sort,
    query,
    activeFilters,
    setFilters,
    toggle,
    clear,
    setPage: (p: number) => setFilters({ page: String(p) }),
    setSize: (s: number) => setFilters({ size: String(s) }),
    setSort: (s: string) => setFilters({ sort: s }),
  };
}
