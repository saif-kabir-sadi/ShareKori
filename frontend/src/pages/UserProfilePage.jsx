import { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { Coins, UserCheck, UserPlus } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import {
  deleteResourceApi,
  downloadResourceApi,
  unlockResourceApi,
} from '../api/resourceApi';
import {
  acceptConnectionApi,
  fetchUserProfileApi,
  fetchUserResourcesApi,
  sendConnectionRequestApi,
} from '../api/socialApi';
import ReportModal from '../components/ReportModal';
import ResourceCard from '../components/ResourceCard';
import ListPagination from '../components/ListPagination';
import { useAuth } from '../context/AuthContext';
import usePagedQuery from '../hooks/usePagedQuery';

export default function UserProfilePage() {
  const { id } = useParams();
  return <UserProfile key={id} id={id} />;
}

function UserProfile({ id }) {
  const { user, isAdmin, refreshUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [profileError, setProfileError] = useState('');
  const [profileVersion, setProfileVersion] = useState(0);
  const loadResources = useCallback((query, signal) => fetchUserResourcesApi(id, query, signal), [id]);
  const { query, setQuery, data, error: resourcesError, refresh: refreshResources } = usePagedQuery(
    loadResources, { page: 0, size: 20 }, 'Failed to load shared resources',
  );
  const [busyId, setBusyId] = useState(null);
  const [reportingResource, setReportingResource] = useState(null);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  useEffect(() => {
    const controller = new AbortController();
    fetchUserProfileApi(id, controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) {
          setProfile(value);
          setProfileError('');
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) setProfileError(getApiErrorMessage(error, 'Failed to load profile'));
      });
    return () => controller.abort();
  }, [id, profileVersion]);

  const refreshProfile = () => setProfileVersion((previous) => previous + 1);

  const handleConnect = async () => {
    try {
      await sendConnectionRequestApi(profile.id);
      setFeedback({ type: 'success', message: 'Connection request sent!' });
      refreshProfile();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not connect') });
    }
  };

  const handleAccept = async () => {
    try {
      await acceptConnectionApi(profile.connectionId);
      setFeedback({ type: 'success', message: 'Connection accepted!' });
      refreshProfile();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Could not accept') });
    }
  };

  const handleUnlockAndDownload = async (resource) => {
    if (!window.confirm(`Unlock "${resource.title}" for ${resource.pointCost} points?`)) return;
    setBusyId(resource.id);
    try {
      await unlockResourceApi(resource.id);
      await refreshUser();
      await downloadResourceApi(resource.id, resource.fileName);
      refreshResources();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Unlock failed') });
    } finally {
      setBusyId(null);
    }
  };

  const handleDownload = async (resource) => {
    setBusyId(resource.id);
    try {
      await downloadResourceApi(resource.id, resource.fileName);
      refreshResources();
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
      refreshResources();
    } catch (err) {
      setFeedback({ type: 'error', message: getApiErrorMessage(err, 'Delete failed') });
    } finally {
      setBusyId(null);
    }
  };

  if (!profile && !profileError) {
    return (
      <div className="flex justify-center py-12">
        <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
      </div>
    );
  }

  if (!profile) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-700">
        {profileError}
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs sm:flex-row sm:items-center">
        <div>
          <h1 className="text-xl font-bold text-slate-900">{profile.fullName}</h1>
          <p className="text-sm text-slate-500">@{profile.username}</p>
          {profile.bio && <p className="mt-2 text-sm text-slate-600">{profile.bio}</p>}
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-amber-50 px-3.5 py-1.5 text-sm font-semibold text-amber-800">
            <Coins className="h-4 w-4 text-amber-600" /> {profile.points} pts
          </span>

          {profile.connectionStatus === 'ACCEPTED' && (
            <span className="inline-flex items-center gap-1 rounded-xl bg-emerald-50 px-3.5 py-2 text-xs font-semibold text-emerald-700">
              <UserCheck className="h-4 w-4" /> Connected
            </span>
          )}
          {profile.connectionStatus === 'PENDING_SENT' && (
            <span className="rounded-xl bg-amber-50 px-3.5 py-2 text-xs font-semibold text-amber-800">
              Request Sent
            </span>
          )}
          {profile.connectionStatus === 'PENDING_RECEIVED' && (
            <button
              type="button"
              onClick={handleAccept}
              className="rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white hover:bg-emerald-700"
            >
              Accept Request
            </button>
          )}
          {profile.connectionStatus === 'NONE' && (
            <button
              type="button"
              onClick={handleConnect}
              className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-700"
            >
              <UserPlus className="h-4 w-4" /> Connect
            </button>
          )}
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

      {profileError && <p role="alert" className="rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">{profileError}</p>}

      <div>
        <h2 className="mb-3 text-base font-bold text-slate-900">
          Shared Resources {data && `(${data.totalElements})`}
        </h2>
        {resourcesError ? (
          <div role="alert" className="flex justify-between gap-3 rounded-xl bg-rose-50 px-4 py-3 text-sm text-rose-800">
            {resourcesError}
            <button type="button" onClick={refreshResources} className="font-semibold underline">Retry</button>
          </div>
        ) : !data ? (
          <p role="status" className="py-4 text-sm text-slate-600">Loading shared resources…</p>
        ) : data.items.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center text-sm text-slate-500">
            This user hasn&apos;t shared any resources yet.
          </div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {data.items.map((resource) => (
              <ResourceCard
                key={resource.id}
                resource={resource}
                currentUserId={user?.id}
                isAdmin={isAdmin}
                busyId={busyId}
                onUnlockAndDownload={handleUnlockAndDownload}
                onDownload={handleDownload}
                onReport={setReportingResource}
                onDelete={handleDelete}
              />
            ))}
          </div>
        )}
        {data && <ListPagination data={data} label="resources" onPageChange={(page) => setQuery({ ...query, page })} />}
      </div>

      <ReportModal
        resource={reportingResource}
        onClose={() => setReportingResource(null)}
        onReported={(msg) => setFeedback({ type: 'success', message: msg })}
      />
    </div>
  );
}
