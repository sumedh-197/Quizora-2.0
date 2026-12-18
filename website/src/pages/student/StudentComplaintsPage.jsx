import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { MessageSquareWarning, Plus, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';
import { formatDateTime } from '../../utils/formatters';

export default function StudentComplaintsPage() {
  const [complaints, setComplaints] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ title: '', category: 'ASSESSMENT', description: '' });
  const [file, setFile] = useState(null);

  const loadComplaints = async () => {
    setLoading(true);
    try {
      const res = await studentApi.getComplaints();
      setComplaints(res?.complaints || []);
    } catch (err) {
      setError(err?.message || 'Failed to load support tickets.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadComplaints();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      let attachmentUrl = '';
      if (file) {
        const uploadRes = await studentApi.uploadAttachment(file);
        attachmentUrl = uploadRes?.attachment_url || '';
      }
      await studentApi.createComplaint({
        ...form,
        attachment_url: attachmentUrl,
      });
      setShowCreate(false);
      setForm({ title: '', category: 'ASSESSMENT', description: '' });
      setFile(null);
      loadComplaints();
    } catch (err) {
      setError(err?.message || 'Failed to submit support ticket.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Support Tickets</h1>
          <p className="text-xs text-slate-500 mt-0.5">Raise issues regarding exams, accounts, or technical glitches</p>
        </div>
        <Button variant="primary" icon={Plus} onClick={() => setShowCreate(true)}>
          New Support Ticket
        </Button>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        {loading ? (
          <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : complaints.length === 0 ? (
          <EmptyState icon={MessageSquareWarning} title="No support tickets" description="Need help with an exam or profile? Create a ticket above." />
        ) : (
          <div className="divide-y divide-slate-100">
            {complaints.map((c) => (
              <Link
                key={c.id}
                to={`/student/complaints/${c.id}`}
                className="py-4 flex items-center justify-between gap-3 hover:bg-slate-50/70 px-2 rounded-xl transition-colors"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-mono font-bold text-slate-400">{c.complaint_code || `#${c.id}`}</span>
                    <h3 className="text-sm font-bold text-slate-900">{c.title || c.subject}</h3>
                    <Badge variant={c.status === 'RESOLVED' || c.status === 'CLOSED' ? 'success' : 'warning'}>{c.status}</Badge>
                  </div>
                  <p className="text-xs text-slate-500">{c.category} • {formatDateTime(c.created_at)}</p>
                </div>
                <ArrowRight className="w-4 h-4 text-slate-400 shrink-0" />
              </Link>
            ))}
          </div>
        )}
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Create Support Ticket">
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Subject"
            required
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
            placeholder="Brief summary of the issue"
          />
          <Select
            label="Category"
            value={form.category}
            onChange={(e) => setForm({ ...form, category: e.target.value })}
            options={[
              { value: 'ASSESSMENT', label: 'Examination / Test' },
              { value: 'RESULTS', label: 'Results & Grading' },
              { value: 'ACCOUNT_PROFILE', label: 'Account & Profile' },
              { value: 'TECHNICAL', label: 'Technical Glitch' },
              { value: 'OTHER', label: 'Other' },
            ]}
          />
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Description</label>
            <textarea
              rows={4}
              required
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Explain what happened..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
            />
          </div>
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Screenshot Attachment (Optional)</label>
            <input type="file" accept="image/*" onChange={(e) => setFile(e.target.files?.[0] || null)} className="text-xs text-slate-600" />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
            <Button type="submit" variant="primary" loading={saving}>Submit Ticket</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
