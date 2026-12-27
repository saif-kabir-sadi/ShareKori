import { useState } from 'react';
import { Search } from 'lucide-react';
import { searchResourcesApi } from '../api/resourceApi';
import ListPagination from '../components/ListPagination';
import ResourceCard from '../components/ResourceCard';
import { useAuth } from '../context/AuthContext';
import usePagedQuery from '../hooks/usePagedQuery';
import useResourceActions from '../hooks/useResourceActions';

export default function ExploreResourcesPage() {
  const { user, isAdmin } = useAuth();
  const { query, setQuery, data, error, refresh: loadResources } = usePagedQuery(
    searchResourcesApi, { q: '', subject: '', page: 0, size: 9 }, 'Failed to load resources', 300,
  );
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const { busyId, withAccess, handleUnlockAndDownload, handleDownload, handleDelete } = useResourceActions(loadResources, setFeedback);

  return (
    <div className="space-y-5">
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h1 className="text-xl font-bold text-slate-900">Explore Notes &amp; Resources</h1>
            <p className="text-sm text-slate-500">
              Search community notes and unlock them using your earned points.
            </p>
          </div>
          {data && <span className="text-xs font-medium text-slate-500">{data.totalElements} resources available</span>}
        </div>

        <div className="mt-4 grid gap-3 sm:grid-cols-3">
          <div className="relative sm:col-span-2">
            <Search className="pointer-events-none absolute top-2.5 left-3.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={query.q}
              onChange={(e) => setQuery({ ...query, q: e.target.value, page: 0 })}
              placeholder="Search by title, topic, or tag..."
              className="w-full rounded-xl border border-slate-300 py-2 pr-3.5 pl-10 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
            />
          </div>
          <input
            type="text"
            value={query.subject}
            onChange={(e) => setQuery({ ...query, subject: e.target.value, page: 0 })}
            placeholder="Filter by subject (e.g. DBMS)"
            className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
          />
        </div>
      </div>

      {feedback.message && (
        <div
          className={`rounded-xl border px-4 py-3 text-sm ${
            feedback.type === 'error'
              ? 'border-rose-200 bg-rose-50 text-rose-700'
              : 'border-emerald-200 bg-emerald-50 text-emerald-700'
          }`}
        >
          {feedback.message}
        </div>
      )}

      {error ? (
        <div role="alert" className="flex justify-between gap-3 rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {error}
          <button type="button" onClick={loadResources} className="font-semibold underline">Retry</button>
        </div>
      ) : !data ? (
        <div className="flex justify-center py-12">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
        </div>
      ) : data.items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
          No resources matched your search. Try clearing filters or share the first note!
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {data.items.map((resource) => (
            <ResourceCard
              key={resource.id}
              resource={withAccess(resource)}
              currentUserId={user?.id}
              isAdmin={isAdmin}
              busyId={busyId}
              onUnlockAndDownload={handleUnlockAndDownload}
              onDownload={handleDownload}
              onDelete={handleDelete}
            />
          ))}
        </div>
      )}

      {data && <ListPagination data={data} label="resources" onPageChange={(page) => setQuery({ ...query, page })} />}
    </div>
  );
}
