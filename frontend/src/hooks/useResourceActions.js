import { useState } from 'react';
import { getApiErrorMessage } from '../api/client';
import { deleteResourceApi, downloadResourceApi, unlockResourceApi } from '../api/resourceApi';
import { useAuth } from '../context/AuthContext';

export default function useResourceActions(refresh, setFeedback) {
  const { user, updatePointsBalance } = useAuth();
  const [busyId, setBusyId] = useState(null);
  const [unlockedIds, setUnlockedIds] = useState(() => new Set());

  const run = async (resource, action, failureMessage) => {
    if (busyId !== null) return;
    setBusyId(resource.id);
    setFeedback({ type: '', message: '' });
    try {
      await action();
    } catch (error) {
      setFeedback({ type: 'error', message: getApiErrorMessage(error, failureMessage) });
    } finally {
      setBusyId(null);
    }
  };

  const download = async (resource) => {
    await downloadResourceApi(resource.id, resource.fileName);
    refresh();
  };

  return {
    busyId,
    withAccess: (resource) => unlockedIds.has(resource.id)
      ? { ...resource, unlockedByCurrentUser: true }
      : resource,
    handleDownload: (resource) => run(resource, () => download(resource), 'Download failed'),
    handleUnlockAndDownload: (resource) => {
      if (!window.confirm(`Unlock "${resource.title}" for ${resource.pointCost} points? You can re-download it for free.`)) return;
      return run(resource, async () => {
        const { remainingPoints } = await unlockResourceApi(resource.id);
        setUnlockedIds((previous) => new Set(previous).add(resource.id));
        updatePointsBalance(user.id, remainingPoints);
        try {
          await download(resource);
          setFeedback({ type: 'success', message: `Unlocked "${resource.title}"!` });
        } catch {
          setFeedback({ type: 'error', message: `Unlocked "${resource.title}". Download failed. Select Download to retry.` });
        }
      }, 'Failed to unlock resource');
    },
    handleDelete: (resource) => {
      if (!window.confirm(`Delete "${resource.title}" permanently?`)) return;
      return run(resource, async () => {
        await deleteResourceApi(resource.id);
        refresh();
        setFeedback({ type: 'success', message: `Deleted "${resource.title}".` });
      }, 'Delete failed');
    },
  };
}
