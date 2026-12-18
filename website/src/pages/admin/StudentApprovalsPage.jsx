import React, { useEffect, useState } from 'react';
import { UserCheck, Check, X, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function StudentApprovalsPage() {
  const [students, setStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actingId, setActingId] = useState(null);
  const [rejectTarget, setRejectTarget] = useState(null);
  const [rejectReason, setRejectReason] = useState('');

  const loadPending = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getStudents({ approval_status: 'PENDING' });
      setStudents(res?.students || []);
    } catch (err) {
      setError(err?.message || 'Failed to load pending student approvals.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPending();
  }, []);

  const handleApprove = async (id) => {
    setActingId(id);
    setError('');
    try {
      await adminApi.approveStudent(id);
      setStudents((prev) => prev.filter((s) => s.id !== id));
    } catch (err) {
      setError(err?.message || 'Approval failed.');
    } finally {
      setActingId(null);
    }
  };

  const handleReject = async (e) => {
    e.preventDefault();
    if (!rejectTarget) return;
    setActingId(rejectTarget.id);
    setError('');
    try {
      await adminApi.rejectStudent(rejectTarget.id, rejectReason.trim() || 'Registration rejected by administrator');
      setStudents((prev) => prev.filter((s) => s.id !== rejectTarget.id));
      setRejectTarget(null);
      setRejectReason('');
    } catch (err) {
      setError(err?.message || 'Rejection failed.');
    } finally {
      setActingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Student Approvals Queue</h1>
        <p className="text-xs text-slate-500 mt-0.5">Verify and approve newly registered students before granting test access</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        {loading ? (
          <div className="flex justify-center py-12">
            <Loader2 className="w-6 h-6 animate-spin text-brand-600" />
          </div>
        ) : students.length === 0 ? (
          <EmptyState icon={UserCheck} title="Queue is clear" description="All pending student registrations have been processed." />
        ) : (
          <div className="divide-y divide-slate-100">
            {students.map((s) => (
              <div key={s.id} className="py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <p className="text-sm font-bold text-slate-900">{s.first_name} {s.last_name}</p>
                    <Badge variant={s.is_email_verified ? 'success' : 'warning'}>
                      {s.is_email_verified ? 'OTP Verified' : 'Unverified Email'}
                    </Badge>
                  </div>
                  <p className="text-xs text-slate-500">
                    {s.email} • {s.mobile_number || 'No phone'} • Class: {s.class_name || 'N/A'}
                  </p>
                  {s.created_at && <p className="text-[11px] text-slate-400">Registered: {formatDateTime(s.created_at)}</p>}
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <Button
                    size="sm"
                    variant="success"
                    icon={Check}
                    loading={actingId === s.id}
                    onClick={() => handleApprove(s.id)}
                  >
                    Approve
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    icon={X}
                    onClick={() => setRejectTarget(s)}
                  >
                    Reject
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      <Modal
        isOpen={!!rejectTarget}
        onClose={() => setRejectTarget(null)}
        title="Reject Student Registration"
      >
        <form onSubmit={handleReject} className="space-y-4">
          <p className="text-xs text-slate-600">
            Provide a reason for rejecting <strong>{rejectTarget?.first_name} {rejectTarget?.last_name}</strong>:
          </p>
          <textarea
            rows={3}
            required
            value={rejectReason}
            onChange={(e) => setRejectReason(e.target.value)}
            placeholder="e.g., Incorrect batch selection or unrecognized enrollment email"
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setRejectTarget(null)}>Cancel</Button>
            <Button type="submit" variant="danger" loading={actingId === rejectTarget?.id}>Confirm Reject</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
