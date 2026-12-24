import { useEffect, useState } from 'react';
import { fetchAdminReportsApi, resolveAdminReportApi } from '../api/adminApi';
import { getApiErrorMessage } from '../api/client';
import { downloadResourceApi, fetchResourceApi } from '../api/resourceApi';

const filters = [
  { value: 'PENDING', label: 'Pending' },
  { value: 'REVIEWED', label: 'Reviewed' },
  { value: 'DISMISSED', label: 'Dismissed' },
];

const reportDateFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
});

export default function AdminReportsQueue({ onDashboardChange }) {
  const [query, setQuery] = useState({ status: 'PENDING', page: 0 });
  const [result, setResult] = useState(null);
  const [downloadingId, setDownloadingId] = useState(null);
  const [downloadError, setDownloadError] = useState(null);
  const [resolvingId, setResolvingId] = useState(null);
  const [reviewFeedback, setReviewFeedback] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    fetchAdminReportsApi(query, controller.signal)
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
          setResult({ query, error: getApiErrorMessage(error, 'Could not load reports') });
        }
      });
    return () => controller.abort();
  }, [query]);

  const currentResult = result?.query === query ? result : null;
  const { data, error } = currentResult ?? {};

  const refreshQueue = () => setQuery((current) => ({ ...current }));

  const resolveReport = async (report, warnAndHide) => {
    setResolvingId(report.id);
    setReviewFeedback(null);
    try {
      await resolveAdminReportApi(report.id, {
        status: warnAndHide ? 'REVIEWED' : 'DISMISSED',
        warnUploader: warnAndHide,
        hideResource: warnAndHide,
      });
      setReviewFeedback({ message: warnAndHide ? 'Report marked reviewed.' : 'Report dismissed.' });
      refreshQueue();
      onDashboardChange();
    } catch (error) {
      if (error.response?.status === 409) {
        refreshQueue();
        onDashboardChange();
      }
      setReviewFeedback({ error: true, message: getApiErrorMessage(error, 'Could not update report') });
    } finally {
      setResolvingId(null);
    }
  };

  const download = async (report) => {
    setDownloadingId(report.id);
    setDownloadError(null);
    try {
      const resource = await fetchResourceApi(report.resourceId);
      await downloadResourceApi(resource.id, resource.fileName);
      onDashboardChange();
    } catch (error) {
      setDownloadError({ id: report.id, message: getApiErrorMessage(error, 'Could not download resource') });
    } finally {
      setDownloadingId(null);
    }
  };

  return (
    <section aria-labelledby="reports-queue-heading" className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-5 py-4">
        <h2 id="reports-queue-heading" className="text-base font-semibold text-slate-900">Reports Queue</h2>
        <div role="group" aria-label="Report status" className="flex flex-wrap gap-1 rounded-lg bg-slate-100 p-1">
          {filters.map(({ value, label }) => (
            <button
              key={value}
              type="button"
              aria-pressed={query.status === value}
              onClick={() => query.status !== value && setQuery({ status: value, page: 0 })}
              className={`rounded-md px-2.5 py-1.5 text-xs font-semibold sm:px-3 ${
                query.status === value ? 'bg-white text-indigo-700 shadow-xs' : 'text-slate-600 hover:text-indigo-700'
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {reviewFeedback && (
        <p
          role={reviewFeedback.error ? 'alert' : 'status'}
          className={`border-b border-slate-100 px-5 py-3 text-sm ${
            reviewFeedback.error ? 'text-rose-800' : 'text-emerald-800'
          }`}
        >
          {reviewFeedback.message}
        </p>
      )}
      {error ? (
        <div role="alert" className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 text-sm text-rose-800">
          <p>{error}</p>
          <button type="button" onClick={refreshQueue} className="font-semibold underline">
            Retry
          </button>
        </div>
      ) : !data ? (
        <p role="status" className="px-5 py-6 text-sm text-slate-600">Loading reports…</p>
      ) : data.items.length === 0 ? (
        <p className="px-5 py-6 text-sm text-slate-600">No {query.status.toLowerCase()} reports.</p>
      ) : (
        <>
          <ul className="divide-y divide-slate-100">
            {data.items.map((report) => (
              <li key={report.id} className="px-5 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1">
                  <h3 className="min-w-0 break-words text-sm font-semibold text-slate-900">{report.resourceTitle}</h3>
                  <time dateTime={report.createdAt} className="text-xs text-slate-500">
                    {reportDateFormat.format(new Date(report.createdAt))}
                  </time>
                </div>
                <p className="mt-1 break-words text-xs text-slate-600">
                  Uploaded by @{report.uploaderUsername} · Reported by @{report.reporterUsername}
                </p>
                <p className="mt-2 whitespace-pre-wrap break-words text-sm text-slate-800">{report.reason}</p>
                <div className="mt-3 flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    disabled={downloadingId !== null}
                    onClick={() => download(report)}
                    className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                  >
                    {downloadingId === report.id ? 'Downloading…' : 'Download resource'}
                  </button>
                  {report.status === 'PENDING' && (
                    <>
                      <button
                        type="button"
                        disabled={resolvingId !== null}
                        onClick={() => resolveReport(report, true)}
                        className="rounded-lg bg-rose-700 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-800 disabled:opacity-50"
                      >
                        Warn Uploader &amp; Hide Resource
                      </button>
                      <button
                        type="button"
                        disabled={resolvingId !== null}
                        onClick={() => resolveReport(report, false)}
                        className="rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                      >
                        Dismiss
                      </button>
                      {resolvingId === report.id && <span role="status" className="text-xs text-slate-600">Saving…</span>}
                    </>
                  )}
                </div>
                {downloadError?.id === report.id && (
                  <p role="alert" className="mt-2 text-xs text-rose-800">{downloadError.message}</p>
                )}
              </li>
            ))}
          </ul>
          {data.totalPages > 1 && (
            <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 px-5 py-4 text-xs text-slate-600">
              <p>Page {data.page + 1} of {data.totalPages} · {data.totalElements} reports</p>
              <div className="flex gap-2">
                <button
                  type="button"
                  disabled={data.page === 0}
                  onClick={() => setQuery({ ...query, page: data.page - 1 })}
                  className="rounded-lg border border-slate-200 px-3 py-1.5 font-semibold hover:bg-slate-50 disabled:opacity-50"
                >
                  Previous
                </button>
                <button
                  type="button"
                  disabled={data.last}
                  onClick={() => setQuery({ ...query, page: data.page + 1 })}
                  className="rounded-lg border border-slate-200 px-3 py-1.5 font-semibold hover:bg-slate-50 disabled:opacity-50"
                >
                  Next
                </button>
              </div>
            </div>
          )}
        </>
      )}
    </section>
  );
}
