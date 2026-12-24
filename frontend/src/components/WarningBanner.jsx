import { useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';

export default function WarningBanner({ warning, onAcknowledge }) {
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const acknowledge = async () => {
    setSaving(true);
    setError('');
    try {
      await onAcknowledge(warning.id);
    } catch (error) {
      setError(getApiErrorMessage(error, 'Could not acknowledge this warning'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="flex flex-col justify-between gap-3 rounded-xl border border-amber-300 bg-amber-50 p-4 text-amber-950 shadow-sm sm:flex-row sm:items-center">
      <div className="flex min-w-0 items-start gap-3">
        <AlertTriangle aria-hidden="true" className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
        <div className="min-w-0 break-words">
          <p className="text-sm font-semibold">
            Admin Warning ({warning.severity})
            {warning.resourceTitle ? ` — "${warning.resourceTitle}"` : ''}
          </p>
          <p className="mt-0.5 text-sm text-amber-900">{warning.reason}</p>
          {error && <p role="alert" className="mt-1.5 text-xs text-rose-800">Could not acknowledge warning. {error}</p>}
        </div>
      </div>
      <button
        type="button"
        disabled={saving}
        onClick={acknowledge}
        className="shrink-0 rounded-lg bg-amber-600 px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-amber-700 disabled:opacity-50"
      >
        {saving ? 'Saving…' : error ? 'Retry acknowledgment' : 'Acknowledge'}
      </button>
    </div>
  );
}
