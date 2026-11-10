import React, { useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  GraduationCap,
  LayoutDashboard,
  Users,
  UserCheck,
  UserCog,
  BookOpen,
  FolderTree,
  TrendingUp,
  FileText,
  CheckCircle2,
  LifeBuoy,
  MessageSquare,
  Bell,
  HelpCircle,
  Settings,
  LogOut,
  ChevronLeft,
  ChevronRight,
  Menu,
  Shield,
  ExternalLink,
  ChevronDown
} from 'lucide-react';
import Button from '../common/Button';

export default function AdminLayout() {
  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  const handleLogout = async () => {
    await logout();
    navigate('/login/admin');
  };

  const navGroups = [
    {
      title: 'Overview',
      items: [
        { label: 'Dashboard', path: '/admin/dashboard', icon: LayoutDashboard },
      ],
    },
    {
      title: 'Academic & Users',
      items: [
        { label: 'Student Directory', path: '/admin/students', icon: Users },
        { label: 'Pending Approvals', path: '/admin/approvals', icon: UserCheck },
        { label: 'Profile Requests', path: '/admin/profile-requests', icon: UserCog },
        { label: 'Classes & Batches', path: '/admin/classes', icon: BookOpen },
        { label: 'Student Groups', path: '/admin/groups', icon: FolderTree },
        { label: 'Class Promotions', path: '/admin/promotions', icon: TrendingUp },
      ],
    },
    {
      title: 'Assessments',
      items: [
        { label: 'Tests Management', path: '/admin/tests', icon: FileText },
        { label: 'Results & Releases', path: '/admin/results', icon: CheckCircle2 },
      ],
    },
    {
      title: 'Support & Outreach',
      items: [
        { label: 'Complaints Inbox', path: '/admin/complaints', icon: LifeBuoy },
        { label: 'Student Feedback', path: '/admin/feedback', icon: MessageSquare },
        { label: 'Announcements', path: '/admin/announcements', icon: Bell },
        { label: 'Help & Knowledge', path: '/admin/help', icon: HelpCircle },
      ],
    },
    {
      title: 'System',
      items: [
        { label: 'Admin Settings', path: '/admin/settings', icon: Settings },
      ],
    },
  ];

  const isLinkActive = (path) => {
    return location.pathname === path || location.pathname.startsWith(`${path}/`);
  };

  return (
    <div className="min-h-screen bg-slate-100 flex text-slate-800">
      {/* Mobile Backdrop */}
      {mobileOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-900/60 lg:hidden"
          onClick={() => setMobileOpen(false)}
        />
      )}

      {/* Sidebar */}
      <aside
        className={`fixed lg:sticky top-0 h-screen z-50 flex flex-col bg-navy-950 text-slate-300 border-r border-slate-800 transition-all duration-300 shrink-0 ${
          collapsed ? 'w-20' : 'w-64'
        } ${mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}`}
      >
        {/* Brand Header */}
        <div className="h-16 flex items-center justify-between px-4 border-b border-slate-800">
          <Link to="/admin/dashboard" className="flex items-center gap-3 overflow-hidden">
            <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-brand-600 to-indigo-500 flex items-center justify-center text-white shrink-0 shadow-md">
              <Shield className="w-5 h-5" />
            </div>
            {!collapsed && (
              <div className="truncate">
                <span className="text-base font-bold text-white tracking-tight">QUIZORA</span>
                <span className="text-[10px] ml-1.5 px-1.5 py-0.5 rounded bg-brand-900 text-brand-300 border border-brand-700 font-bold">
                  ADMIN
                </span>
              </div>
            )}
          </Link>
          <button
            onClick={() => setCollapsed(!collapsed)}
            className="hidden lg:flex p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          >
            {collapsed ? <ChevronRight className="w-4 h-4" /> : <ChevronLeft className="w-4 h-4" />}
          </button>
        </div>

        {/* Navigation list */}
        <div className="flex-1 overflow-y-auto px-3 py-4 space-y-6">
          {navGroups.map((group) => (
            <div key={group.title}>
              {!collapsed && (
                <p className="px-3 text-[10px] font-bold uppercase tracking-wider text-slate-500 mb-2">
                  {group.title}
                </p>
              )}
              <div className="space-y-1">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  const active = isLinkActive(item.path);
                  return (
                    <Link
                      key={item.path}
                      to={item.path}
                      onClick={() => setMobileOpen(false)}
                      title={collapsed ? item.label : undefined}
                      className={`flex items-center gap-3 px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                        active
                          ? 'bg-brand-600 text-white shadow-sm'
                          : 'text-slate-400 hover:text-white hover:bg-slate-800/60'
                      } ${collapsed ? 'justify-center px-0' : ''}`}
                    >
                      <Icon className="w-4 h-4 shrink-0" />
                      {!collapsed && <span className="truncate">{item.label}</span>}
                    </Link>
                  );
                })}
              </div>
            </div>
          ))}
        </div>

        {/* Current user badge & Logout */}
        <div className="p-3 border-t border-slate-800 bg-navy-900/50">
          <div className={`flex items-center ${collapsed ? 'justify-center' : 'justify-between'} gap-2`}>
            {!collapsed && (
              <div className="truncate">
                <p className="text-xs font-semibold text-white truncate">
                  {user?.first_name || 'Administrator'} {user?.last_name || ''}
                </p>
                <p className="text-[10px] text-slate-400 truncate">{user?.email}</p>
              </div>
            )}
            <button
              onClick={handleLogout}
              title="Sign Out"
              className="p-2 rounded-lg text-slate-400 hover:text-rose-400 hover:bg-slate-800 transition-colors"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </div>
      </aside>

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Header */}
        <header className="h-16 bg-white border-b border-slate-200 sticky top-0 z-30 flex items-center justify-between px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setMobileOpen(true)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2 text-xs font-medium text-slate-500">
              <span className="text-slate-400">Admin Console</span>
              <span>/</span>
              <span className="text-slate-800 font-semibold capitalize">
                {location.pathname.replace('/admin/', '').replace('/', ' ') || 'Dashboard'}
              </span>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <Link
              to="/"
              target="_blank"
              className="hidden sm:inline-flex items-center gap-1.5 text-xs font-medium text-slate-500 hover:text-brand-600 transition-colors"
            >
              <span>Public Site</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </Link>

            <div className="h-4 w-px bg-slate-200 hidden sm:block" />

            <div className="flex items-center gap-2">
              <div className="w-8 h-8 rounded-full bg-brand-100 text-brand-700 font-bold flex items-center justify-center text-xs">
                {(user?.first_name?.[0] || 'A').toUpperCase()}
              </div>
              <span className="text-xs font-semibold text-slate-700 hidden md:inline">
                {user?.first_name || 'Admin'}
              </span>
            </div>
          </div>
        </header>

        {/* Page Content */}
        <main className="flex-1 p-4 sm:p-6 lg:p-8 overflow-y-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
