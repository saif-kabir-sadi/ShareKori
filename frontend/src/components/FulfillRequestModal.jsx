import { useState } from 'react';
import { Sparkles, X } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import { fulfillNoteRequestApi } from '../api/socialApi';
import DragDropUploader from './DragDropUploader';

export default function FulfillRequestModal({ noteRequest, onClose, onFulfilled }) {
  const [file, setFile] = useState(null);
  const [title, setTitle] = useState(noteRequest?.title || '');
  const [description, setDescription] = useState('');
  const [tags, setTags] = useState('');
  const [pointCost, setPointCost] = useState(10);
  const [progress, setProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');

  if (!noteRequest) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!file) {
      setError('Please select or drag-and-drop a file to fulfill this request.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    if (title.trim()) formData.append('title', title.trim());
    if (description.trim()) formData.append('description', description.trim());
    formData.append('subject', noteRequest.subject);
    if (tags.trim()) formData.append('tags', tags.trim());
    formData.append('pointCost', String(pointCost));

    setUploading(true);
    setProgress(0);
    try {
      const fulfilled = await fulfillNoteRequestApi(noteRequest.id, formData, setProgress);
      await onFulfilled?.(fulfilled);
      onClose();
    } catch (err) {
      setError(getApiErrorMessage(err, 'Failed to fulfill request'));
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-slate-900/50 p-4">
      <div className="w-full max-w-lg rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-4 flex items-center justify-between">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Fulfill Note Request</h2>
            <p className="text-xs text-slate-500">
              Earn +20 upload points + {noteRequest.bountyPoints} bounty points!
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mb-4 rounded-xl border border-indigo-100 bg-indigo-50/70 p-3 text-xs text-indigo-900">
          <span className="font-semibold">Requested by @{noteRequest.requesterUsername}:</span>{' '}
          {noteRequest.title} ({noteRequest.subject})
        </div>

        {error && (
          <div className="mb-3 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <DragDropUploader
            file={file}
            onFileSelect={setFile}
            progress={progress}
            uploading={uploading}
          />

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Resource Title</label>
            <input
              type="text"
              required
              minLength={3}
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-500"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Description</label>
            <textarea
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Optional notes about the file..."
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-500"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Tags</label>
              <input
                type="text"
                value={tags}
                onChange={(e) => setTags(e.target.value)}
                placeholder="notes, exam"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Point Cost</label>
              <input
                type="number"
                min={0}
                max={500}
                value={pointCost}
                onChange={(e) => setPointCost(Number(e.target.value) || 0)}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm outline-none focus:border-indigo-500"
              />
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={uploading}
              className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              <Sparkles className="h-4 w-4" />
              {uploading ? `Uploading (${progress}%)...` : 'Upload & Fulfill'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
