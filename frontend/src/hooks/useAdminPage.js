import { useEffect, useState } from 'react';
import { getApiErrorMessage } from '../api/client';

export default function useAdminPage(loadPage, initialQuery, errorMessage) {
  const [query, setQuery] = useState(initialQuery);
  const [result, setResult] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    loadPage(query, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return;
        const lastPage = Math.max(0, data.totalPages - 1);
        if (query.page > lastPage) {
          setQuery((current) => current === query ? { ...query, page: lastPage } : current);
          return;
        }
        setResult({ query, data });
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setResult({ query, error: getApiErrorMessage(error, errorMessage) });
        }
      });
    return () => controller.abort();
  }, [query, loadPage, errorMessage]);

  const current = result?.query === query ? result : null;

  return {
    query,
    setQuery,
    data: current?.data,
    error: current?.error,
    refresh: () => setQuery((previous) => ({ ...previous })),
  };
}
