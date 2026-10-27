import React, { useEffect, useState } from 'react';
import { UserCog, Check, X, RefreshCw, Loader2, AlertCircle, ArrowRight } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function ProfileRequestsPage() {
  const [requests, setRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionLoading, setActionLoading] = useState(false);

  // Review modal
  const [selectedReq, setSelectedReq] = useState(null);
  const [reviewAction, setReviewAction] = useState('APPROVE');
  const [remarks, setRemarks] = useState('');

  const fetchRequests = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getProfileRequests();
      const list = data?.requests || (Array.isArray(data) ? data : []);
      setRequests(list);
    } catch (err) {
      setError(err.message || 'Failed to load profile requests.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchRequests();
  }, []);

  const handleReview = async (e) => {
    e.preventDefault();
    if (!selectedReq) return;
    setActionLoading(true);
    try {
      await adminApi.reviewProfileRequest({
        requestId: selectedReq.id,
        action: reviewAction,
        remarks: remarks.trim(),
      });
      setRequests(requests.map((r) => (r.id === selectedReq.id ? { ...r, status: reviewAction === 'APPROVE' ? 'APPROVED' : 'REJECTED' } : r)));
      setSelectedReq(null);
      setRemarks('');
    } catch (err) {
      alert(err.message || 'Failed to review request.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Review Modal */}
      <Modal
        isOpen={!!selectedReq}
        onClose={() => setSelectedReq(null)}
        title={reviewAction === 'APPROVE' ? 'Approve Transfer Request' : 'Reject Transfer Request'}
        subtitle={`Request ID #${selectedReq?.id} by ${selectedReq?.student_name || 'Student'}`}
      >
        <form onSubmit={handleReview} className="space-y-4">
          <div className="p-3 bg-slate-50 rounded-lg text-xs space-y-1">
            <p><span className="text-slate-500">Target Class:</span> <strong>{selectedReq?.target_class_name || 'N/A'}</strong></p>
            <p><span className="text-slate-500">Student Reason:</span> {selectedReq?.reason || 'None provided'}</p>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Reviewer Remarks / Notes
            </label>
            <textarea
              rows={3}
              placeholder="e.g. Approved per semester transcript verification."
              value={remarks}
              onChange={(e) => setRemarks(e.target.value)}
              className="w-full rounded-lg border border-slate-300 p-2.5 text-xs focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setSelectedReq(null)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant={reviewAction === 'APPROVE' ? 'success' : 'danger'}
              size="sm"
              loading={actionLoading}
            >
              {reviewAction === 'APPROVE' ? 'Confirm Approval' : 'Confirm Rejection'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Academic Transfer Requests</h1>
          <p className="text-xs text-slate-500">
            Review student requests to switch cohorts or change academic classes
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchRequests}>
          Refresh
        </Button>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading requests...</p>
        </div>
      ) : requests.length === 0 ? (
        <EmptyState
          icon={UserCog}
          title="No profile requests"
          description="There are currently no pending class change requests."
        />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200/80 shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200/80 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3 px-4">Student</th>
                  <th className="py-3 px-4">Current Class</th>
                  <th className="py-3 px-4">Requested Class</th>
                  <th className="py-3 px-4">Reason</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {requests.map((req) => {
                  const reqChangesText = req.requested_changes && typeof req.requested_changes === 'object'
                    ? Object.entries(req.requested_changes).map(([k, v]) => `${k.replace('_', ' ')}: ${v}`).join(', ')
                    : (req.target_class_name || 'N/A');
                  return (
                  <tr key={req.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-4 font-semibold text-slate-900">
                      {req.student_name || `Student #${req.user_id}`}
                    </td>
                    <td className="py-3 px-4 text-slate-600">{req.current_class || req.current_class_name || 'N/A'}</td>
                    <td className="py-3 px-4 text-brand-600 font-semibold">{reqChangesText}</td>
                    <td className="py-3 px-4 text-slate-500 max-w-xs truncate">{req.reason || 'None'}</td>
                    <td className="py-3 px-4">
                      <Badge
                        variant={
                          req.status === 'APPROVED'
                            ? 'green'
                            : req.status === 'REJECTED'
                            ? 'red'
                            : 'amber'
                        }
                        size="sm"
                      >
                        {req.status || 'PENDING'}
                      </Badge>
                    </td>
                    <td className="py-3 px-4 text-right">
                      {req.status === 'PENDING' ? (
                        <div className="flex justify-end gap-2">
                          <Button
                            size="sm"
                            variant="success"
                            onClick={() => {
                              setSelectedReq(req);
                              setReviewAction('APPROVE');
                            }}
                          >
                            Approve
                          </Button>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => {
                              setSelectedReq(req);
                              setReviewAction('REJECT');
                            }}
                          >
                            Reject
                          </Button>
                        </div>
                      ) : (
                        <span className="text-[11px] text-slate-400">Processed</span>
                      )}
                    </td>
                  </tr>
                ); })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
