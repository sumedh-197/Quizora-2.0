import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  LayoutDashboard,
  Users,
  UserCheck,
  FileEdit,
  BookOpen,
  Layers,
  TrendingUp,
  FileText,
  BarChart3,
  MessageSquareWarning,
  MessageSquareHeart,
  Megaphone,
  HelpCircle,
  Settings,
  LogOut,
  Menu,
  X,
  ShieldCheck,
  ExternalLink,
} from 'lucide-react';

const NAV_GROUPS = [
  {
    label: 'Overview',
    items: [
      { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    ],
  },
  {
    label: 'Academics & Users',
    items: [
      { to: '/admin/students', label: 'Students Directory', icon: Users },
      { to: '/admin/approvals', label: 'Student Approvals', icon: UserCheck },
      { to: '/admin/profile-requests', label: 'Profile Requests', icon: FileEdit },
      { to: '/admin/classes', label: 'Classes & Batches', icon: BookOpen },
      { to: '/admin/groups', label: 'Student Groups', icon: Layers },
      { to: '/admin/promotions', label: 'Academic Promotions', icon: TrendingUp },
    ],
  },
  {
    label: 'Assessments',
    items: [
      { to: '/admin/tests', label: 'Exams & Tests', icon: FileText },
      { to: '/admin/results', label: 'Evaluation & Results', icon: BarChart3 },
    ],
  },
  {
    label: 'Support & Comms',
    items: [
      { to: '/admin/complaints', label: 'Helpdesk Inbox', icon: MessageSquareWarning },
      { to: '/admin/feedback', label: 'Student Feedback', icon: MessageSquareHeart },
      { to: '/admin/announcements', label: 'Announcements', icon: Megaphone },
      { to: '/admin/help', label: 'Help Center CMS', icon: HelpCircle },
      { to: '/admin/settings', label: 'Admin Settings', icon: Settings },
    ],
  },
];

export default function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login/admin', { replace: true });
  };

  const SidebarContent = () => (
    <div className="flex flex-col h-full bg-navy-950 text-slate-300">
      <div className="px-5 py-5 border-b border-slate-800/80 flex items-center justify-between">
        <Link to="/admin/dashboard" className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-brand-600 to-indigo-500 flex items-center justify-center text-white shadow-md">
            <ShieldCheck className="w-5 h-5" />
          </div>
          <div>
            <span className="text-base font-extrabold text-white tracking-tight block leading-none">QUIZORA</span>
            <span className="text-[10px] font-bold uppercase tracking-widest text-indigo-400">Admin Console</span>
          </div>
        </Link>
        <button
          type="button"
          onClick={() => setSidebarOpen(false)}
          className="lg:hidden p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-6">
        {NAV_GROUPS.map((group) => (
          <div key={group.label}>
            <p className="px-3 mb-2 text-[10px] font-bold uppercase tracking-widest text-slate-500">
              {group.label}
            </p>
            <div className="space-y-1">
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={() => setSidebarOpen(false)}
                    className={({ isActive }) =>
                      `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                        isActive
                          ? 'bg-brand-600 text-white shadow-sm shadow-brand-600/30'
                          : 'text-slate-400 hover:text-white hover:bg-slate-800/70'
                      }`
                    }
                  >
                    <Icon className="w-4 h-4 shrink-0" />
                    <span className="truncate">{item.label}</span>
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="p-4 border-t border-slate-800/80 space-y-3">
        <Link
          to="/"
          className="flex items-center justify-between px-3 py-2 rounded-xl text-xs font-medium text-slate-400 hover:text-white hover:bg-slate-800/70 transition-colors"
        >
          <span>Public Portal</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </Link>
        <div className="flex items-center gap-3 px-2 py-1.5">
          <div className="w-9 h-9 rounded-full bg-brand-600/20 border border-brand-500/40 flex items-center justify-center text-brand-300 font-bold text-sm shrink-0">
            {(user?.first_name?.[0] || 'A').toUpperCase()}
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs font-bold text-white truncate">
              {user?.first_name ? `${user.first_name} ${user.last_name || ''}` : 'Administrator'}
            </p>
            <p className="text-[11px] text-slate-400 truncate">{user?.email || 'admin@quizora'}</p>
          </div>
        </div>
        <button
          type="button"
          onClick={handleLogout}
          className="w-full flex items-center justify-center gap-2 px-3 py-2 rounded-xl text-xs font-semibold text-rose-300 bg-rose-950/40 hover:bg-rose-900/50 border border-rose-900/50 transition-colors"
        >
          <LogOut className="w-3.5 h-3.5" />
          Sign Out
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen flex bg-slate-50">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:block w-64 shrink-0 sticky top-0 h-screen">
        <SidebarContent />
      </aside>

      {/* Mobile Sidebar */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div className="fixed inset-0 bg-slate-900/60 backdrop-blur-sm" onClick={() => setSidebarOpen(false)} />
          <aside className="relative w-72 max-w-[85vw] h-full z-10 shadow-2xl">
            <SidebarContent />
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 bg-white/90 backdrop-blur-md border-b border-slate-200 px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="hidden sm:flex items-center gap-2 text-xs text-slate-500">
              <span className="w-2 h-2 rounded-full bg-emerald-500" />
              <span className="font-semibold text-slate-700">Institutional Administration</span>
            </div>
          </div>

          <div className="flex items-center gap-3">
            <Link
              to="/admin/tests"
              className="px-3 py-1.5 rounded-lg bg-brand-50 text-brand-700 hover:bg-brand-100 text-xs font-semibold transition-colors"
            >
              Manage Tests
            </Link>
            <Link
              to="/admin/settings"
              className="p-2 rounded-lg text-slate-500 hover:text-slate-800 hover:bg-slate-100 transition-colors"
              title="Admin Settings"
            >
              <Settings className="w-4 h-4" />
            </Link>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
