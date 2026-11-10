import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { GraduationCap, ShieldCheck, Lock, UserCheck, ArrowRight, Smartphone, Sparkles } from 'lucide-react';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { isAuthenticated, isAdmin, isStudent } = useAuth();
  const navigate = useNavigate();

  if (isAuthenticated) {
    if (isAdmin) {
      navigate('/admin', { replace: true });
      return null;
    }
    if (isStudent) {
      navigate('/student/dashboard', { replace: true });
      return null;
    }
  }

  return (
    <div className="min-h-[75vh] flex flex-col justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-4xl mx-auto w-full space-y-8">
        <div className="text-center space-y-3">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-brand-50 border border-brand-200 text-brand-700 text-xs font-semibold">
            <Sparkles className="w-3.5 h-3.5" /> Select Assessment Portal
          </div>
          <h1 className="text-3xl sm:text-4xl font-extrabold text-slate-900 tracking-tight">
            Sign In to Quizora 2.0
          </h1>
          <p className="text-sm text-slate-600 max-w-lg mx-auto">
            Choose your authorized institutional portal to access examinations, grading consoles, and analytics.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-4">
          {/* Student Portal Card */}
          <div className="bg-white rounded-2xl border border-slate-200 p-8 shadow-sm hover:shadow-md hover:border-brand-300 transition-all flex flex-col justify-between group">
            <div className="space-y-4">
              <div className="w-12 h-12 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center group-hover:bg-brand-600 group-hover:text-white transition-colors">
                <GraduationCap className="w-6 h-6" />
              </div>
              <div>
                <span className="text-[11px] font-bold uppercase tracking-wider text-brand-600">Candidate Access</span>
                <h2 className="text-xl font-bold text-slate-900 mt-0.5">Student Portal</h2>
              </div>
              <p className="text-xs text-slate-600 leading-relaxed">
                Undertake assigned examinations, view instant scorecards and feedback, submit inquiries, and manage your student profile. Supports both password and security PIN quick-login.
              </p>
            </div>

            <div className="pt-6 border-t border-slate-100 mt-6 space-y-3">
              <Link to="/login/student" className="block">
                <Button variant="primary" icon={ArrowRight} iconPosition="right" className="w-full">
                  Sign In as Student
                </Button>
              </Link>
              <div className="flex items-center justify-between text-xs text-slate-500 pt-1">
                <Link to="/register" className="text-brand-600 font-medium hover:underline">
                  New Student? Register here
                </Link>
                <Link to="/forgot-password" className="hover:underline">
                  Forgot PIN?
                </Link>
              </div>
            </div>
          </div>

          {/* Admin Gateway Card */}
          <div className="bg-white rounded-2xl border border-slate-200 p-8 shadow-sm hover:shadow-md hover:border-indigo-300 transition-all flex flex-col justify-between group">
            <div className="space-y-4">
              <div className="w-12 h-12 rounded-xl bg-indigo-50 text-indigo-600 flex items-center justify-center group-hover:bg-indigo-600 group-hover:text-white transition-colors">
                <Lock className="w-6 h-6" />
              </div>
              <div>
                <span className="text-[11px] font-bold uppercase tracking-wider text-indigo-600">Institutional Faculty</span>
                <h2 className="text-xl font-bold text-slate-900 mt-0.5">Administrator Console</h2>
              </div>
              <p className="text-xs text-slate-600 leading-relaxed">
                Oversee questions, schedule examinations, approve student enrollments, broadcast announcements, review student complaints, and analyze class performance metrics.
              </p>
            </div>

            <div className="pt-6 border-t border-slate-100 mt-6 space-y-3">
              <Link to="/login/admin" className="block">
                <Button variant="outline" icon={ArrowRight} iconPosition="right" className="w-full bg-slate-50 hover:bg-slate-100">
                  Enter Admin Console
                </Button>
              </Link>
              <p className="text-center text-xs text-slate-400">
                Restricted to institutional administrators and faculty
              </p>
            </div>
          </div>
        </div>

        {/* Anti-cheat & Security Notice */}
        <div className="p-4 bg-slate-100/80 rounded-xl border border-slate-200 flex items-center justify-between flex-wrap gap-4 text-xs text-slate-600">
          <span className="flex items-center gap-2 font-medium">
            <ShieldCheck className="w-4 h-4 text-emerald-600" /> Single-device active session enforcement is active for all logins.
          </span>
          <Link to="/app" className="text-brand-600 font-semibold hover:underline flex items-center gap-1">
            <Smartphone className="w-3.5 h-3.5" /> Mobile Companion App Info
          </Link>
        </div>
      </div>
    </div>
  );
}
