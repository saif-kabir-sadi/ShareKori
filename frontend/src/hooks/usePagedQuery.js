import { useEffect, useState } from 'react';
import { getApiErrorMessage } from '../api/client';

export default function usePagedQuery(loadPage, initialQuery, errorMessage, delay = 0) {
  const [query, setQuery] = useState(initialQuery);
  const [result, setResult] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    const timer = setTimeout(() => loadPage(query, controller.signal)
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
      }), delay);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [query, loadPage, errorMessage, delay]);

  const current = result?.query === query ? result : null;

  return {
    query,
    setQuery,
    data: current?.data,
    error: current?.error,
    refresh: () => setQuery((previous) => ({ ...previous })),
  };
}
