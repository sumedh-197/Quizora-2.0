import React, { useEffect, useState } from 'react';
import { MessageSquareHeart, Star, CheckCircle2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function FeedbackPage() {
  const [feedbacks, setFeedbacks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [activeItem, setActiveItem] = useState(null);
  const [reply, setReply] = useState('');
  const [saving, setSaving] = useState(false);

  const loadFeedback = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getFeedback();
      setFeedbacks(res?.feedbacks || []);
    } catch (err) {
      setError(err?.message || 'Failed to load student feedback.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFeedback();
  }, []);

  const handleResolve = async (e) => {
    e.preventDefault();
    if (!activeItem) return;
    setSaving(true);
    try {
      await adminApi.resolveFeedback({
        feedbackId: activeItem.id,
        adminReply: reply.trim(),
        status: 'RESOLVED',
      });
      setActiveItem(null);
      setReply('');
      loadFeedback();
    } catch (err) {
      setError(err?.message || 'Failed to resolve feedback.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Student Feedback</h1>
        <p className="text-xs text-slate-500 mt-0.5">Review candidate ratings, suggestions, and reply to inquiries</p>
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
        ) : feedbacks.length === 0 ? (
          <EmptyState icon={MessageSquareHeart} title="No feedback submitted" description="Candidate ratings and comments will appear here." />
        ) : (
          <div className="divide-y divide-slate-100">
            {feedbacks.map((f) => (
              <div key={f.id} className="py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-bold text-slate-900">{f.student_name || f.email || 'Student'}</span>
                    <Badge variant={f.status === 'RESOLVED' ? 'success' : 'warning'}>{f.status || 'NEW'}</Badge>
                    <Badge variant="default">{f.category || 'GENERAL'}</Badge>
                    <span className="inline-flex items-center gap-1 text-xs font-bold text-amber-600">
                      <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" /> {f.rating}/5
                    </span>
                  </div>
                  <p className="text-xs text-slate-700">{f.message}</p>
                  {f.admin_reply && (
                    <p className="text-xs text-brand-700 bg-brand-50 px-2.5 py-1 rounded-lg inline-block">
                      Reply: {f.admin_reply}
                    </p>
                  )}
                  <p className="text-[11px] text-slate-400">{formatDateTime(f.created_at)}</p>
                </div>

                {f.status !== 'RESOLVED' && (
                  <Button size="xs" variant="outline" icon={CheckCircle2} onClick={() => setActiveItem(f)}>
                    Reply & Resolve
                  </Button>
                )}
              </div>
            ))}
          </div>
        )}
      </Card>

      <Modal isOpen={!!activeItem} onClose={() => setActiveItem(null)} title="Respond to Student Feedback">
        <form onSubmit={handleResolve} className="space-y-4">
          <p className="text-xs text-slate-600">{activeItem?.message}</p>
          <textarea
            rows={3}
            required
            value={reply}
            onChange={(e) => setReply(e.target.value)}
            placeholder="Write resolution note or response..."
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setActiveItem(null)}>Cancel</Button>
            <Button type="submit" variant="primary" loading={saving}>Mark Resolved</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
