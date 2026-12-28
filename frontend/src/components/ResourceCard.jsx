import { Link } from 'react-router-dom';
import { Download, FileText, Flag, Lock, Trash2, Unlock } from 'lucide-react';
import { formatFileSize } from '../utils/formatFileSize';

export default function ResourceCard({
  resource,
  currentUserId,
  isAdmin,
  busyId,
  onUnlockAndDownload,
  onDownload,
  onReport,
  onDelete,
}) {
  const isOwner = resource.uploaderId === currentUserId;
  const isFree = resource.pointCost === 0;
  const canDownload = isOwner || isAdmin || isFree || resource.unlockedByCurrentUser;
  const isBusy = busyId === resource.id;
  const actionsDisabled = busyId != null;

  return (
    <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 shadow-xs transition hover:border-indigo-200 hover:shadow-sm">
      <div>
        <div className="mb-3 flex items-start justify-between gap-2">
          <span className="inline-flex rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
            {resource.subject}
          </span>
          {canDownload ? (
            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
              <Unlock className="h-3 w-3" /> {isFree ? 'Free' : isOwner ? 'Yours' : 'Unlocked'}
            </span>
          ) : (
            <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
              <Lock className="h-3 w-3" /> {resource.pointCost} pts
            </span>
          )}
        </div>

        <h3 className="text-base font-bold text-slate-900">{resource.title}</h3>
        <p className="mt-0.5 text-xs text-slate-500">
          Shared by{' '}
          <Link
            to={`/users/${resource.uploaderId}`}
            className="font-medium text-indigo-600 hover:underline"
          >
            @{resource.uploaderUsername}
          </Link>
          {' · '}
          {new Date(resource.createdAt).toLocaleDateString()}
        </p>

        {resource.description && (
          <p className="mt-2.5 line-clamp-2 text-sm text-slate-600">{resource.description}</p>
        )}

        {resource.tags && (
          <div className="mt-3 flex flex-wrap gap-1.5">
            {resource.tags
              .split(',')
              .map((t) => t.trim())
              .filter(Boolean)
              .slice(0, 4)
              .map((tag) => (
                <span
                  key={tag}
                  className="rounded-md bg-slate-100 px-2 py-0.5 text-xs text-slate-600"
                >
                  #{tag}
                </span>
              ))}
          </div>
        )}
      </div>

      <div className="mt-4 border-t border-slate-100 pt-3.5">
        <div className="mb-3 flex items-center justify-between text-xs text-slate-500">
          <span className="flex min-w-0 items-center gap-1.5 truncate">
            <FileText className="h-3.5 w-3.5 shrink-0 text-slate-400" />
            <span className="truncate">{resource.fileName}</span>
          </span>
          <span className="ml-2 shrink-0">
            {formatFileSize(resource.fileSize)} · {resource.downloadCount} dl
          </span>
        </div>

        <div className="flex items-center gap-2">
          {canDownload ? (
            <button
              type="button"
              disabled={actionsDisabled}
              onClick={() => onDownload(resource)}
              className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-indigo-600 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-indigo-700 disabled:opacity-60"
            >
              <Download className="h-3.5 w-3.5" />
              {isBusy ? 'Downloading...' : 'Download'}
            </button>
          ) : (
            <button
              type="button"
              disabled={actionsDisabled}
              onClick={() => onUnlockAndDownload(resource)}
              className="inline-flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-amber-600 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-amber-700 disabled:opacity-60"
            >
              <Unlock className="h-3.5 w-3.5" />
              {isBusy ? 'Unlocking...' : `Unlock (${resource.pointCost} pts)`}
            </button>
          )}

          {!isOwner && onReport && (
            <button
              type="button"
              onClick={() => onReport(resource)}
              title="Report inappropriate content"
              className="rounded-xl border border-slate-200 p-2 text-slate-500 transition hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600"
            >
              <Flag className="h-3.5 w-3.5" />
            </button>
          )}

          {(isOwner || isAdmin) && onDelete && (
            <button
              type="button"
              disabled={actionsDisabled}
              onClick={() => onDelete(resource)}
              title="Delete resource"
              className="rounded-xl border border-slate-200 p-2 text-slate-500 transition hover:border-rose-200 hover:bg-rose-50 hover:text-rose-600"
            >
              <Trash2 className="h-3.5 w-3.5" />
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
