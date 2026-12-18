import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, UserCheck, FileText, CheckCircle2, ClipboardList, MessageSquareHeart, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function AdminDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    adminApi
      .getDashboard()
      .then((res) => setData(res))
      .catch((err) => setError(err?.message || 'Failed to load dashboard metrics.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="flex items-center justify-center py-20">
        <Loader2 className="w-7 h-7 animate-spin text-brand-600" />
      </div>
    );
  }

  const stats = data?.stats || {};
  const recentStudents = data?.recent_students || [];
  const recentAttempts = data?.recent_attempts || [];

  const cards = [
    { label: 'Total Students', value: stats.total_students ?? 0, icon: Users, color: 'text-brand-600 bg-brand-50', to: '/admin/students' },
    { label: 'Pending Approvals', value: stats.pending_approvals ?? 0, icon: UserCheck, color: 'text-amber-600 bg-amber-50', to: '/admin/approvals' },
    { label: 'Total Tests', value: stats.total_tests ?? 0, icon: FileText, color: 'text-indigo-600 bg-indigo-50', to: '/admin/tests' },
    { label: 'Published Tests', value: stats.published_tests ?? 0, icon: CheckCircle2, color: 'text-emerald-600 bg-emerald-50', to: '/admin/tests' },
    { label: 'Total Attempts', value: stats.total_attempts ?? 0, icon: ClipboardList, color: 'text-sky-600 bg-sky-50', to: '/admin/results' },
    { label: 'Unresolved Feedback', value: stats.unresolved_feedback ?? 0, icon: MessageSquareHeart, color: 'text-rose-600 bg-rose-50', to: '/admin/feedback' },
  ];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Administrator Dashboard</h1>
          <p className="text-xs text-slate-500 mt-0.5">Live institutional assessment overview</p>
        </div>
        <div className="flex items-center gap-2">
          <Link to="/admin/approvals">
            <Button variant="outline" size="sm">Review Approvals</Button>
          </Link>
          <Link to="/admin/tests">
            <Button variant="primary" size="sm" icon={ArrowRight} iconPosition="right">Create / Manage Tests</Button>
          </Link>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {cards.map((item) => {
          const Icon = item.icon;
          return (
            <Link key={item.label} to={item.to} className="block group">
              <Card className="hover:border-brand-300 transition-colors">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-xs font-semibold text-slate-500">{item.label}</p>
                    <p className="text-3xl font-black text-slate-900 mt-1">{item.value}</p>
                  </div>
                  <div className={`w-12 h-12 rounded-2xl flex items-center justify-center ${item.color}`}>
                    <Icon className="w-6 h-6" />
                  </div>
                </div>
              </Card>
            </Link>
          );
        })}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card
          title="Recent Student Registrations"
          action={<Link to="/admin/students" className="text-xs font-semibold text-brand-600 hover:underline">View All</Link>}
        >
          {recentStudents.length === 0 ? (
            <p className="text-xs text-slate-500 py-4">No recent student registrations found.</p>
          ) : (
            <div className="divide-y divide-slate-100">
              {recentStudents.map((s) => (
                <div key={s.id} className="py-3 flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-slate-900 truncate">
                      {s.first_name} {s.last_name}
                    </p>
                    <p className="text-xs text-slate-500 truncate">{s.email}</p>
                  </div>
                  <Badge variant={s.approval_status === 'APPROVED' ? 'success' : s.approval_status === 'REJECTED' ? 'danger' : 'warning'}>
                    {s.approval_status || s.status || 'PENDING'}
                  </Badge>
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card
          title="Recent Test Attempts"
          action={<Link to="/admin/results" className="text-xs font-semibold text-brand-600 hover:underline">Evaluate</Link>}
        >
          {recentAttempts.length === 0 ? (
            <p className="text-xs text-slate-500 py-4">No recent test attempts recorded.</p>
          ) : (
            <div className="divide-y divide-slate-100">
              {recentAttempts.map((a, idx) => (
                <div key={a.id || idx} className="py-3 flex items-center justify-between gap-3">
                  <div className="min-w-0">
                    <p className="text-sm font-bold text-slate-900 truncate">{a.student_name || a.email}</p>
                    <p className="text-xs text-slate-500 truncate">{a.test_title || a.title}</p>
                  </div>
                  <div className="text-right shrink-0">
                    <Badge variant="primary">{a.score !== undefined ? `${a.score} pts` : a.status}</Badge>
                    {a.submitted_at && <p className="text-[10px] text-slate-400 mt-1">{formatDateTime(a.submitted_at)}</p>}
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
