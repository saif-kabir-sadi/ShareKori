import { ArrowDownLeft, ArrowUpRight, Coins } from 'lucide-react';
import { fetchPointHistoryApi } from '../api/resourceApi';
import ListPagination from '../components/ListPagination';
import { useAuth } from '../context/authState';
import usePagedQuery from '../hooks/usePagedQuery';

export default function PointHistoryPage() {
  const { user } = useAuth();
  const { query, setQuery, data, error, refresh } = usePagedQuery(
    fetchPointHistoryApi, { page: 0, size: 15 }, 'Failed to load point history',
  );

  return (
    <div className="mx-auto max-w-3xl space-y-5">
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-amber-200 bg-gradient-to-r from-amber-50 to-white p-6 shadow-xs sm:flex-row sm:items-center">
        <div>
          <h1 className="text-xl font-bold text-slate-900">Point History</h1>
          <p className="mt-1 text-sm text-slate-600">
            Track every point earned from sharing notes and spent on unlocking resources.
          </p>
        </div>
        <div className="flex items-center gap-2.5 rounded-2xl bg-white px-4 py-3 shadow-xs ring-1 ring-amber-200">
          <Coins className="h-6 w-6 text-amber-600" />
          <div>
            <p className="text-xs font-medium text-slate-500">Current Balance</p>
            <p className="text-xl font-bold text-amber-800">{user?.points ?? 0} pts</p>
          </div>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
        {error ? (
          <div role="alert" className="flex justify-between gap-3 bg-rose-50 px-4 py-3 text-sm text-rose-800">
            {error}
            <button type="button" onClick={refresh} className="font-semibold underline">Retry</button>
          </div>
        ) : !data ? (
          <div className="flex justify-center py-12">
            <div className="h-8 w-8 animate-spin rounded-full border-4 border-indigo-600 border-t-transparent" />
          </div>
        ) : data.items.length === 0 ? (
          <p className="p-8 text-center text-sm text-slate-500">No point transactions yet.</p>
        ) : (
          <ul className="divide-y divide-slate-100">
            {data.items.map((tx) => {
              const isCredit = tx.amount >= 0;
              return (
                <li key={tx.id} className="flex items-center justify-between gap-4 px-5 py-4">
                  <div className="flex min-w-0 items-center gap-3">
                    <div
                      className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
                        isCredit ? 'bg-emerald-50 text-emerald-600' : 'bg-rose-50 text-rose-600'
                      }`}
                    >
                      {isCredit ? (
                        <ArrowDownLeft className="h-4 w-4" />
                      ) : (
                        <ArrowUpRight className="h-4 w-4" />
                      )}
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-slate-900">{tx.description}</p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono text-[11px]">
                          {tx.type}
                        </span>
                        {' · '}
                        {new Date(tx.createdAt).toLocaleString()}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`shrink-0 text-sm font-bold ${
                      isCredit ? 'text-emerald-600' : 'text-rose-600'
                    }`}
                  >
                    {isCredit ? `+${tx.amount}` : tx.amount} pts
                  </span>
                </li>
              );
            })}
          </ul>
        )}
      </div>

      {data && <ListPagination data={data} label="transactions" onPageChange={(page) => setQuery({ ...query, page })} />}
    </div>
  );
}
