import { useEffect, useRef, useState } from 'react';
import { fetchAdminUsersApi, updateAdminUserStatusApi, warnAdminUserApi } from '../api/adminApi';
import { getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import useAdminPage from '../hooks/useAdminPage';
import AdminListPagination from './AdminListPagination';

const actionClass = 'rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50';
const statusClass = {
  ACTIVE: 'bg-emerald-50 text-emerald-800',
  WARNED: 'bg-amber-50 text-amber-800',
  SUSPENDED: 'bg-orange-50 text-orange-800',
  BANNED: 'bg-rose-50 text-rose-800',
};

function WarnUserDialog({ account, onClose, onSaved }) {
  const dialog = useRef(null);
  const [reason, setReason] = useState('');
  const [severity, setSeverity] = useState('MEDIUM');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
  }, []);

  const submit = async (event) => {
    event.preventDefault();
    if (saving) return;
    setError('');
    setSaving(true);
    try {
      await warnAdminUserApi(account.id, reason.trim(), severity);
      onSaved();
    } catch (error) {
      setError(getApiErrorMessage(error, 'Could not warn user'));
      setSaving(false);
    }
  };

  return (
    <dialog
      ref={dialog}
      aria-labelledby="warn-user-heading"
      onCancel={(event) => {
        event.preventDefault();
        if (!saving) onClose();
      }}
      className="m-auto w-[calc(100%-2rem)] max-w-md rounded-2xl bg-white p-5 shadow-xl backdrop:bg-slate-900/50 sm:p-6"
    >
      <h3 id="warn-user-heading" className="break-words text-lg font-semibold text-slate-900">Warn @{account.username}</h3>
      <form onSubmit={submit} className="mt-4 space-y-4">
        <label className="block text-sm font-medium text-slate-700">
          Reason
          <textarea
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            rows={4}
            maxLength={500}
            required
            className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        </label>
        <label className="block text-sm font-medium text-slate-700">
          Severity
          <select value={severity} onChange={(event) => setSeverity(event.target.value)} className="mt-1 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>
        </label>
        {error && <p role="alert" className="text-sm text-rose-800">{error}</p>}
        <div className="flex justify-end gap-2">
          <button type="button" onClick={onClose} disabled={saving} className={actionClass}>Cancel</button>
          <button type="submit" disabled={saving || reason.trim().length < 5} className="rounded-lg bg-amber-700 px-3 py-2 text-sm font-semibold text-white hover:bg-amber-800 disabled:opacity-50">
            {saving ? 'Sending…' : 'Send warning'}
          </button>
        </div>
      </form>
    </dialog>
  );
}

export default function AdminUsersPanel({ onDashboardChange }) {
  const { user } = useAuth();
  const { query, setQuery, data, error, refresh } = useAdminPage(
    fetchAdminUsersApi, { q: '', page: 0 }, 'Could not load users',
  );
  const [search, setSearch] = useState('');
  const [busyId, setBusyId] = useState(null);
  const [warningTarget, setWarningTarget] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const updateStatus = async (account, status) => {
    setBusyId(account.id);
    setFeedback(null);
    try {
      await updateAdminUserStatusApi(account.id, status);
      setFeedback({ message: `@${account.username} is now ${status.toLowerCase()}.` });
      refresh();
    } catch (error) {
      setFeedback({ error: true, message: getApiErrorMessage(error, 'Could not update account') });
    } finally {
      setBusyId(null);
    }
  };

  return (
    <section aria-labelledby="admin-users-heading" className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <div className="space-y-3 border-b border-slate-100 px-5 py-4">
        <h2 id="admin-users-heading" className="text-base font-semibold text-slate-900">User Management</h2>
        <form
          role="search"
          aria-label="Find users"
          onSubmit={(event) => {
            event.preventDefault();
            setQuery({ q: search.trim(), page: 0 });
          }}
          className="flex flex-wrap items-center gap-2"
        >
          <input type="search" aria-label="Search users" placeholder="Name, username or email" value={search} onChange={(event) => setSearch(event.target.value)} className="min-w-0 max-w-sm flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          <button type="submit" className={actionClass}>Search</button>
        </form>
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
        <p role="status" className="px-5 py-6 text-sm text-slate-600">Loading users…</p>
      ) : data.items.length === 0 ? (
        <p className="px-5 py-6 text-sm text-slate-600">No users found.</p>
      ) : (
        <>
          <ul className="divide-y divide-slate-100">
            {data.items.map((account) => {
              const restricted = account.status === 'SUSPENDED' || account.status === 'BANNED';
              const isSelf = account.id === user.id;
              const disabled = busyId !== null;

              return (
                <li key={account.id} className="space-y-3 px-5 py-4">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div className="min-w-0">
                      <h3 className="break-words text-sm font-semibold text-slate-900">{account.fullName}</h3>
                      <p className="break-words text-xs text-slate-600">@{account.username} · {account.email}</p>
                    </div>
                    <div className="flex flex-wrap items-center gap-1.5 text-xs font-semibold">
                      {account.role === 'ADMIN' && <span className="rounded-full bg-indigo-50 px-2 py-1 text-indigo-800">Admin</span>}
                      <span className={`rounded-full px-2 py-1 capitalize ${statusClass[account.status]}`}>{account.status.toLowerCase()}</span>
                    </div>
                  </div>
                  <dl className="flex flex-wrap gap-x-5 gap-y-1 text-xs text-slate-600">
                    <div className="flex gap-1"><dt>Points</dt><dd className="font-semibold text-slate-900">{account.points}</dd></div>
                    <div className="flex gap-1"><dt>Warnings</dt><dd className="font-semibold text-slate-900">{account.warningCount}</dd></div>
                  </dl>
                  {!isSelf && (
                    <div className="flex flex-wrap items-center gap-2">
                      <button type="button" className={actionClass} disabled={disabled} onClick={() => setWarningTarget(account)}>Warn</button>
                      {restricted ? (
                        <button type="button" className={actionClass} disabled={disabled} onClick={() => updateStatus(account, 'ACTIVE')}>Reactivate</button>
                      ) : (
                        <button type="button" className={actionClass} disabled={disabled} onClick={() => updateStatus(account, 'SUSPENDED')}>Suspend</button>
                      )}
                      {account.status !== 'BANNED' && (
                        <button type="button" className={actionClass} disabled={disabled} onClick={() => updateStatus(account, 'BANNED')}>Ban</button>
                      )}
                      {busyId === account.id && <span role="status" className="text-xs text-slate-600">Saving…</span>}
                    </div>
                  )}
                </li>
              );
            })}
          </ul>
          <AdminListPagination data={data} label="users" onPageChange={(page) => setQuery({ ...query, page })} />
        </>
      )}
      {warningTarget && (
        <WarnUserDialog
          account={warningTarget}
          onClose={() => setWarningTarget(null)}
          onSaved={() => {
            setFeedback({ message: `Warning sent to @${warningTarget.username}.` });
            setWarningTarget(null);
            refresh();
            onDashboardChange();
          }}
        />
      )}
    </section>
  );
}
