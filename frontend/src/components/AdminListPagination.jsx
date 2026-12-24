export default function AdminListPagination({ data, label, onPageChange }) {
  if (data.totalPages < 2) return null;

  return (
    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 px-5 py-4 text-xs text-slate-600">
      <p>Page {data.page + 1} of {data.totalPages} · {data.totalElements} {label}</p>
      <div className="flex gap-2">
        <button
          type="button"
          disabled={data.page === 0}
          onClick={() => onPageChange(data.page - 1)}
          className="rounded-lg border border-slate-200 px-3 py-1.5 font-semibold hover:bg-slate-50 disabled:opacity-50"
        >
          Previous
        </button>
        <button
          type="button"
          disabled={data.last}
          onClick={() => onPageChange(data.page + 1)}
          className="rounded-lg border border-slate-200 px-3 py-1.5 font-semibold hover:bg-slate-50 disabled:opacity-50"
        >
          Next
        </button>
      </div>
    </div>
  );
}
