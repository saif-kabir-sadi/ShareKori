import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ChevronLeft,
  ChevronRight,
  Coins,
  FileQuestion,
  Sparkles,
  UploadCloud,
} from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import {
  deleteResourceApi,
  downloadResourceApi,
  unlockResourceApi,
} from '../api/resourceApi';
import { fetchFeedApi } from '../api/socialApi';
import FulfillRequestModal from '../components/FulfillRequestModal';
import ReportModal from '../components/ReportModal';
import ResourceCard from '../components/ResourceCard';
import { useAuth } from '../context/AuthContext';

export default function FeedPage() {
  const { user, isAdmin, refreshUser } = useAuth();
  const [scope, setScope] = useState('all');
  const [page, setPage] = useState(0);
  const [data, setData] = useState({ items: [], totalPages: 0, totalElements: 0, last: true });
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [reportingResource, setReportingResource] = useState(null);
  const [fulfillingRequest, setFulfillingRequest] = useState(null);

  const loadFeed = useCallback(async () => {
    setLoading(true);
    try {
      const res = await fetchFeedApi({ scope, page, size: 10 });
      setData(res);
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to load feed') });
    } finally {
      setLoading(false);
    }
  }, [scope, page]);

  useEffect(() => {
    loadFeed();
  }, [loadFeed]);

  const handleUnlockAndDownload = async (resource) => {
    if (!window.confirm(`Unlock "${resource.title}" for ${resource.pointCost} points?`)) return;
    setBusyId(resource.id);
    setFeedback({ type: '', message: '' });
    try {
      await unlockResourceApi(resource.id);
      await refreshUser();
      await downloadResourceApi(resource.id, resource.fileName);
      await loadFeed();
      setFeedback({ type: 'success', message: `Unlocked "${resource.title}"!` });
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to unlock resource') });
    } finally {
      setBusyId(null);
    }
  };

  const handleDownload = async (resource) => {
    setBusyId(resource.id);
    try {
      await downloadResourceApi(resource.id, resource.fileName);
      await loadFeed();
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
      await loadFeed();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Delete failed') });
    } finally {
      setBusyId(null);
    }
  };

  const handleFulfilled = async (fulfilled) => {
    await refreshUser();
    setFeedback({
      type: 'success',
      message: `Fulfilled "${fulfilled.title}"! Upload + bounty points added to your balance.`,
    });
    await loadFeed();
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs sm:flex-row sm:items-center">
        <div>
          <h1 className="text-xl font-bold text-slate-900">News Feed</h1>
          <p className="text-sm text-slate-500">
            Latest shared notes and open note requests from the community.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="inline-flex rounded-xl bg-slate-100 p-1">
            <button
              type="button"
              onClick={() => {
                setScope('all');
                setPage(0);
              }}
              className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition ${
                scope === 'all' ? 'bg-white text-indigo-600 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              All Activity
            </button>
            <button
              type="button"
              onClick={() => {
                setScope('connections');
                setPage(0);
              }}
              className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition ${
                scope === 'connections'
                  ? 'bg-white text-indigo-600 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              My Connections
            </button>
          </div>

          <Link
            to="/share"
            className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
          >
            <UploadCloud className="h-4 w-4" /> Share Note
          </Link>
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
          {scope === 'connections'
            ? 'No activity from your connections yet. Connect with peers or switch to All Activity!'
            : 'No posts yet. Be the first to share a note or post a request!'}
        </div>
      ) : (
        <div className="space-y-4">
          {data.items.map((item) => {
            if (item.itemType === 'RESOURCE' && item.resource) {
              return (
                <ResourceCard
                  key={`res-${item.resource.id}`}
                  resource={item.resource}
                  currentUserId={user?.id}
                  isAdmin={isAdmin}
                  busyId={busyId}
                  onUnlockAndDownload={handleUnlockAndDownload}
                  onDownload={handleDownload}
                  onReport={setReportingResource}
                  onDelete={handleDelete}
                />
              );
            }

            if (item.itemType === 'NOTE_REQUEST' && item.noteRequest) {
              const nr = item.noteRequest;
              const isOwn = nr.requesterId === user?.id;
              return (
                <div
                  key={`req-${nr.id}`}
                  className="rounded-2xl border border-indigo-200/80 bg-gradient-to-r from-indigo-50/40 to-white p-5 shadow-xs"
                >
                  <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <span className="inline-flex items-center gap-1 rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
                        <FileQuestion className="h-3.5 w-3.5" /> Note Request
                      </span>
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-700">
                        {nr.subject}
                      </span>
                    </div>
                    {nr.bountyPoints > 0 && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
                        <Coins className="h-3.5 w-3.5" /> +{nr.bountyPoints} bounty pts
                      </span>
                    )}
                  </div>

                  <h3 className="text-base font-bold text-slate-900">{nr.title}</h3>
                  <p className="mt-0.5 text-xs text-slate-500">
                    Requested by{' '}
                    <Link
                      to={`/users/${nr.requesterId}`}
                      className="font-semibold text-indigo-600 hover:underline"
                    >
                      @{nr.requesterUsername}
                    </Link>
                    {' · '}
                    {new Date(nr.createdAt).toLocaleString()}
                  </p>

                  {nr.description && (
                    <p className="mt-2 text-sm text-slate-600">{nr.description}</p>
                  )}

                  {!isOwn && nr.status === 'OPEN' && (
                    <div className="mt-4">
                      <button
                        type="button"
                        onClick={() => setFulfillingRequest(nr)}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
                      >
                        <Sparkles className="h-3.5 w-3.5" /> Fulfill Request &amp; Earn Points
                      </button>
                    </div>
                  )}
                </div>
              );
            }

            return null;
          })}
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

      <ReportModal
        resource={reportingResource}
        onClose={() => setReportingResource(null)}
        onReported={(msg) => setFeedback({ type: 'success', message: msg })}
      />

      <FulfillRequestModal
        noteRequest={fulfillingRequest}
        onClose={() => setFulfillingRequest(null)}
        onFulfilled={handleFulfilled}
      />
    </div>
  );
}
