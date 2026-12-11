import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  BookOpen,
  Coins,
  Compass,
  FileQuestion,
  History,
  LogOut,
  Menu,
  Share2,
  ShieldAlert,
  UploadCloud,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const navItems = [
  { to: '/', label: 'News Feed', icon: BookOpen, end: true },
  { to: '/explore', label: 'Explore Notes', icon: Compass },
  { to: '/share', label: 'Share Note', icon: UploadCloud },
  { to: '/requests', label: 'Note Requests', icon: FileQuestion },
  { to: '/connections', label: 'Connections', icon: Users },
  { to: '/points', label: 'Point History', icon: History },
];

export default function AppShell() {
  const { user, isAdmin, unacknowledgedWarnings, acknowledgeWarning, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [ackingId, setAckingId] = useState(null);
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const handleAcknowledge = async (warningId) => {
    try {
      setAckingId(warningId);
      await acknowledgeWarning(warningId);
    } finally {
      setAckingId(null);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      {/* Top Navbar */}
      <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen((v) => !v)}
              className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 lg:hidden"
              aria-label="Toggle menu"
            >
              {sidebarOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
            <NavLink to="/" className="flex items-center gap-2 font-bold text-indigo-600">
              <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-600 text-white shadow-sm">
                <Share2 className="h-5 w-5" />
              </span>
              <span className="text-lg tracking-tight text-slate-900">ShareKori</span>
            </NavLink>
          </div>

          <div className="flex items-center gap-3">
            <NavLink
              to="/points"
              className="flex items-center gap-1.5 rounded-full bg-amber-50 px-3 py-1.5 text-sm font-semibold text-amber-800 ring-1 ring-amber-200 transition hover:bg-amber-100"
            >
              <Coins className="h-4 w-4 text-amber-600" />
              <span>{user?.points ?? 0} pts</span>
            </NavLink>

            <span
              className={`hidden rounded-full px-2.5 py-1 text-xs font-semibold sm:inline-flex ${
                isAdmin
                  ? 'bg-rose-100 text-rose-700'
                  : 'bg-indigo-50 text-indigo-700'
              }`}
            >
              {user?.role}
            </span>

            <div className="hidden text-right sm:block">
              <p className="text-sm font-medium leading-none text-slate-800">{user?.fullName}</p>
              <p className="mt-0.5 text-xs text-slate-500">@{user?.username}</p>
            </div>

            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 text-sm font-medium text-slate-700 transition hover:bg-slate-100"
            >
              <LogOut className="h-4 w-4" />
              <span className="hidden sm:inline">Logout</span>
            </button>
          </div>
        </div>
      </header>

      <div className="mx-auto flex max-w-7xl gap-6 px-4 py-6 sm:px-6">
        {/* Sidebar */}
        <aside
          className={`${
            sidebarOpen ? 'fixed inset-y-0 left-0 z-40 block w-64 bg-white p-4 pt-20 shadow-xl' : 'hidden'
          } lg:static lg:block lg:w-60 lg:shrink-0 lg:bg-transparent lg:p-0 lg:shadow-none`}
        >
          <nav className="space-y-1">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.end}
                  onClick={() => setSidebarOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                      isActive
                        ? 'bg-indigo-600 text-white shadow-sm'
                        : 'text-slate-700 hover:bg-white hover:text-indigo-600'
                    }`
                  }
                >
                  <Icon className="h-4 w-4" />
                  <span>{item.label}</span>
                </NavLink>
              );
            })}

            {isAdmin && (
              <div className="pt-4">
                <p className="px-3.5 pb-1.5 text-xs font-semibold uppercase tracking-wider text-slate-400">
                  Moderation
                </p>
                <NavLink
                  to="/admin"
                  onClick={() => setSidebarOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                      isActive
                        ? 'bg-rose-600 text-white shadow-sm'
                        : 'text-rose-700 hover:bg-rose-50'
                    }`
                  }
                >
                  <ShieldAlert className="h-4 w-4" />
                  <span>Admin Dashboard</span>
                </NavLink>
              </div>
            )}
          </nav>
        </aside>

        {/* Main Content */}
        <main className="min-w-0 flex-1 space-y-5">
          {unacknowledgedWarnings.length > 0 && (
            <div className="space-y-2">
              {unacknowledgedWarnings.map((warning) => (
                <div
                  key={warning.id}
                  className="flex flex-col justify-between gap-3 rounded-xl border border-amber-300 bg-amber-50 p-4 text-amber-950 shadow-sm sm:flex-row sm:items-center"
                >
                  <div className="flex items-start gap-3">
                    <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
                    <div>
                      <p className="text-sm font-semibold">
                        Admin Warning ({warning.severity})
                        {warning.resourceTitle ? ` — "${warning.resourceTitle}"` : ''}
                      </p>
                      <p className="mt-0.5 text-sm text-amber-900">{warning.reason}</p>
                    </div>
                  </div>
                  <button
                    type="button"
                    disabled={ackingId === warning.id}
                    onClick={() => handleAcknowledge(warning.id)}
                    className="shrink-0 rounded-lg bg-amber-600 px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-amber-700 disabled:opacity-50"
                  >
                    {ackingId === warning.id ? 'Saving...' : 'Acknowledge'}
                  </button>
                </div>
              ))}
            </div>
          )}

          <Outlet />
        </main>
      </div>
    </div>
  );
}
