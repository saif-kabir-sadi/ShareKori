import { useCallback, useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Search } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import {
  deleteResourceApi,
  downloadResourceApi,
  searchResourcesApi,
  unlockResourceApi,
} from '../api/resourceApi';
import ResourceCard from '../components/ResourceCard';
import { useAuth } from '../context/AuthContext';

export default function ExploreResourcesPage() {
  const { user, isAdmin, refreshUser } = useAuth();
  const [queryInput, setQueryInput] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [subject, setSubject] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ items: [], totalPages: 0, totalElements: 0, last: true });
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQuery(queryInput);
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [queryInput]);

  const loadResources = useCallback(async () => {
    setLoading(true);
    try {
      const res = await searchResourcesApi({
        q: debouncedQuery,
        subject,
        page,
        size: 9,
      });
      setData(res);
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to load resources') });
    } finally {
      setLoading(false);
    }
  }, [debouncedQuery, subject, page]);

  useEffect(() => {
    loadResources();
  }, [loadResources]);

  const handleUnlockAndDownload = async (resource) => {
    const ok = window.confirm(
      `Unlock "${resource.title}" for ${resource.pointCost} points? You will be able to re-download it for free anytime.`
    );
    if (!ok) return;

    setBusyId(resource.id);
    setFeedback({ type: '', message: '' });
    try {
      await unlockResourceApi(resource.id);
      await refreshUser();
      await downloadResourceApi(resource.id, resource.fileName);
      setData((prev) => ({
        ...prev,
        items: prev.items.map((item) =>
          item.id === resource.id
            ? { ...item, unlockedByCurrentUser: true, downloadCount: item.downloadCount + 1 }
            : item
        ),
      }));
      setFeedback({ type: 'success', message: `Unlocked "${resource.title}"!` });
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to unlock resource') });
    } finally {
      setBusyId(null);
    }
  };

  const handleDownload = async (resource) => {
    setBusyId(resource.id);
    setFeedback({ type: '', message: '' });
    try {
      await downloadResourceApi(resource.id, resource.fileName);
      setData((prev) => ({
        ...prev,
        items: prev.items.map((item) =>
          item.id === resource.id ? { ...item, downloadCount: item.downloadCount + 1 } : item
        ),
      }));
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Download failed') });
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (resource) => {
    if (!window.confirm(`Delete "${resource.title}" permanently?`)) return;
    setBusyId(resource.id);
    try {
      await deleteResourceApi(resource.id);
      setFeedback({ type: 'success', message: `Deleted "${resource.title}".` });
      loadResources();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Delete failed') });
    } finally {
      setBusyId(null);
    }
  };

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
          <span className="text-xs font-medium text-slate-500">
            {data.totalElements} resources available
          </span>
        </div>

        <div className="mt-4 grid gap-3 sm:grid-cols-3">
          <div className="relative sm:col-span-2">
            <Search className="pointer-events-none absolute top-2.5 left-3.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={queryInput}
              onChange={(e) => setQueryInput(e.target.value)}
              placeholder="Search by title, topic, or tag..."
              className="w-full rounded-xl border border-slate-300 py-2 pr-3.5 pl-10 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
            />
          </div>
          <input
            type="text"
            value={subject}
            onChange={(e) => {
              setSubject(e.target.value);
              setPage(0);
            }}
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

      {loading ? (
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
              resource={resource}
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

      {data.totalPages > 1 && (
        <div className="flex items-center justify-center gap-3 pt-2">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <ChevronLeft className="h-4 w-4" /> Prev
          </button>
          <span className="text-xs font-medium text-slate-600">
            Page {page + 1} of {data.totalPages}
          </span>
          <button
            type="button"
            disabled={data.last}
            onClick={() => setPage((p) => p + 1)}
            className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            Next <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      )}
    </div>
  );
}
