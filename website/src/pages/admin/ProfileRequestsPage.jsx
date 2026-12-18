import React, { useEffect, useState } from 'react';
import { FileEdit, Check, X, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Select from '../../components/common/Select';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function ProfileRequestsPage() {
  const [requests, setRequests] = useState([]);
  const [statusFilter, setStatusFilter] = useState('PENDING');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [actingId, setActingId] = useState(null);

  const loadRequests = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getProfileRequests(statusFilter);
      setRequests(res?.requests || []);
    } catch (err) {
      setError(err?.message || 'Failed to load profile requests.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadRequests();
  }, [statusFilter]);

  const handleReview = async (requestId, action) => {
    setActingId(requestId);
    try {
      await adminApi.reviewProfileRequest({ requestId, action });
      loadRequests();
    } catch (err) {
      setError(err?.message || 'Review action failed.');
    } finally {
      setActingId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Profile & Class Change Requests</h1>
          <p className="text-xs text-slate-500 mt-0.5">Review student-submitted academic class transfer requests</p>
        </div>
        <div className="w-48">
          <Select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            options={[
              { value: 'PENDING', label: 'Pending' },
              { value: 'APPROVED', label: 'Approved' },
              { value: 'REJECTED', label: 'Rejected' },
              { value: '', label: 'All Requests' },
            ]}
          />
        </div>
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
        ) : requests.length === 0 ? (
          <EmptyState icon={FileEdit} title="No profile change requests" description="No requests match the selected filter." />
        ) : (
          <div className="divide-y divide-slate-100">
            {requests.map((r) => (
              <div key={r.id} className="py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <p className="text-sm font-bold text-slate-900">{r.student_name || r.email || `Request #${r.id}`}</p>
                    <Badge variant={r.status === 'APPROVED' ? 'success' : r.status === 'REJECTED' ? 'danger' : 'warning'}>
                      {r.status}
                    </Badge>
                  </div>
                  <p className="text-xs text-slate-600">
                    Target Class: <strong>{r.target_class_name || r.target_class_id || 'Update Requested'}</strong>
                  </p>
                  {r.reason && <p className="text-xs text-slate-500">Reason: {r.reason}</p>}
                  {r.created_at && <p className="text-[11px] text-slate-400">Submitted: {formatDateTime(r.created_at)}</p>}
                </div>

                {r.status === 'PENDING' && (
                  <div className="flex items-center gap-2 shrink-0">
                    <Button
                      size="sm"
                      variant="success"
                      icon={Check}
                      loading={actingId === r.id}
                      onClick={() => handleReview(r.id, 'APPROVE')}
                    >
                      Approve
                    </Button>
                    <Button
                      size="sm"
                      variant="outline"
                      icon={X}
                      loading={actingId === r.id}
                      onClick={() => handleReview(r.id, 'REJECT')}
                    >
                      Reject
                    </Button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
