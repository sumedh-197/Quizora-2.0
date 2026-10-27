import React, { useEffect, useState } from 'react';
import { MessageSquare, Star, RefreshCw, Loader2, CheckCircle2 } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function FeedbackPage() {
  const [feedbacks, setFeedbacks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedFeedback, setSelectedFeedback] = useState(null);
  const [adminReply, setAdminReply] = useState('');
  const [actionLoading, setActionLoading] = useState(false);

  const fetchFeedback = async () => {
    setLoading(true);
    try {
      const data = await adminApi.getFeedback();
      const list = data?.feedbacks || (Array.isArray(data) ? data : []);
      setFeedbacks(list);
    } catch (err) {
      setFeedbacks([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchFeedback();
  }, []);

  const handleResolve = async (e) => {
    e.preventDefault();
    if (!selectedFeedback) return;
    setActionLoading(true);
    try {
      await adminApi.resolveFeedback({
        feedbackId: selectedFeedback.id,
        adminReply: adminReply.trim(),
        status: 'RESOLVED',
      });
      setFeedbacks(
        feedbacks.map((f) =>
          f.id === selectedFeedback.id ? { ...f, status: 'RESOLVED', admin_reply: adminReply.trim() } : f
        )
      );
      setSelectedFeedback(null);
      setAdminReply('');
    } catch (err) {
      alert(err.message || 'Failed to resolve feedback.');
    } finally {
      setActionLoading(false);
    }
  };

  const renderStars = (rating) => {
    const num = Math.max(1, Math.min(5, parseInt(rating, 10) || 5));
    return (
      <div className="flex items-center gap-0.5 text-amber-400">
        {[...Array(5)].map((_, i) => (
          <Star
            key={i}
            className={`w-3.5 h-3.5 ${i < num ? 'fill-amber-400' : 'text-slate-200'}`}
          />
        ))}
      </div>
    );
  };

  return (
    <div className="space-y-6">
      {/* Resolve Modal */}
      <Modal
        isOpen={!!selectedFeedback}
        onClose={() => setSelectedFeedback(null)}
        title="Review & Resolve Feedback"
        subtitle={`Submitted by ${selectedFeedback?.student_name || 'Student'}`}
      >
        <form onSubmit={handleResolve} className="space-y-4">
          <div className="p-3 bg-slate-50 rounded-lg text-xs space-y-1">
            <p className="font-semibold text-slate-800">Student Comment:</p>
            <p className="text-slate-600">{selectedFeedback?.message}</p>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Official Admin Response
            </label>
            <textarea
              rows={3}
              required
              placeholder="e.g. Thank you for your feedback. We have addressed the question phrasing with faculty."
              value={adminReply}
              onChange={(e) => setAdminReply(e.target.value)}
              className="w-full text-xs p-2.5 rounded-lg border border-slate-300 focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setSelectedFeedback(null)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="primary"
              size="sm"
              loading={actionLoading}
            >
              Resolve & Mark Reviewed
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Student Feedback & Ratings</h1>
          <p className="text-xs text-slate-500">
            Monitor satisfaction, review assessment suggestions, and record faculty follow-ups
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchFeedback}>
          Refresh
        </Button>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading student feedback...</p>
        </div>
      ) : feedbacks.length === 0 ? (
        <EmptyState
          icon={MessageSquare}
          title="No feedback submitted yet"
          description="When students share ratings and comments on examinations, they will appear here."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {feedbacks.map((item) => (
            <div
              key={item.id}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 flex flex-col justify-between"
            >
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  {renderStars(item.rating)}
                  <Badge
                    variant={item.status === 'RESOLVED' ? 'green' : 'amber'}
                    size="sm"
                  >
                    {item.status || 'NEW'}
                  </Badge>
                </div>

                <div>
                  <span className="text-[10px] font-bold uppercase tracking-wider text-brand-600">
                    {item.category || 'General Experience'}
                  </span>
                  <p className="text-xs text-slate-700 mt-1 leading-relaxed">
                    "{item.message}"
                  </p>
                </div>

                {item.admin_reply && (
                  <div className="p-2.5 bg-slate-50 rounded-lg text-[11px] text-slate-600 border border-slate-200/60">
                    <span className="font-bold text-slate-800">Admin Response: </span>
                    {item.admin_reply}
                  </div>
                )}
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-between text-xs">
                <span className="text-slate-400 text-[11px]">
                  {item.student_name || `Student #${item.user_id}`}
                </span>
                {item.status !== 'RESOLVED' && (
                  <Button
                    size="sm"
                    variant="ghost"
                    onClick={() => {
                      setSelectedFeedback(item);
                      setAdminReply(item.admin_reply || '');
                    }}
                  >
                    Reply & Resolve
                  </Button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
