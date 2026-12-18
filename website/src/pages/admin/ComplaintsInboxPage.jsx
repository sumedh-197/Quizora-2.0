import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { MessageSquareWarning, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Badge from '../../components/common/Badge';
import Select from '../../components/common/Select';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function ComplaintsInboxPage() {
  const [complaints, setComplaints] = useState([]);
  const [counts, setCounts] = useState({});
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    adminApi
      .getComplaints(statusFilter ? { status: statusFilter } : {})
      .then((res) => {
        setComplaints(res?.complaints || []);
        setCounts(res?.counts || {});
      })
      .catch((err) => setError(err?.message || 'Failed to load helpdesk tickets.'))
      .finally(() => setLoading(false));
  }, [statusFilter]);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Helpdesk Inbox</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Total: {counts.total ?? complaints.length} • Open: {counts.open ?? 0} • Resolved: {counts.resolved ?? 0}
          </p>
        </div>
        <div className="w-48">
          <Select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            options={[
              { value: '', label: 'All Tickets' },
              { value: 'OPEN', label: 'Open' },
              { value: 'IN_PROGRESS', label: 'In Progress' },
              { value: 'RESOLVED', label: 'Resolved' },
              { value: 'CLOSED', label: 'Closed' },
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
          <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : complaints.length === 0 ? (
          <EmptyState icon={MessageSquareWarning} title="No tickets found" description="No support tickets match this status filter." />
        ) : (
          <div className="divide-y divide-slate-100">
            {complaints.map((c) => (
              <Link
                key={c.id}
                to={`/admin/complaints/${c.id}`}
                className="py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-slate-50/70 px-2 rounded-xl transition-colors"
              >
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-mono font-bold text-slate-400">{c.complaint_code || `#${c.id}`}</span>
                    <h3 className="text-sm font-bold text-slate-900">{c.title || c.subject}</h3>
                    <Badge variant={c.status === 'RESOLVED' || c.status === 'CLOSED' ? 'success' : c.status === 'IN_PROGRESS' ? 'info' : 'warning'}>
                      {c.status}
                    </Badge>
                    {c.category && <Badge variant="default">{c.category}</Badge>}
                  </div>
                  <p className="text-xs text-slate-500">
                    From: {c.student_name || c.email || 'Student'} • {formatDateTime(c.created_at)}
                  </p>
                </div>
                <ArrowRight className="w-4 h-4 text-slate-400 shrink-0" />
              </Link>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
