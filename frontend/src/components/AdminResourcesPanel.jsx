import { useState } from 'react';
import { fetchAdminResourcesApi, updateAdminResourceStatusApi } from '../api/adminApi';
import { getApiErrorMessage } from '../api/client';
import { downloadResourceApi } from '../api/resourceApi';
import useAdminPage from '../hooks/useAdminPage';
import AdminListPagination from './AdminListPagination';
import { formatFileSize } from './DragDropUploader';

const actionClass = 'rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50';
const statusClass = {
  ACTIVE: 'bg-emerald-50 text-emerald-800',
  HIDDEN: 'bg-amber-50 text-amber-800',
  DELETED: 'bg-rose-50 text-rose-800',
};
const statusMessages = { ACTIVE: 'restored', HIDDEN: 'hidden', DELETED: 'deleted' };

export default function AdminResourcesPanel({ onDashboardChange }) {
  const { query, setQuery, data, error, refresh } = useAdminPage(
    fetchAdminResourcesApi, { q: '', status: '', page: 0 }, 'Could not load resources',
  );
  const [search, setSearch] = useState('');
  const [busyId, setBusyId] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const runAction = async (resource, perform, message) => {
    setBusyId(resource.id);
    setFeedback(null);
    try {
      await perform();
      if (message) setFeedback({ message });
      refresh();
      onDashboardChange();
    } catch (error) {
      if (error.response?.status === 409) {
        refresh();
        onDashboardChange();
      }
      setFeedback({ error: true, message: getApiErrorMessage(error, 'Could not complete resource action') });
    } finally {
      setBusyId(null);
    }
  };

  const updateStatus = (resource, status) => {
    if (status === 'DELETED' && !window.confirm(`Permanently delete “${resource.title}” and remove its file?`)) return;
    return runAction(resource, () => updateAdminResourceStatusApi(resource.id, status), `Resource ${statusMessages[status]}.`);
  };

  return (
    <section aria-labelledby="admin-resources-heading" className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div className="space-y-3 border-b border-slate-100 px-5 py-4">
        <h2 id="admin-resources-heading" className="text-base font-semibold text-slate-900">Resource Management</h2>
        <div className="flex flex-wrap items-center gap-3">
          <form
            role="search"
            aria-label="Find resources"
            onSubmit={(event) => {
              event.preventDefault();
              setQuery({ ...query, q: search.trim(), page: 0 });
            }}
            className="flex min-w-0 flex-wrap items-center gap-2"
          >
            <input type="search" aria-label="Search resources" placeholder="Title or subject" value={search} onChange={(event) => setSearch(event.target.value)} className="min-w-0 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            <button type="submit" className={actionClass}>Search</button>
          </form>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            Status
            <select value={query.status} onChange={(event) => setQuery({ ...query, status: event.target.value, page: 0 })} className="rounded-lg border border-slate-300 px-3 py-2 text-sm">
              <option value="">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="HIDDEN">Hidden</option>
              <option value="DELETED">Deleted</option>
            </select>
          </label>
        </div>
      </div>
      {feedback && (
        <p role={feedback.error ? 'alert' : 'status'} className={`border-b border-slate-100 px-5 py-3 text-sm ${feedback.error ? 'text-rose-800' : 'text-emerald-800'}`}>
          {feedback.message}
        </p>
      )}
      {error ? (
        <div role="alert" className="flex flex-wrap items-center justify-between gap-3 px-5 py-4 text-sm text-rose-800">
          <p>{error}</p>
          <button type="button" onClick={refresh} className="font-semibold underline">Retry</button>
        </div>
      ) : !data ? (
        <p role="status" className="px-5 py-6 text-sm text-slate-600">Loading resources…</p>
      ) : data.items.length === 0 ? (
        <p className="px-5 py-6 text-sm text-slate-600">No resources found.</p>
      ) : (
        <>
          <ul className="divide-y divide-slate-100">
            {data.items.map((resource) => {
              const canManageFile = resource.status !== 'DELETED';
              const disabled = busyId !== null;

              return (
                <li key={resource.id} className="space-y-3 px-5 py-4">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="min-w-0">
                      <h3 className="break-words text-sm font-semibold text-slate-900">{resource.title}</h3>
                      <p className="break-words text-xs text-slate-600">{resource.subject} · Uploaded by @{resource.uploaderUsername}</p>
                    </div>
                    <span className={`rounded-full px-2 py-1 text-xs font-semibold capitalize ${statusClass[resource.status]}`}>{resource.status.toLowerCase()}</span>
                  </div>
                  <details className="break-words text-sm text-slate-700">
                    <summary className="cursor-pointer text-xs font-semibold text-indigo-700">Resource details</summary>
                    <dl className="mt-2 grid gap-2 rounded-lg bg-slate-50 p-3 text-xs sm:grid-cols-2">
                      <div><dt className="font-semibold">File</dt><dd>{resource.fileName} · {formatFileSize(resource.fileSize)}</dd></div>
                      <div><dt className="font-semibold">Downloads</dt><dd>{resource.downloadCount}</dd></div>
                      <div><dt className="font-semibold">Point cost</dt><dd>{resource.pointCost}</dd></div>
                      {resource.tags && <div><dt className="font-semibold">Tags</dt><dd>{resource.tags}</dd></div>}
                      {resource.description && (
                        <div className="sm:col-span-2"><dt className="font-semibold">Description</dt><dd className="whitespace-pre-wrap">{resource.description}</dd></div>
                      )}
                    </dl>
                  </details>
                  {canManageFile && (
                    <div className="flex flex-wrap items-center gap-2">
                      <button type="button" className={actionClass} disabled={disabled} onClick={() => runAction(resource, () => downloadResourceApi(resource.id, resource.fileName))}>Download</button>
                      {resource.status === 'HIDDEN' ? (
                        <button type="button" className={actionClass} disabled={disabled} onClick={() => updateStatus(resource, 'ACTIVE')}>Restore</button>
                      ) : (
                        <button type="button" className={actionClass} disabled={disabled} onClick={() => updateStatus(resource, 'HIDDEN')}>Hide</button>
                      )}
                      <button type="button" className="rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-800 hover:bg-rose-50 disabled:opacity-50" disabled={disabled} onClick={() => updateStatus(resource, 'DELETED')}>Delete</button>
                      {busyId === resource.id && <span role="status" className="text-xs text-slate-600">Working…</span>}
                    </div>
                  )}
                </li>
              );
            })}
          </ul>
          <AdminListPagination data={data} label="resources" onPageChange={(page) => setQuery({ ...query, page })} />
        </>
      )}
    </section>
  );
}
