import React, { useEffect, useState } from 'react';
import { 
  UserCheck, 
  Check, 
  X, 
  RefreshCw, 
  Loader2, 
  AlertCircle, 
  Calendar, 
  Mail, 
  Phone, 
  MapPin, 
  BookOpen 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function StudentApprovalsPage() {
  const [pendingStudents, setPendingStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actionLoading, setActionLoading] = useState(false);

  // Reject modal
  const [rejectingStudent, setRejectingStudent] = useState(null);
  const [rejectionReason, setRejectionReason] = useState('');

  const fetchPending = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getStudents({ approval_status: 'PENDING' });
      const list = data?.students || (Array.isArray(data) ? data : []);
      setPendingStudents(list.filter((s) => s.approval_status === 'PENDING'));
    } catch (err) {
      setError(err.message || 'Failed to load pending registrations.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPending();
  }, []);

  const handleApprove = async (studentId) => {
    setActionLoading(true);
    try {
      await adminApi.approveStudent(studentId);
      setPendingStudents(pendingStudents.filter((s) => s.id !== studentId));
    } catch (err) {
      alert(err.message || 'Failed to approve student.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleReject = async (e) => {
    e.preventDefault();
    if (!rejectingStudent) return;
    setActionLoading(true);
    try {
      await adminApi.rejectStudent(rejectingStudent.id, rejectionReason.trim());
      setPendingStudents(pendingStudents.filter((s) => s.id !== rejectingStudent.id));
      setRejectingStudent(null);
      setRejectionReason('');
    } catch (err) {
      alert(err.message || 'Failed to reject registration.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Reject Reason Modal */}
      <Modal
        isOpen={!!rejectingStudent}
        onClose={() => setRejectingStudent(null)}
        title="Reject Student Registration"
        subtitle={`Applicant: ${rejectingStudent?.first_name} ${rejectingStudent?.last_name}`}
      >
        <form onSubmit={handleReject} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Reason for Rejection <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={3}
              required
              placeholder="e.g., Unverified enrollment in Computer Science cohort or duplicate record..."
              value={rejectionReason}
              onChange={(e) => setRejectionReason(e.target.value)}
              className="w-full rounded-lg border border-slate-300 p-3 text-xs focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setRejectingStudent(null)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="danger"
              size="sm"
              loading={actionLoading}
            >
              Confirm Rejection
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Pending Registrations</h1>
          <p className="text-xs text-slate-500">
            Review new student applicants before granting examination permissions
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchPending}>
          Refresh Queue
        </Button>
      </div>

      {error && (
        <div className="p-3 bg-rose-50 border border-rose-200 rounded-xl text-xs text-rose-700 flex items-center justify-between">
          <span>{error}</span>
          <Button size="sm" variant="ghost" onClick={fetchPending}>Retry</Button>
        </div>
      )}

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading pending verification queue...</p>
        </div>
      ) : pendingStudents.length === 0 ? (
        <EmptyState
          icon={UserCheck}
          title="All caught up!"
          description="There are currently no student registrations waiting for approval."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {pendingStudents.map((student) => (
            <div
              key={student.id}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 flex flex-col justify-between"
            >
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <Badge variant="amber" size="sm">PENDING APPROVAL</Badge>
                  <span className="text-[10px] text-slate-400">ID #{student.id}</span>
                </div>

                <div>
                  <h3 className="text-base font-bold text-slate-900">
                    {student.first_name} {student.last_name}
                  </h3>
                  <p className="text-xs text-slate-500 flex items-center gap-1.5 mt-0.5">
                    <Mail className="w-3.5 h-3.5 text-slate-400" />
                    <span>{student.email}</span>
                  </p>
                </div>

                <div className="p-3 bg-slate-50 rounded-lg text-xs space-y-1.5 text-slate-600">
                  <div className="flex items-center gap-2">
                    <BookOpen className="w-3.5 h-3.5 text-indigo-500" />
                    <span>Class: <strong className="text-slate-800">{student.class_name || 'Not assigned'}</strong></span>
                  </div>
                  {student.mobile_number && (
                    <div className="flex items-center gap-2">
                      <Phone className="w-3.5 h-3.5 text-slate-400" />
                      <span>{student.mobile_number}</span>
                    </div>
                  )}
                  {student.location && (
                    <div className="flex items-center gap-2">
                      <MapPin className="w-3.5 h-3.5 text-slate-400" />
                      <span>{student.location}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  icon={X}
                  onClick={() => setRejectingStudent(student)}
                >
                  Reject
                </Button>
                <Button
                  size="sm"
                  variant="success"
                  icon={Check}
                  loading={actionLoading}
                  onClick={() => handleApprove(student.id)}
                >
                  Approve
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
