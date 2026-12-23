import { useEffect, useState } from 'react';
import { Download, Files, Flag, Users } from 'lucide-react';
import { fetchAdminDashboardApi } from '../api/adminApi';
import { getApiErrorMessage } from '../api/client';

const numberFormat = new Intl.NumberFormat();

const metrics = [
  { key: 'totalUsers', label: 'Total Users', icon: Users, accent: 'bg-indigo-50 text-indigo-700' },
  { key: 'totalResources', label: 'Total Resources', icon: Files, accent: 'bg-violet-50 text-violet-700' },
  { key: 'pendingReports', label: 'Pending Reports', icon: Flag, accent: 'bg-amber-50 text-amber-800' },
  { key: 'totalDownloads', label: 'Total Downloads', icon: Download, accent: 'bg-emerald-50 text-emerald-700' },
];

export default function AdminDashboardPage() {
  const [dashboard, setDashboard] = useState(null);
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    fetchAdminDashboardApi(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setDashboard(data);
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          setError(getApiErrorMessage(err, 'Could not load the admin dashboard'));
        }
      });
    return () => controller.abort();
  }, [attempt]);

  const retry = () => {
    setError('');
    setAttempt((previous) => previous + 1);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Admin Dashboard</h1>

      {error ? (
        <div role="alert" className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
          <p>{error}</p>
          <button
            type="button"
            onClick={retry}
            className="rounded-lg bg-white px-3 py-1.5 font-semibold ring-1 ring-rose-200 hover:bg-rose-100"
          >
            Retry
          </button>
        </div>
      ) : dashboard ? (
        <dl aria-label="Platform metrics" className="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
          {metrics.map(({ key, label, icon: Icon, accent }) => (
            <div key={key} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs sm:p-5">
              <div aria-hidden="true" className={`mb-3 inline-flex rounded-xl p-2.5 ${accent}`}>
                <Icon className="h-5 w-5" />
              </div>
              <dt className="text-sm font-medium text-slate-600">{label}</dt>
              <dd className="mt-1 break-words text-2xl font-bold tabular-nums text-slate-900 sm:text-3xl">
                {numberFormat.format(dashboard[key])}
              </dd>
              {key === 'totalResources' && (
                <dd className="mt-1 text-xs text-slate-600">
                  {numberFormat.format(dashboard.activeResources)} active
                </dd>
              )}
            </div>
          ))}
        </dl>
      ) : (
        <p role="status" className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-600">
          Loading dashboard…
        </p>
      )}
    </div>
  );
}
