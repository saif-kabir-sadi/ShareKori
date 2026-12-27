import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, Search, UserCheck, UserMinus, UserPlus, X } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import {
  acceptConnectionApi,
  discoverUsersApi,
  fetchMyConnectionsApi,
  fetchPendingConnectionsApi,
  rejectConnectionApi,
  removeConnectionApi,
  sendConnectionRequestApi,
} from '../api/socialApi';
import { useAuth } from '../context/AuthContext';
import ListPagination from '../components/ListPagination';
import usePagedQuery from '../hooks/usePagedQuery';

export default function ConnectionsPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState('connections');
  const [connections, setConnections] = useState([]);
  const [pending, setPending] = useState([]);
  const { query, setQuery, data: discovery, error: discoverError, refresh: refreshDiscovery } = usePagedQuery(
    discoverUsersApi, { q: '', page: 0, size: 24 }, 'Failed to discover users', 250,
  );
  const [connectionsVersion, setConnectionsVersion] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyKey, setBusyKey] = useState('');
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  useEffect(() => {
    const controller = new AbortController();
    Promise.all([fetchMyConnectionsApi(controller.signal), fetchPendingConnectionsApi(controller.signal)])
      .then(([connList, pendingList]) => {
        if (controller.signal.aborted) return;
        setConnections(connList);
        setPending(pendingList);
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Failed to load connections') });
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [connectionsVersion]);

  const refreshLists = () => {
    setConnectionsVersion((previous) => previous + 1);
    refreshDiscovery();
  };

  const handleSendRequest = async (targetUserId) => {
    setBusyKey(`send-${targetUserId}`);
    setFeedback({ type: '', message: '' });
    try {
      await sendConnectionRequestApi(targetUserId);
      setFeedback({ type: 'success', message: 'Connection request sent!' });
      refreshLists();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not send request') });
    } finally {
      setBusyKey('');
    }
  };

  const handleAccept = async (connectionId) => {
    setBusyKey(`acc-${connectionId}`);
    try {
      await acceptConnectionApi(connectionId);
      setFeedback({ type: 'success', message: 'Connection accepted!' });
      refreshLists();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not accept request') });
    } finally {
      setBusyKey('');
    }
  };

  const handleReject = async (connectionId) => {
    setBusyKey(`rej-${connectionId}`);
    try {
      await rejectConnectionApi(connectionId);
      setFeedback({ type: 'success', message: 'Connection request rejected.' });
      refreshLists();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not reject request') });
    } finally {
      setBusyKey('');
    }
  };

  const handleRemove = async (connectionId) => {
    if (!window.confirm('Remove this connection?')) return;
    setBusyKey(`rem-${connectionId}`);
    try {
      await removeConnectionApi(connectionId);
      setFeedback({ type: 'success', message: 'Connection removed.' });
      refreshLists();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not remove connection') });
    } finally {
      setBusyKey('');
    }
  };

  return (
    <div className="space-y-5">
      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
        <h1 className="text-xl font-bold text-slate-900">Connections</h1>
        <p className="mt-1 text-sm text-slate-500">
          Connect with classmates and peers to follow their shared notes in your feed.
        </p>

        <div className="mt-4 flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => setTab('connections')}
            className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
              tab === 'connections'
                ? 'bg-indigo-600 text-white'
                : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
            }`}
          >
            My Connections ({connections.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('pending')}
            className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
              tab === 'pending'
                ? 'bg-indigo-600 text-white'
                : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
            }`}
          >
            Pending Requests ({pending.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('discover')}
            className={`rounded-xl px-4 py-2 text-xs font-semibold transition ${
              tab === 'discover'
                ? 'bg-indigo-600 text-white'
                : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
            }`}
          >
            Discover People
          </button>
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

      {tab === 'discover' && (
        <div className="relative">
          <Search className="pointer-events-none absolute top-2.5 left-3.5 h-4 w-4 text-slate-400" />
          <input
            type="text"
            value={query.q}
            aria-label="Search people"
            onChange={(e) => setQuery({ ...query, q: e.target.value, page: 0 })}
            placeholder="Search people by name or username..."
            className="w-full rounded-xl border border-slate-300 bg-white py-2 pr-3.5 pl-10 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
          />
        </div>
      )}

      {tab === 'discover' && discoverError && (
        <div role="alert" className="flex justify-between gap-3 rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {discoverError}
          <button type="button" onClick={refreshDiscovery} className="font-semibold underline">Retry</button>
        </div>
      )}

      {(tab === 'discover' ? !discovery && !discoverError : loading) ? (
        <div className="flex justify-center py-12">
          <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
        </div>
      ) : (
        <>
          {tab === 'connections' && (
            <div className="grid gap-3 sm:grid-cols-2">
              {connections.length === 0 ? (
                <div className="col-span-full rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">
                  No connections yet. Switch to &ldquo;Discover People&rdquo; to add peers!
                </div>
              ) : (
                connections.map((conn) => {
                  const isRequester = conn.requesterId === user?.id;
                  const peerId = isRequester ? conn.addresseeId : conn.requesterId;
                  const peerUsername = isRequester ? conn.addresseeUsername : conn.requesterUsername;
                  const peerFullName = isRequester ? conn.addresseeFullName : conn.requesterFullName;

                  return (
                    <div
                      key={conn.id}
                      className="flex items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
                    >
                      <div>
                        <Link
                          to={`/users/${peerId}`}
                          className="text-sm font-bold text-slate-900 hover:text-indigo-600"
                        >
                          {peerFullName}
                        </Link>
                        <p className="text-xs text-slate-500">@{peerUsername}</p>
                      </div>
                      <button
                        type="button"
                        disabled={busyKey === `rem-${conn.id}`}
                        onClick={() => handleRemove(conn.id)}
                        className="inline-flex items-center gap-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-600 hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600"
                      >
                        <UserMinus className="h-3.5 w-3.5" /> Remove
                      </button>
                    </div>
                  );
                })
              )}
            </div>
          )}

          {tab === 'pending' && (
            <div className="space-y-3">
              {pending.length === 0 ? (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">
                  No pending incoming connection requests.
                </div>
              ) : (
                pending.map((conn) => (
                  <div
                    key={conn.id}
                    className="flex items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
                  >
                    <div>
                      <Link
                        to={`/users/${conn.requesterId}`}
                        className="text-sm font-bold text-slate-900 hover:text-indigo-600"
                      >
                        {conn.requesterFullName}
                      </Link>
                      <p className="text-xs text-slate-500">@{conn.requesterUsername}</p>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        disabled={busyKey === `acc-${conn.id}`}
                        onClick={() => handleAccept(conn.id)}
                        className="inline-flex items-center gap-1 rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
                      >
                        <Check className="h-3.5 w-3.5" /> Accept
                      </button>
                      <button
                        type="button"
                        disabled={busyKey === `rej-${conn.id}`}
                        onClick={() => handleReject(conn.id)}
                        className="inline-flex items-center gap-1 rounded-xl border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-50"
                      >
                        <X className="h-3.5 w-3.5" /> Reject
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          )}

          {tab === 'discover' && discovery && (
            <div className="grid gap-3 sm:grid-cols-2">
              {discovery.items.length === 0 ? (
                <div className="col-span-full rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">
                  No users found.
                </div>
              ) : (
                discovery.items.map((person) => (
                  <div
                    key={person.id}
                    className="flex items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-xs"
                  >
                    <div className="min-w-0">
                      <Link
                        to={`/users/${person.id}`}
                        className="block truncate text-sm font-bold text-slate-900 hover:text-indigo-600"
                      >
                        {person.fullName}
                      </Link>
                      <p className="truncate text-xs text-slate-500">
                        @{person.username} · {person.points} pts
                      </p>
                      {person.bio && (
                        <p className="mt-1 truncate text-xs text-slate-600">{person.bio}</p>
                      )}
                    </div>

                    <div className="shrink-0">
                      {person.connectionStatus === 'ACCEPTED' && (
                        <span className="inline-flex items-center gap-1 rounded-xl bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700">
                          <UserCheck className="h-3.5 w-3.5" /> Connected
                        </span>
                      )}
                      {person.connectionStatus === 'PENDING_SENT' && (
                        <span className="rounded-xl bg-amber-50 px-3 py-1.5 text-xs font-semibold text-amber-800">
                          Requested
                        </span>
                      )}
                      {person.connectionStatus === 'PENDING_RECEIVED' && person.connectionId && (
                        <button
                          type="button"
                          onClick={() => handleAccept(person.connectionId)}
                          className="rounded-xl bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
                        >
                          Accept
                        </button>
                      )}
                      {person.connectionStatus === 'NONE' && (
                        <button
                          type="button"
                          disabled={busyKey === `send-${person.id}`}
                          onClick={() => handleSendRequest(person.id)}
                          className="inline-flex items-center gap-1 rounded-xl bg-indigo-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-indigo-700"
                        >
                          <UserPlus className="h-3.5 w-3.5" /> Connect
                        </button>
                      )}
                    </div>
                  </div>
                ))
              )}
            </div>
          )}
          {tab === 'discover' && discovery && (
            <ListPagination data={discovery} label="people" onPageChange={(page) => setQuery({ ...query, page })} />
          )}
        </>
      )}
    </div>
  );
}
