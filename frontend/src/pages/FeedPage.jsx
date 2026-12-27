import { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Coins,
  FileQuestion,
  Sparkles,
  UploadCloud,
} from 'lucide-react';
import { fetchFeedApi } from '../api/socialApi';
import FulfillRequestModal from '../components/FulfillRequestModal';
import ListPagination from '../components/ListPagination';
import ReportModal from '../components/ReportModal';
import ResourceCard from '../components/ResourceCard';
import { useAuth } from '../context/AuthContext';
import usePagedQuery from '../hooks/usePagedQuery';
import useResourceActions from '../hooks/useResourceActions';

export default function FeedPage() {
  const { user, isAdmin, refreshUser } = useAuth();
  const { query, setQuery, data, error, refresh: loadFeed } = usePagedQuery(
    fetchFeedApi, { scope: 'all', page: 0, size: 10 }, 'Failed to load feed',
  );
  const { scope } = query;
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [reportingResource, setReportingResource] = useState(null);
  const [fulfillingRequest, setFulfillingRequest] = useState(null);

  const { busyId, withAccess, handleUnlockAndDownload, handleDownload, handleDelete } = useResourceActions(loadFeed, setFeedback);

  const handleFulfilled = async (fulfilled) => {
    await refreshUser();
    setFeedback({
      type: 'success',
      message: `Fulfilled "${fulfilled.title}"! Upload + bounty points added to your balance.`,
    });
    loadFeed();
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
              onClick={() => setQuery({ ...query, scope: 'all', page: 0 })}
              className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition ${
                scope === 'all' ? 'bg-white text-indigo-600 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              All Activity
            </button>
            <button
              type="button"
              onClick={() => setQuery({ ...query, scope: 'connections', page: 0 })}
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

      {error ? (
        <div role="alert" className="flex justify-between gap-3 rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {error}
          <button type="button" onClick={loadFeed} className="font-semibold underline">Retry</button>
        </div>
      ) : !data ? (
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
                  resource={withAccess(item.resource)}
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

      {data && <ListPagination data={data} label="posts" onPageChange={(page) => setQuery({ ...query, page })} />}

      {reportingResource && (
        <ReportModal
          key={reportingResource.id}
          resource={reportingResource}
          onClose={() => setReportingResource(null)}
          onReported={(msg) => setFeedback({ type: 'success', message: msg })}
        />
      )}

      {fulfillingRequest && (
        <FulfillRequestModal
          key={fulfillingRequest.id}
          noteRequest={fulfillingRequest}
          onClose={() => setFulfillingRequest(null)}
          onFulfilled={handleFulfilled}
        />
      )}
    </div>
  );
}
