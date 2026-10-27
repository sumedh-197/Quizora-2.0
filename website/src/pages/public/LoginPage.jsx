import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Shield, GraduationCap, ArrowRight, Smartphone, Lock, UserCheck } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { isAuthenticated, isAdmin } = useAuth();
  const navigate = useNavigate();

  if (isAuthenticated) {
    navigate(isAdmin ? '/admin' : '/student', { replace: true });
    return null;
  }

  return (
    <div className="max-w-4xl mx-auto px-4 py-16 sm:py-24 space-y-12">
      <div className="text-center space-y-3 max-w-xl mx-auto">
        <Badge variant="blue">Quizora Access Gateway</Badge>
        <h1 className="text-3xl sm:text-4xl font-extrabold text-slate-900 tracking-tight">
          Select Your Portal
        </h1>
        <p className="text-slate-600 text-sm leading-relaxed">
          Please select your academic role to proceed to the appropriate authentication portal.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
        {/* Student Portal Card */}
        <div className="bg-white rounded-2xl p-8 border border-slate-200/90 shadow-sm hover:shadow-md transition-all flex flex-col justify-between space-y-6 group">
          <div className="space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center group-hover:scale-105 transition-transform">
              <GraduationCap className="w-8 h-8" />
            </div>
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-brand-600">Enrolled Students</span>
              <h2 className="text-2xl font-bold text-slate-900 mt-1">Student Portal</h2>
              <p className="text-xs text-slate-500 mt-2 leading-relaxed">
                Take assigned tests, review instant or released scores, monitor academic notifications, and communicate with academic support.
              </p>
            </div>
          </div>

          <div className="space-y-3 pt-4 border-t border-slate-100">
            <Link to="/login/student" className="block">
              <Button size="md" variant="primary" icon={ArrowRight} iconPosition="right" className="w-full">
                Sign In as Student
              </Button>
            </Link>
            <p className="text-center text-xs text-slate-500">
              Not registered yet?{' '}
              <Link to="/register" className="text-brand-600 font-semibold hover:underline">
                Create student account
              </Link>
            </p>
          </div>
        </div>

        {/* Administrator Portal Card */}
        <div className="bg-white rounded-2xl p-8 border border-slate-200/90 shadow-sm hover:shadow-md transition-all flex flex-col justify-between space-y-6 group">
          <div className="space-y-4">
            <div className="w-14 h-14 rounded-2xl bg-navy-900 text-white flex items-center justify-center group-hover:scale-105 transition-transform">
              <Shield className="w-7 h-7 text-indigo-400" />
            </div>
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Faculty & Staff</span>
              <h2 className="text-2xl font-bold text-slate-900 mt-1">Administrator Console</h2>
              <p className="text-xs text-slate-500 mt-2 leading-relaxed">
                Author and publish examinations, manage student rosters, approve admissions, resolve helpdesk tickets, and oversee cohort promotions.
              </p>
            </div>
          </div>

          <div className="space-y-3 pt-4 border-t border-slate-100">
            <Link to="/login/admin" className="block">
              <Button size="md" variant="dark" icon={Lock} className="w-full bg-slate-900 hover:bg-black">
                Administrator Sign In
              </Button>
            </Link>
            <p className="text-center text-xs text-slate-400">
              Restricted to authorized staff with RBAC credentials.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
