import React, { useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { 
  GraduationCap, 
  Menu, 
  X, 
  ChevronRight, 
  ShieldCheck, 
  Smartphone, 
  Lock, 
  UserCheck, 
  HelpCircle,
  LogIn,
  AlertCircle
} from 'lucide-react';
import Button from '../common/Button';
import Modal from '../common/Modal';

export default function PublicLayout() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated, isAdmin, isStudent, sessionExpiredMessage, dismissSessionExpired } = useAuth();

  const navLinks = [
    { label: 'Home', path: '/' },
    { label: 'Features', path: '/features' },
    { label: 'How It Works', path: '/how-it-works' },
    { label: 'FAQ', path: '/faq' },
    { label: 'About', path: '/about' },
    { label: 'Contact', path: '/contact' },
    { label: 'Mobile App', path: '/app', highlight: true },
  ];

  const isActive = (path) => {
    if (path === '/') return location.pathname === '/';
    return location.pathname.startsWith(path);
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-800">
      {/* Session Expired Alert Modal */}
      <Modal
        isOpen={!!sessionExpiredMessage}
        onClose={dismissSessionExpired}
        title="Session Expired"
      >
        <div className="space-y-4">
          <div className="p-4 bg-amber-50 border border-amber-200 rounded-xl flex items-start gap-3">
            <AlertCircle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
            <div className="text-sm text-amber-800">
              <p className="font-semibold">Notice</p>
              <p className="mt-0.5">{sessionExpiredMessage}</p>
            </div>
          </div>
          <div className="flex justify-end gap-3">
            <Button
              variant="primary"
              onClick={() => {
                dismissSessionExpired();
                navigate('/login');
              }}
            >
              Sign In Again
            </Button>
          </div>
        </div>
      </Modal>

      {/* Top Banner */}
      <div className="bg-navy-950 text-slate-300 text-xs py-2 px-4 border-b border-slate-800">
        <div className="max-w-7xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
            <span className="font-medium text-slate-200">Quizora 2.0 Academic Engine Active</span>
            <span className="hidden md:inline text-slate-400">— Zero-trust, single-device session integrity</span>
          </div>
          <div className="flex items-center gap-4 text-slate-400">
            <Link to="/app" className="hover:text-white transition-colors flex items-center gap-1">
              <Smartphone className="w-3.5 h-3.5" /> Android APK
            </Link>
            <span className="text-slate-700">|</span>
            <Link to="/login/admin" className="hover:text-indigo-300 transition-colors flex items-center gap-1">
              <Lock className="w-3 h-3" /> Admin Gateway
            </Link>
          </div>
        </div>
      </div>

      {/* Main Navbar */}
      <header className="sticky top-0 z-40 bg-white/90 backdrop-blur-md border-b border-slate-200/80">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between h-16">
            {/* Logo */}
            <Link to="/" className="flex items-center gap-2.5 group">
              <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-brand-700 to-indigo-500 flex items-center justify-center text-white shadow-md shadow-brand-500/20 group-hover:scale-105 transition-transform">
                <GraduationCap className="w-6 h-6" />
              </div>
              <div>
                <span className="text-xl font-black tracking-tight text-slate-900 flex items-center gap-1">
                  QUIZORA <span className="text-xs px-1.5 py-0.5 rounded bg-brand-50 text-brand-700 border border-brand-200 font-bold">2.0</span>
                </span>
                <span className="hidden sm:block text-[10px] uppercase font-bold tracking-widest text-slate-400">Institutional Testing</span>
              </div>
            </Link>

            {/* Desktop Navigation */}
            <nav className="hidden lg:flex items-center gap-1">
              {navLinks.map((item) => (
                <Link
                  key={item.path}
                  to={item.path}
                  className={`px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                    isActive(item.path)
                      ? 'text-brand-600 bg-brand-50/70 font-semibold'
                      : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
                  }`}
                >
                  {item.label}
                </Link>
              ))}
            </nav>

            {/* Auth Action Buttons */}
            <div className="hidden sm:flex items-center gap-2.5">
              {isAuthenticated && isAdmin ? (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => navigate('/admin')}
                >
                  Enter Admin Console
                </Button>
              ) : isAuthenticated && isStudent ? (
                <Button
                  variant="primary"
                  size="sm"
                  onClick={() => navigate('/student/dashboard')}
                >
                  Student Dashboard
                </Button>
              ) : (
                <>
                  <Link to="/login/student">
                    <Button variant="ghost" size="sm" icon={GraduationCap}>
                      Student Sign In
                    </Button>
                  </Link>
                  <Link to="/login/admin">
                    <Button variant="ghost" size="sm" icon={Lock}>
                      Admin
                    </Button>
                  </Link>
                  <Link to="/register">
                    <Button variant="primary" size="sm">
                      Register
                    </Button>
                  </Link>
                </>
              )}
            </div>

            {/* Mobile menu trigger */}
            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:text-slate-900 hover:bg-slate-100"
            >
              {mobileMenuOpen ? <X className="w-6 h-6" /> : <Menu className="w-6 h-6" />}
            </button>
          </div>
        </div>

        {/* Mobile menu dropdown */}
        {mobileMenuOpen && (
          <div className="lg:hidden border-b border-slate-200 bg-white px-4 pt-2 pb-6 space-y-3 shadow-xl">
            <div className="space-y-1">
              {navLinks.map((item) => (
                <Link
                  key={item.path}
                  to={item.path}
                  onClick={() => setMobileMenuOpen(false)}
                  className={`block px-3 py-2 rounded-lg text-base font-medium ${
                    isActive(item.path)
                      ? 'text-brand-600 bg-brand-50 font-semibold'
                      : 'text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  {item.label}
                </Link>
              ))}
            </div>
            <div className="pt-3 border-t border-slate-100 flex flex-col gap-2">
              {isAuthenticated && isAdmin ? (
                <Button
                  variant="primary"
                  className="w-full"
                  onClick={() => {
                    setMobileMenuOpen(false);
                    navigate('/admin');
                  }}
                >
                  Go to Admin Console
                </Button>
              ) : isAuthenticated && isStudent ? (
                <Button
                  variant="primary"
                  className="w-full"
                  onClick={() => {
                    setMobileMenuOpen(false);
                    navigate('/student/dashboard');
                  }}
                >
                  Student Dashboard
                </Button>
              ) : (
                <>
                  <Link to="/login/student" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="primary" className="w-full">
                      Student Sign In
                    </Button>
                  </Link>
                  <Link to="/login/admin" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="outline" className="w-full">
                      Admin Sign In
                    </Button>
                  </Link>
                  <Link to="/register" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="ghost" size="sm" className="w-full text-slate-700">
                      Register Student
                    </Button>
                  </Link>
                  <Link to="/forgot-password" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="ghost" size="sm" className="w-full text-slate-500">
                      Recover Password / PIN
                    </Button>
                  </Link>
                </>
              )}
            </div>
          </div>
        )}
      </header>

      {/* Main Outlet */}
      <main className="flex-1">
        <Outlet />
      </main>

      {/* Footer */}
      <footer className="bg-navy-900 text-slate-400 text-sm border-t border-slate-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 lg:py-16">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-8 lg:gap-12">
            {/* Brand column */}
            <div className="lg:col-span-2 space-y-4">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-brand-600 to-indigo-500 flex items-center justify-center text-white shadow-md">
                  <GraduationCap className="w-5 h-5" />
                </div>
                <span className="text-xl font-bold tracking-tight text-white">QUIZORA 2.0</span>
              </div>
              <p className="text-slate-400 text-sm leading-relaxed max-w-sm">
                Next-generation institutional assessment, automated scoring, real-time analytics, and secure examination infrastructure.
              </p>
              <div className="flex items-center gap-3 pt-2 text-xs text-slate-400">
                <span className="inline-flex items-center gap-1 text-emerald-400 bg-emerald-950/60 border border-emerald-800 px-2 py-1 rounded">
                  <ShieldCheck className="w-3.5 h-3.5" /> High-Consequence Anti-Cheat
                </span>
                <span className="inline-flex items-center gap-1 text-indigo-400 bg-indigo-950/60 border border-indigo-800 px-2 py-1 rounded">
                  <Smartphone className="w-3.5 h-3.5" /> Native Android 2.0
                </span>
              </div>
            </div>

            {/* Platform links */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Platform</h4>
              <ul className="space-y-2">
                <li><Link to="/features" className="hover:text-white transition-colors">Assessment Features</Link></li>
                <li><Link to="/how-it-works" className="hover:text-white transition-colors">Evaluation Workflow</Link></li>
                <li><Link to="/app" className="hover:text-white transition-colors">Android Mobile App</Link></li>
                <li><Link to="/login" className="hover:text-white transition-colors">Portal Selector</Link></li>
              </ul>
            </div>

            {/* Portals & Access */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Access & Support</h4>
              <ul className="space-y-2">
                <li><Link to="/register" className="hover:text-white transition-colors">Student Registration</Link></li>
                <li><Link to="/forgot-password" className="hover:text-white transition-colors">Recover Password / PIN</Link></li>
                <li><Link to="/login/admin" className="hover:text-white transition-colors">Admin Gateway</Link></li>
                <li><Link to="/app" className="hover:text-white transition-colors">Android Mobile App</Link></li>
              </ul>
            </div>

            {/* Legal & Compliance */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Compliance</h4>
              <ul className="space-y-2">
                <li><Link to="/privacy" className="hover:text-white transition-colors">Privacy Policy</Link></li>
                <li><Link to="/terms" className="hover:text-white transition-colors">Terms of Service</Link></li>
                <li><Link to="/contact" className="hover:text-white transition-colors">Institutional Contact</Link></li>
              </ul>
            </div>
          </div>

          <div className="mt-12 pt-8 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
            <p>© {new Date().getFullYear()} Quizora 2.0. Built for institutional excellence.</p>
            <p className="flex items-center gap-2">
              <span>Single-Device Session Enforcement</span>
              <span>•</span>
              <span>BCrypt 12 Security</span>
            </p>
          </div>
        </div>
      </footer>
    </div>
  );
}
