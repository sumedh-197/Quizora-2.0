import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, CheckCircle2, Bell, Play, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { studentApi } from '../../services/api/student';
import { formatDateTime } from '../../utils/formatters';

export default function StudentDashboardPage() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    studentApi
      .getDashboard()
      .then((res) => setData(res))
      .catch((err) => setError(err?.message || 'Failed to load student dashboard.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="flex justify-center py-20"><Loader2 className="w-7 h-7 animate-spin text-brand-600" /></div>
    );
  }

  const student = data?.student || {};
  const stats = data?.stats || {};
  const activeTest = data?.active_test || null;
  const recentAttempts = data?.recent_attempts || [];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">
            Welcome, {student.name || 'Candidate'}
          </h1>
          <p className="text-xs text-slate-500 mt-0.5">
            {student.class_name || 'Assigned Class'} • {student.email || ''}
          </p>
        </div>
        <Link to="/student/tests">
          <Button variant="primary" size="sm" icon={ArrowRight} iconPosition="right">
            View Assigned Tests
          </Button>
        </Link>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {activeTest && (
        <div className="p-5 rounded-2xl bg-brand-600 text-white flex flex-col sm:flex-row sm:items-center justify-between gap-4 shadow-lg">
          <div>
            <span className="text-[11px] font-bold uppercase tracking-wider text-brand-200">In-Progress Assessment</span>
            <h2 className="text-lg font-extrabold mt-0.5">{activeTest.title || 'Active Examination'}</h2>
          </div>
          <Link to={`/student/tests/${activeTest.test_id || activeTest.id}/take`}>
            <Button className="bg-white text-brand-700 hover:bg-slate-100" icon={Play}>
              Resume Test
            </Button>
          </Link>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <Card>
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-slate-500">Available Tests</p>
              <p className="text-3xl font-black text-slate-900 mt-1">{stats.available_tests_count ?? 0}</p>
            </div>
            <div className="w-11 h-11 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
              <ClipboardList className="w-5 h-5" />
            </div>
          </div>
        </Card>
        <Card>
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-slate-500">Completed Tests</p>
              <p className="text-3xl font-black text-slate-900 mt-1">{stats.completed_tests_count ?? 0}</p>
            </div>
            <div className="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <CheckCircle2 className="w-5 h-5" />
            </div>
          </div>
        </Card>
        <Card>
          <div className="flex items-center justify-between">
            <div>
              <p className="text-xs font-semibold text-slate-500">Unread Notices</p>
              <p className="text-3xl font-black text-slate-900 mt-1">{stats.unread_notifications ?? 0}</p>
            </div>
            <div className="w-11 h-11 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center">
              <Bell className="w-5 h-5" />
            </div>
          </div>
        </Card>
      </div>

      <Card
        title="Recent Attempts"
        action={<Link to="/student/results" className="text-xs font-semibold text-brand-600 hover:underline">Full History</Link>}
      >
        {recentAttempts.length === 0 ? (
          <p className="text-xs text-slate-500 py-4">You have not completed any tests yet.</p>
        ) : (
          <div className="divide-y divide-slate-100">
            {recentAttempts.map((a, idx) => (
              <div key={a.attempt_id || a.id || idx} className="py-3 flex items-center justify-between gap-4">
                <div>
                  <p className="text-sm font-bold text-slate-900">{a.title || a.test_title}</p>
                  <p className="text-xs text-slate-500">{formatDateTime(a.submission_time || a.submitted_at)}</p>
                </div>
                <Badge variant={a.is_result_published ? 'success' : 'warning'}>
                  {a.is_result_published ? `${a.score ?? 0} / ${a.total_marks ?? '—'}` : 'Result Pending'}
                </Badge>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
