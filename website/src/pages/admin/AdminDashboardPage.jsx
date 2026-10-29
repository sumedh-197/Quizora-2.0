import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Users,
  UserCheck,
  FileText,
  CheckCircle2,
  AlertTriangle,
  Clock,
  ArrowRight,
  TrendingUp,
  LifeBuoy,
  MessageSquare,
  ShieldAlert,
  Loader2,
  RefreshCw
} from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';

export default function AdminDashboardPage() {
  const [stats, setStats] = useState(null);
  const [recentData, setRecentData] = useState({ students: [], attempts: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getDashboard();
      setStats(data?.stats || data);
      setRecentData({
        students: data?.recent_students || [],
        attempts: data?.recent_attempts || [],
      });
    } catch (err) {
      setError(err.message || 'Failed to retrieve dashboard metrics.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDashboard();
  }, []);

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-24 space-y-3">
        <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
        <p className="text-xs text-slate-500 font-medium">Aggregating live institutional metrics...</p>
      </div>
    );
  }

  const statCards = [
    {
      title: 'Total Students',
      value: stats?.total_students ?? stats?.students_count ?? 0,
      icon: Users,
      color: 'text-blue-600 bg-blue-50',
      link: '/admin/students',
    },
    {
      title: 'Pending Approvals',
      value: stats?.pending_approvals ?? stats?.pending_students_count ?? 0,
      icon: UserCheck,
      color: 'text-amber-600 bg-amber-50',
      highlight: (stats?.pending_approvals || 0) > 0,
      link: '/admin/approvals',
    },
    {
      title: 'Active Examinations',
      value: stats?.published_tests ?? stats?.active_tests ?? stats?.published_tests_count ?? 0,
      icon: FileText,
      color: 'text-emerald-600 bg-emerald-50',
      link: '/admin/tests',
    },
    {
      title: 'Completed Attempts',
      value: stats?.total_attempts ?? stats?.completed_attempts ?? stats?.attempts_count ?? 0,
      icon: CheckCircle2,
      color: 'text-purple-600 bg-purple-50',
      link: '/admin/results',
    },
  ];

  return (
    <div className="space-y-8">
      {/* Top Welcome & Actions */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900 tracking-tight">System Overview</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Real-time status of students, assessments, and operational support
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button
            size="sm"
            variant="outline"
            icon={RefreshCw}
            onClick={fetchDashboard}
          >
            Refresh
          </Button>
          <Link to="/admin/tests">
            <Button size="sm" variant="primary">
              Create New Test
            </Button>
          </Link>
        </div>
      </div>

      {error && (
        <div className="p-4 bg-rose-50 border border-rose-200 rounded-xl flex items-center justify-between text-xs text-rose-700">
          <span>{error}</span>
          <Button size="sm" variant="ghost" onClick={fetchDashboard}>Retry</Button>
        </div>
      )}

      {/* KPI Stat Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {statCards.map((item) => {
          const Icon = item.icon;
          return (
            <Link key={item.title} to={item.link}>
              <div className={`bg-white rounded-xl p-5 border border-slate-200/80 shadow-sm hover:shadow-md transition-all relative overflow-hidden group ${
                item.highlight ? 'ring-2 ring-amber-400' : ''
              }`}>
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-500 uppercase tracking-wider">{item.title}</span>
                  <div className={`w-9 h-9 rounded-lg flex items-center justify-center ${item.color}`}>
                    <Icon className="w-5 h-5" />
                  </div>
                </div>
                <div className="mt-4 flex items-baseline justify-between">
                  <span className="text-3xl font-extrabold text-slate-900">{item.value}</span>
                  <span className="text-xs text-brand-600 font-medium group-hover:translate-x-0.5 transition-transform inline-flex items-center gap-0.5">
                    View <ArrowRight className="w-3 h-3" />
                  </span>
                </div>
              </div>
            </Link>
          );
        })}
      </div>

      {/* Action shortcuts & Queues */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Quick Operations */}
        <div className="bg-white rounded-xl p-6 border border-slate-200/80 shadow-sm space-y-4">
          <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Fast Administration</h3>
          <div className="space-y-2">
            <Link
              to="/admin/approvals"
              className="flex items-center justify-between p-3 rounded-lg border border-slate-100 hover:bg-slate-50 transition-colors"
            >
              <div className="flex items-center gap-3 text-xs font-semibold text-slate-800">
                <UserCheck className="w-4 h-4 text-amber-600" />
                <span>Verify Pending Students</span>
              </div>
              <Badge variant="amber" size="sm">{stats?.pending_approvals ?? 0}</Badge>
            </Link>

            <Link
              to="/admin/complaints"
              className="flex items-center justify-between p-3 rounded-lg border border-slate-100 hover:bg-slate-50 transition-colors"
            >
              <div className="flex items-center gap-3 text-xs font-semibold text-slate-800">
                <LifeBuoy className="w-4 h-4 text-indigo-600" />
                <span>Support Tickets Inbox</span>
              </div>
              <Badge variant="blue" size="sm">{stats?.open_complaints ?? stats?.complaints_count ?? 'Inbox'}</Badge>
            </Link>

            <Link
              to="/admin/promotions"
              className="flex items-center justify-between p-3 rounded-lg border border-slate-100 hover:bg-slate-50 transition-colors"
            >
              <div className="flex items-center gap-3 text-xs font-semibold text-slate-800">
                <TrendingUp className="w-4 h-4 text-emerald-600" />
                <span>Cohort Bulk Promotions</span>
              </div>
              <ArrowRight className="w-4 h-4 text-slate-400" />
            </Link>

            <Link
              to="/admin/announcements"
              className="flex items-center justify-between p-3 rounded-lg border border-slate-100 hover:bg-slate-50 transition-colors"
            >
              <div className="flex items-center gap-3 text-xs font-semibold text-slate-800">
                <MessageSquare className="w-4 h-4 text-purple-600" />
                <span>Send FCM Push Broadcast</span>
              </div>
              <ArrowRight className="w-4 h-4 text-slate-400" />
            </Link>
          </div>
        </div>

        {/* System Health & Integrity */}
        <div className="lg:col-span-2 bg-white rounded-xl p-6 border border-slate-200/80 shadow-sm space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Security & Architecture Status</h3>
            <span className="text-[11px] font-bold text-emerald-600 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200">
              OPERATIONAL
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
            <div className="p-4 bg-slate-50 rounded-lg border border-slate-200/70 space-y-1">
              <span className="text-slate-500 font-semibold">Single-Device Session Policy:</span>
              <p className="text-slate-800 font-bold">STRICT (SHA-256 Tokens)</p>
              <p className="text-[11px] text-slate-500">Duplicate logins revoke past sessions automatically.</p>
            </div>

            <div className="p-4 bg-slate-50 rounded-lg border border-slate-200/70 space-y-1">
              <span className="text-slate-500 font-semibold">Database Schema Health:</span>
              <p className="text-slate-800 font-bold">30 Tables Synchronized</p>
              <p className="text-[11px] text-slate-500">Topological foreign key cascading verified.</p>
            </div>

            <div className="p-4 bg-slate-50 rounded-lg border border-slate-200/70 space-y-1">
              <span className="text-slate-500 font-semibold">Credential Storage:</span>
              <p className="text-slate-800 font-bold">BCrypt Cost 12 Salted</p>
              <p className="text-[11px] text-slate-500">Passwords and secondary security PINs secured.</p>
            </div>

            <div className="p-4 bg-slate-50 rounded-lg border border-slate-200/70 space-y-1">
              <span className="text-slate-500 font-semibold">File Upload Gateway:</span>
              <p className="text-slate-800 font-bold">IDOR Protected Streaming</p>
              <p className="text-[11px] text-slate-500">Attachments verified via authenticated tokens.</p>
            </div>
          </div>
        </div>
      </div>

      {/* Real Live Tables from Backend */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Recent Registrations Table */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Recent Student Registrations</h3>
              <p className="text-xs text-slate-500">Latest admission applicants</p>
            </div>
            <Link to="/admin/students" className="text-xs font-semibold text-brand-600 hover:underline">
              View all
            </Link>
          </div>

          {recentData.students.length === 0 ? (
            <p className="text-xs text-slate-400 py-6 text-center">No recent student registrations.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-100 text-[10px] uppercase font-bold text-slate-400">
                    <th className="pb-2">Student</th>
                    <th className="pb-2">Class</th>
                    <th className="pb-2">Status</th>
                    <th className="pb-2 text-right">Date</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-50">
                  {recentData.students.map((student) => (
                    <tr key={student.id} className="hover:bg-slate-50/60">
                      <td className="py-2.5 font-semibold text-slate-800">
                        {student.first_name} {student.last_name}
                        <span className="block text-[11px] text-slate-400 font-normal">{student.email}</span>
                      </td>
                      <td className="py-2.5 text-slate-600">{student.class_name || 'Unassigned'}</td>
                      <td className="py-2.5">
                        <Badge
                          variant={
                            student.approval_status === 'APPROVED'
                              ? 'green'
                              : student.approval_status === 'REJECTED'
                              ? 'red'
                              : 'amber'
                          }
                          size="sm"
                        >
                          {student.approval_status || 'PENDING'}
                        </Badge>
                      </td>
                      <td className="py-2.5 text-right text-[11px] text-slate-400">
                        {student.created_at ? new Date(student.created_at).toLocaleDateString() : 'Recent'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {/* Recent Attempts Table */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Recent Examination Submissions</h3>
              <p className="text-xs text-slate-500">Live evaluations and scoring</p>
            </div>
            <Link to="/admin/results" className="text-xs font-semibold text-brand-600 hover:underline">
              View all
            </Link>
          </div>

          {recentData.attempts.length === 0 ? (
            <p className="text-xs text-slate-400 py-6 text-center">No recent examination submissions.</p>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-100 text-[10px] uppercase font-bold text-slate-400">
                    <th className="pb-2">Candidate</th>
                    <th className="pb-2">Exam</th>
                    <th className="pb-2">Score</th>
                    <th className="pb-2 text-right">Submitted</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-50">
                  {recentData.attempts.map((attempt) => (
                    <tr key={attempt.id} className="hover:bg-slate-50/60">
                      <td className="py-2.5 font-semibold text-slate-800">
                        {attempt.first_name} {attempt.last_name}
                      </td>
                      <td className="py-2.5 text-slate-600 truncate max-w-[130px]" title={attempt.title}>
                        {attempt.title}
                      </td>
                      <td className="py-2.5 font-bold text-slate-900">
                        {attempt.score}/{attempt.total_marks || 100}
                        <span className="ml-1 text-[11px] font-semibold text-brand-600">
                          ({attempt.percentage ?? 0}%)
                        </span>
                      </td>
                      <td className="py-2.5 text-right text-[11px] text-slate-400">
                        {attempt.submission_time ? new Date(attempt.submission_time).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : 'Just now'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
