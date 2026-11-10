import React, { useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  GraduationCap,
  LayoutDashboard,
  FileCheck,
  Award,
  Bell,
  LifeBuoy,
  User,
  LogOut,
  Menu,
  X,
  MessageSquareHeart,
  ChevronDown,
  ShieldCheck
} from 'lucide-react';
import Button from '../common/Button';

export default function StudentLayout() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  const handleLogout = async () => {
    await logout();
    navigate('/login/student');
  };

  const navLinks = [
    { label: 'Dashboard', path: '/student/dashboard', icon: LayoutDashboard },
    { label: 'My Tests', path: '/student/tests', icon: FileCheck },
    { label: 'Results & History', path: '/student/results', icon: Award },
    { label: 'Announcements', path: '/student/announcements', icon: Bell },
    { label: 'Support & Tickets', path: '/student/complaints', icon: LifeBuoy },
    { label: 'My Profile', path: '/student/profile', icon: User },
  ];

  const isLinkActive = (path) => {
    return location.pathname === path || location.pathname.startsWith(`${path}/`);
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col text-slate-800">
      {/* Top Navbar */}
      <header className="sticky top-0 z-40 bg-white border-b border-slate-200/90 shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-16">
            {/* Logo */}
            <div className="flex items-center gap-8">
              <Link to="/student/dashboard" className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-brand-600 to-indigo-600 flex items-center justify-center text-white shadow-md shadow-brand-500/20">
                  <GraduationCap className="w-5 h-5" />
                </div>
                <div>
                  <span className="text-lg font-black tracking-tight text-slate-900">QUIZORA</span>
                  <span className="text-[10px] ml-1.5 px-1.5 py-0.5 rounded bg-brand-50 text-brand-700 border border-brand-200 font-bold">
                    STUDENT
                  </span>
                </div>
              </Link>

              {/* Desktop Nav */}
              <nav className="hidden md:flex items-center gap-1">
                {navLinks.map((item) => {
                  const Icon = item.icon;
                  const active = isLinkActive(item.path);
                  return (
                    <Link
                      key={item.path}
                      to={item.path}
                      className={`inline-flex items-center gap-2 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                        active
                          ? 'text-brand-700 bg-brand-50 font-semibold'
                          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
                      }`}
                    >
                      <Icon className="w-4 h-4 shrink-0" />
                      <span>{item.label}</span>
                    </Link>
                  );
                })}
              </nav>
            </div>

            {/* User Info & Actions */}
            <div className="hidden md:flex items-center gap-3">
              <Link
                to="/student/feedback"
                className="p-2 text-slate-500 hover:text-brand-600 hover:bg-slate-100 rounded-lg transition-colors"
                title="Send Feedback"
              >
                <MessageSquareHeart className="w-5 h-5" />
              </Link>

              <div className="h-4 w-px bg-slate-200" />

              <div className="flex items-center gap-2.5 text-left pl-1">
                <div className="w-8 h-8 rounded-full bg-brand-100 border border-brand-200 text-brand-700 font-bold flex items-center justify-center text-xs">
                  {(user?.first_name?.[0] || 'S').toUpperCase()}
                </div>
                <div className="leading-tight">
                  <p className="text-xs font-semibold text-slate-900">
                    {user?.first_name} {user?.last_name}
                  </p>
                  <p className="text-[10px] text-slate-500 font-medium">
                    {user?.class_name || 'Enrolled Student'}
                  </p>
                </div>
              </div>

              <Button
                variant="ghost"
                size="sm"
                icon={LogOut}
                onClick={handleLogout}
                className="text-slate-500 hover:text-rose-600"
              >
                Sign Out
              </Button>
            </div>

            {/* Mobile trigger */}
            <button
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="md:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
            >
              {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>

        {/* Mobile dropdown */}
        {mobileMenuOpen && (
          <div className="md:hidden border-b border-slate-200 bg-white px-4 pt-2 pb-4 space-y-2">
            <div className="p-3 bg-slate-50 rounded-lg flex items-center justify-between mb-3">
              <div>
                <p className="text-xs font-bold text-slate-900">{user?.first_name} {user?.last_name}</p>
                <p className="text-[11px] text-slate-500">{user?.email}</p>
                <p className="text-[10px] text-brand-600 font-semibold mt-0.5">{user?.class_name}</p>
              </div>
              <Button size="sm" variant="outline" onClick={handleLogout} icon={LogOut}>
                Sign Out
              </Button>
            </div>
            {navLinks.map((item) => {
              const Icon = item.icon;
              const active = isLinkActive(item.path);
              return (
                <Link
                  key={item.path}
                  to={item.path}
                  onClick={() => setMobileMenuOpen(false)}
                  className={`flex items-center gap-3 px-3 py-2.5 rounded-lg text-sm font-medium ${
                    active ? 'bg-brand-50 text-brand-700 font-semibold' : 'text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <Icon className="w-4 h-4" />
                  <span>{item.label}</span>
                </Link>
              );
            })}
          </div>
        )}
      </header>

      {/* Main Content Area */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        <Outlet />
      </main>

      {/* Student Footer */}
      <footer className="border-t border-slate-200 bg-white py-4 text-center text-xs text-slate-500">
        <div className="max-w-7xl mx-auto px-4 flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>Quizora 2.0 Student Portal — Session Verified</span>
          <span className="flex items-center gap-1.5 text-emerald-600 font-medium">
            <ShieldCheck className="w-3.5 h-3.5" /> Single-Device Active
          </span>
        </div>
      </footer>
    </div>
  );
}
