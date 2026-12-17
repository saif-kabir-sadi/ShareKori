import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Sparkles } from 'lucide-react';
import { getApiErrorMessage } from '../api/client';
import { uploadResourceApi } from '../api/resourceApi';
import DragDropUploader from '../components/DragDropUploader';
import { useAuth } from '../context/AuthContext';

export default function ShareResourcePage() {
  const { refreshUser } = useAuth();
  const [file, setFile] = useState(null);
  const [form, setForm] = useState({
    title: '',
    subject: '',
    description: '',
    tags: '',
    pointCost: 10,
  });
  const [progress, setProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState('');
  const [successInfo, setSuccessInfo] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccessInfo(null);

    if (!file) {
      setError('Please select or drag-and-drop a file to share.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    formData.append('title', form.title.trim());
    formData.append('subject', form.subject.trim());
    if (form.description.trim()) formData.append('description', form.description.trim());
    if (form.tags.trim()) formData.append('tags', form.tags.trim());
    formData.append('pointCost', String(form.pointCost));

    setUploading(true);
    setProgress(0);
    try {
      const created = await uploadResourceApi(formData, setProgress);
      await refreshUser();
      setSuccessInfo(created);
      setFile(null);
      setForm({ title: '', subject: '', description: '', tags: '', pointCost: 10 });
    } catch (err) {
      setError(getApiErrorMessage(err, 'Failed to upload resource'));
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="mb-5 flex items-start justify-between gap-4">
          <div>
            <h1 className="text-xl font-bold text-slate-900">Share a Note or Resource</h1>
            <p className="mt-1 text-sm text-slate-500">
              Drag &amp; drop your study material and earn <strong className="text-emerald-600">+20 points</strong> instantly!
            </p>
          </div>
          <span className="inline-flex shrink-0 items-center gap-1 rounded-full bg-emerald-50 px-3 py-1 text-xs font-semibold text-emerald-700">
            <Sparkles className="h-3.5 w-3.5" /> +20 pts reward
          </span>
        </div>

        {successInfo && (
          <div className="mb-5 flex flex-col justify-between gap-3 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-emerald-900 sm:flex-row sm:items-center">
            <div className="flex items-start gap-2.5">
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-emerald-600" />
              <div className="text-sm">
                <p className="font-semibold">Shared &ldquo;{successInfo.title}&rdquo; (+20 pts earned!)</p>
                <p className="text-xs text-emerald-700">Your resource is now live in the feed and explorer.</p>
              </div>
            </div>
            <Link
              to="/explore"
              className="shrink-0 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700"
            >
              View in Explore
            </Link>
          </div>
        )}

        {error && (
          <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <DragDropUploader
            file={file}
            onFileSelect={setFile}
            progress={progress}
            uploading={uploading}
          />

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">Title *</label>
              <input
                type="text"
                required
                minLength={3}
                maxLength={150}
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g. OS Process Scheduling Notes"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
              />
            </div>

            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">Subject *</label>
              <input
                type="text"
                required
                maxLength={80}
                value={form.subject}
                onChange={(e) => setForm({ ...form, subject: e.target.value })}
                placeholder="e.g. Operating Systems"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div>
            <label className="mb-1 block text-sm font-medium text-slate-700">Description</label>
            <textarea
              rows={3}
              maxLength={1000}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Summarize what topics or chapters these notes cover..."
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">
                Tags <span className="text-xs text-slate-400">(comma separated)</span>
              </label>
              <input
                type="text"
                maxLength={250}
                value={form.tags}
                onChange={(e) => setForm({ ...form, tags: e.target.value })}
                placeholder="os, midterm, lecture-notes"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
              />
            </div>

            <div>
              <label className="mb-1 block text-sm font-medium text-slate-700">
                Unlock Cost (Points: 0 - 500)
              </label>
              <input
                type="number"
                min={0}
                max={500}
                value={form.pointCost}
                onChange={(e) => setForm({ ...form, pointCost: Number(e.target.value) || 0 })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={uploading}
            className="w-full rounded-xl bg-indigo-600 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 disabled:opacity-60"
          >
            {uploading ? `Uploading (${progress}%)...` : 'Share Resource & Earn +20 Points'}
          </button>
        </form>
      </div>
    </div>
  );
}
