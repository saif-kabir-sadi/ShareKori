import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Coins, Plus, Sparkles, XCircle } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import {
  closeNoteRequestApi,
  createNoteRequestApi,
  listNoteRequestsApi,
} from '../api/socialApi';
import FulfillRequestModal from '../components/FulfillRequestModal';
import ListPagination from '../components/ListPagination';
import { useAuth } from '../context/AuthContext';
import usePagedQuery from '../hooks/usePagedQuery';

export default function NoteRequestsPage() {
  const { user, refreshUser } = useAuth();
  const { query, setQuery, data, error, refresh: loadRequests } = usePagedQuery(
    listNoteRequestsApi, { status: 'OPEN', page: 0, size: 20 }, 'Failed to load note requests',
  );
  const statusFilter = query.status;
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState({ title: '', subject: '', description: '', bountyPoints: 15 });
  const [submitting, setSubmitting] = useState(false);
  const [fulfillingRequest, setFulfillingRequest] = useState(null);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const handleCreate = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setFeedback({ type: '', message: '' });
    try {
      await createNoteRequestApi(form);
      setForm({ title: '', subject: '', description: '', bountyPoints: 15 });
      setShowForm(false);
      setFeedback({ type: 'success', message: 'Note request posted to the community feed!' });
      setQuery((current) => ({ ...current, page: 0 }));
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to create request') });
    } finally {
      setSubmitting(false);
    }
  };

  const handleClose = async (id) => {
    try {
      await closeNoteRequestApi(id);
      setFeedback({ type: 'success', message: 'Note request closed.' });
      loadRequests();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to close request') });
    }
  };

  const handleFulfilled = async (fulfilled) => {
    await refreshUser();
    setFeedback({
      type: 'success',
      message: `Fulfilled "${fulfilled.title}"! Bonus points added.`,
    });
    loadRequests();
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-xs sm:flex-row sm:items-center">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Note Requests</h1>
          <p className="text-sm text-slate-500">
            Request notes you need or fulfill others&apos; requests for bonus points.
          </p>
        </div>

        <button
          type="button"
          onClick={() => setShowForm((v) => !v)}
          className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
        >
          <Plus className="h-4 w-4" /> {showForm ? 'Cancel' : 'Post Request'}
        </button>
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

      {showForm && (
        <form
          onSubmit={handleCreate}
          className="space-y-4 rounded-2xl border border-indigo-200 bg-white p-6 shadow-xs"
        >
          <h2 className="text-base font-bold text-slate-900">Request Specific Notes</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Title *</label>
              <input
                type="text"
                required
                minLength={3}
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g. Need DBMS Normalization 3NF/BCNF notes"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Subject *</label>
              <input
                type="text"
                required
                value={form.subject}
                onChange={(e) => setForm({ ...form, subject: e.target.value })}
                placeholder="e.g. DBMS"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Details</label>
              <input
                type="text"
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                placeholder="Any specific chapter, professor, or exam focus..."
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">
                Bounty Points (0-100)
              </label>
              <input
                type="number"
                min={0}
                max={100}
                value={form.bountyPoints}
                onChange={(e) => setForm({ ...form, bountyPoints: Number(e.target.value) || 0 })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="rounded-xl bg-indigo-600 px-5 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
          >
            {submitting ? 'Posting...' : 'Publish Note Request'}
          </button>
        </form>
      )}

      <div className="flex gap-2">
        {['OPEN', 'FULFILLED', ''].map((st) => (
          <button
            key={st || 'ALL'}
            type="button"
            onClick={() => setQuery({ ...query, status: st, page: 0 })}
            className={`rounded-xl px-3.5 py-1.5 text-xs font-semibold transition ${
              statusFilter === st
                ? 'bg-indigo-600 text-white'
                : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            {st || 'All Requests'}
          </button>
        ))}
      </div>

      {error ? (
        <div role="alert" className="flex justify-between gap-3 rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {error}
          <button type="button" onClick={loadRequests} className="font-semibold underline">Retry</button>
        </div>
      ) : !data ? (
        <div className="flex justify-center py-12">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
        </div>
      ) : data.items.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
          No note requests found for this filter.
        </div>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {data.items.map((nr) => {
            const isOwn = nr.requesterId === user?.id;
            return (
              <div
                key={nr.id}
                className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs"
              >
                <div>
                  <div className="mb-2 flex items-center justify-between gap-2">
                    <span className="rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
                      {nr.subject}
                    </span>
                    <div className="flex items-center gap-2">
                      {nr.bountyPoints > 0 && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
                          <Coins className="h-3 w-3" /> +{nr.bountyPoints} pts
                        </span>
                      )}
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          nr.status === 'OPEN'
                            ? 'bg-emerald-50 text-emerald-700'
                            : nr.status === 'FULFILLED'
                              ? 'bg-indigo-50 text-indigo-700'
                              : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {nr.status}
                      </span>
                    </div>
                  </div>

                  <h3 className="text-base font-bold text-slate-900">{nr.title}</h3>
                  <p className="mt-0.5 text-xs text-slate-500">
                    by{' '}
                    <Link
                      to={`/users/${nr.requesterId}`}
                      className="font-medium text-indigo-600 hover:underline"
                    >
                      @{nr.requesterUsername}
                    </Link>
                    {' · '}
                    {new Date(nr.createdAt).toLocaleDateString()}
                  </p>
                  {nr.description && (
                    <p className="mt-2 text-sm text-slate-600">{nr.description}</p>
                  )}
                </div>

                <div className="mt-4 border-t border-slate-100 pt-3">
                  {nr.status === 'FULFILLED' && (
                    <p className="inline-flex items-center gap-1.5 text-xs font-medium text-emerald-700">
                      <CheckCircle2 className="h-4 w-4" />
                      Fulfilled by @{nr.fulfilledByUsername}: &ldquo;{nr.fulfilledResourceTitle}&rdquo;
                    </p>
                  )}

                  {nr.status === 'OPEN' && !isOwn && (
                    <button
                      type="button"
                      onClick={() => setFulfillingRequest(nr)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
                    >
                      <Sparkles className="h-3.5 w-3.5" /> Fulfill &amp; Earn Points
                    </button>
                  )}

                  {nr.status === 'OPEN' && isOwn && (
                    <button
                      type="button"
                      onClick={() => handleClose(nr.id)}
                      className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-50"
                    >
                      <XCircle className="h-3.5 w-3.5" /> Close Request
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {data && <ListPagination data={data} label="requests" onPageChange={(page) => setQuery({ ...query, page })} />}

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
