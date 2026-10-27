import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { 
  FileCheck, 
  Award, 
  Clock, 
  CheckCircle2, 
  ArrowRight, 
  Bell, 
  ShieldCheck, 
  AlertCircle,
  Loader2,
  Calendar
} from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { useAuth } from '../../context/AuthContext';
import { studentApi } from '../../services/api/student';

export default function StudentDashboardPage() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    studentApi.getDashboard()
      .then((res) => setData(res))
      .catch((err) => setError(err.message || 'Failed to load dashboard.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center space-y-2">
        <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
        <p className="text-xs text-slate-500">Loading your academic dashboard...</p>
      </div>
    );
  }

  const stats = data?.stats || {};
  const upcomingTests = data?.upcoming_tests || data?.assigned_tests || [];
  const recentAttempts = data?.recent_attempts || [];

  return (
    <div className="space-y-8">
      {/* Welcome Banner */}
      <div className="bg-gradient-to-r from-brand-700 via-indigo-700 to-brand-900 rounded-2xl p-6 sm:p-8 text-white shadow-lg flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6">
        <div className="space-y-2">
          <div className="inline-flex items-center gap-2 px-2.5 py-1 rounded-full bg-white/10 text-brand-100 text-[11px] font-semibold backdrop-blur-sm">
            <ShieldCheck className="w-3.5 h-3.5" /> Enrolled Class: {user?.class_name || 'Standard Cohort'}
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
            Welcome back, {user?.first_name || 'Student'}!
          </h1>
          <p className="text-xs text-brand-100/90 max-w-xl leading-relaxed">
            Ready to undertake your scheduled assessments? Make sure you have a reliable network connection before starting an exam.
          </p>
        </div>

        <Link to="/student/tests" className="shrink-0">
          <Button size="md" variant="dark" className="bg-white text-brand-900 hover:bg-slate-100 font-bold shadow-md">
            View Assigned Tests
          </Button>
        </Link>
      </div>

      {/* Active In-Progress Assessment Banner */}
      {data?.active_test && (
        <div className="bg-amber-50 border-2 border-amber-300 rounded-2xl p-5 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 shadow-sm">
          <div className="space-y-1">
            <span className="text-[10px] font-black uppercase tracking-wider text-amber-800 bg-amber-200/80 px-2.5 py-0.5 rounded-full">
              In-Progress Examination
            </span>
            <h3 className="text-base font-bold text-amber-950">
              {data.active_test.title} ({data.active_test.subject})
            </h3>
            <p className="text-xs text-amber-800">
              You have an active examination session with an authoritative server deadline. Resume to submit before time expires.
            </p>
          </div>
          <Link to={`/student/tests/${data.active_test.test_id}/take`} className="shrink-0">
            <Button size="sm" variant="primary" className="bg-amber-600 hover:bg-amber-700 text-white font-bold">
              Resume Examination
            </Button>
          </Link>
        </div>
      )}

      {/* KPI Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="bg-white rounded-xl p-5 border border-slate-200/80 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Completed Tests</p>
            <p className="text-3xl font-extrabold text-slate-900 mt-2">
              {stats.completed_tests_count ?? stats.completed_tests ?? 0}
            </p>
          </div>
          <div className="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <CheckCircle2 className="w-6 h-6" />
          </div>
        </div>

        <div className="bg-white rounded-xl p-5 border border-slate-200/80 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Available Tests</p>
            <p className="text-3xl font-extrabold text-slate-900 mt-2">
              {stats.available_tests_count ?? stats.pending_tests ?? upcomingTests.length}
            </p>
          </div>
          <div className="w-12 h-12 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
            <Clock className="w-6 h-6" />
          </div>
        </div>

        <div className="bg-white rounded-xl p-5 border border-slate-200/80 shadow-sm flex items-center justify-between">
          <div>
            <p className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Unread Alerts</p>
            <p className="text-3xl font-extrabold text-brand-600 mt-2">
              {stats.unread_notifications ?? 0}
            </p>
          </div>
          <div className="w-12 h-12 rounded-xl bg-indigo-50 text-brand-600 flex items-center justify-center">
            <Bell className="w-6 h-6" />
          </div>
        </div>
      </div>

      {/* Upcoming & Recent Sections */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Upcoming Assessments */}
        <div className="bg-white rounded-xl border border-slate-200/80 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Upcoming Assessments</h3>
            <Link to="/student/tests" className="text-xs font-semibold text-brand-600 hover:underline">
              View All
            </Link>
          </div>

          {upcomingTests.length === 0 ? (
            <div className="py-8 text-center text-xs text-slate-400">
              No pending examinations assigned to your class right now.
            </div>
          ) : (
            <div className="space-y-3">
              {upcomingTests.slice(0, 3).map((test) => (
                <div
                  key={test.id}
                  className="p-3.5 rounded-xl border border-slate-100 hover:border-brand-300 bg-slate-50/50 flex items-center justify-between transition-colors"
                >
                  <div className="space-y-1">
                    <h4 className="text-xs font-bold text-slate-900">{test.title}</h4>
                    <p className="text-[11px] text-slate-500">{test.subject} • {test.duration_minutes} Minutes</p>
                  </div>
                  <Link to={`/student/tests/${test.id}/take`}>
                    <Button size="sm" variant="primary">
                      Take Test
                    </Button>
                  </Link>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Attempts */}
        <div className="bg-white rounded-xl border border-slate-200/80 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">Recent Test Attempts</h3>
            <Link to="/student/results" className="text-xs font-semibold text-brand-600 hover:underline">
              All Results
            </Link>
          </div>

          {recentAttempts.length === 0 ? (
            <div className="py-8 text-center text-xs text-slate-400">
              You haven't completed any assessments yet.
            </div>
          ) : (
            <div className="space-y-3">
              {recentAttempts.slice(0, 3).map((attempt, idx) => (
                <div
                  key={idx}
                  className="p-3.5 rounded-xl border border-slate-100 bg-slate-50/50 flex items-center justify-between"
                >
                  <div className="space-y-0.5">
                    <h4 className="text-xs font-bold text-slate-900">{attempt.title || attempt.test_title}</h4>
                    <p className="text-[11px] text-slate-400">
                      {attempt.subject ? `${attempt.subject} • ` : ''}
                      {attempt.submission_time || attempt.submitted_at || attempt.created_at || 'Completed'}
                    </p>
                  </div>
                  <div className="text-right">
                    {attempt.is_result_published ? (
                      <span className="text-sm font-black text-brand-600">
                        {attempt.score !== null ? `${attempt.score} pts` : `${attempt.percentage}%`}
                      </span>
                    ) : (
                      <span className="text-[10px] font-semibold text-amber-700 bg-amber-50 px-2 py-0.5 rounded border border-amber-200">
                        Under Review
                      </span>
                    )}
                    <Badge variant={attempt.status === 'TIMED_OUT' ? 'amber' : 'green'} size="sm" className="block mt-1">
                      {attempt.status || 'SUBMITTED'}
                    </Badge>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
