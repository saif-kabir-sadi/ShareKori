import { useEffect, useState } from 'react';
import { Download, Files, Flag, ShieldAlert, Users } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { fetchAdminDashboardApi } from '../api/adminApi';
import { getApiErrorMessage } from '../api/client';
import AdminReportsQueue from '../components/AdminReportsQueue';
import AdminResourcesPanel from '../components/AdminResourcesPanel';
import AdminUsersPanel from '../components/AdminUsersPanel';

const numberFormat = new Intl.NumberFormat();
const activityDateFormat = new Intl.DateTimeFormat(undefined, {
  dateStyle: 'medium',
  timeStyle: 'short',
});

const metrics = [
  { key: 'totalUsers', label: 'Total Users', icon: Users, accent: 'bg-indigo-50 text-indigo-700' },
  { key: 'totalResources', label: 'Total Resources', icon: Files, accent: 'bg-violet-50 text-violet-700' },
  { key: 'pendingReports', label: 'Pending Reports', icon: Flag, accent: 'bg-amber-50 text-amber-800' },
  { key: 'totalDownloads', label: 'Total Downloads', icon: Download, accent: 'bg-emerald-50 text-emerald-700' },
];

const sections = [
  { id: 'overview', label: 'Overview', to: '/admin' },
  { id: 'users', label: 'Users', to: '/admin?tab=users' },
  { id: 'resources', label: 'Resources', to: '/admin?tab=resources' },
];

function RecentActivity({ items }) {
  return (
    <section aria-labelledby="admin-activity-heading" className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
      <h2 id="admin-activity-heading" className="px-5 py-4 text-base font-semibold text-slate-900">
        Recent Activity
      </h2>
      {items.length === 0 ? (
        <p className="border-t border-slate-100 px-5 py-6 text-sm text-slate-600">
          No reports or warnings yet.
        </p>
      ) : (
        <ul className="divide-y divide-slate-100 border-t border-slate-100">
          {items.map(({ id, type, actorUsername, target, createdAt }) => {
            const isReport = type === 'RESOURCE_REPORTED';
            const Icon = isReport ? Flag : ShieldAlert;

            return (
              <li key={`${type}-${id}`} className="flex items-start gap-3 px-5 py-3.5">
                <div aria-hidden="true" className={`shrink-0 rounded-lg p-2 ${isReport ? 'bg-amber-50 text-amber-800' : 'bg-rose-50 text-rose-700'}`}>
                  <Icon className="h-4 w-4" />
                </div>
                <div className="min-w-0 flex-1 sm:flex sm:items-baseline sm:justify-between sm:gap-4">
                  <p className="break-words text-sm text-slate-700">
                    <span className="font-semibold text-slate-900">@{actorUsername}</span>
                    {isReport ? ' reported ' : ' warned '}
                    <span className="font-medium text-slate-900">{isReport ? target : `@${target}`}</span>
                  </p>
                  <time dateTime={createdAt} className="mt-1 block shrink-0 text-xs text-slate-600 sm:mt-0">
                    {activityDateFormat.format(new Date(createdAt))}
                  </time>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}

export default function AdminDashboardPage() {
  const [searchParams] = useSearchParams();
  const section = sections.find(({ id }) => id === searchParams.get('tab'))?.id ?? 'overview';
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

  const refreshDashboard = () => {
    setError('');
    setAttempt((previous) => previous + 1);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Admin Dashboard</h1>

      <nav aria-label="Admin sections" className="flex flex-wrap gap-1 rounded-xl border border-slate-200 bg-white p-1.5">
        {sections.map(({ id, label, to }) => (
          <Link
            key={id}
            to={to}
            aria-current={section === id ? 'page' : undefined}
            className={`rounded-lg px-3.5 py-2 text-sm font-semibold ${
              section === id ? 'bg-indigo-50 text-indigo-800' : 'text-slate-600 hover:bg-slate-50'
            }`}
          >
            {label}
          </Link>
        ))}
      </nav>

      {section === 'users' && <AdminUsersPanel onDashboardChange={refreshDashboard} />}
      {section === 'resources' && <AdminResourcesPanel onDashboardChange={refreshDashboard} />}
      {section === 'overview' && (error ? (
        <div role="alert" className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
          <p>{error}</p>
          <button
            type="button"
            onClick={refreshDashboard}
            className="rounded-lg bg-white px-3 py-1.5 font-semibold ring-1 ring-rose-200 hover:bg-rose-100"
          >
            Retry
          </button>
        </div>
      ) : dashboard ? (
        <>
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
          <RecentActivity items={dashboard.recentActivity ?? []} />
        </>
      ) : (
        <p role="status" className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-600">
          Loading dashboard…
        </p>
      ))}
      {section === 'overview' && <AdminReportsQueue onDashboardChange={refreshDashboard} />}
    </div>
  );
}
