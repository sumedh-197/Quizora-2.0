import React, { useEffect, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  GraduationCap,
  Menu,
  X,
  ShieldCheck,
  Smartphone,
  Lock,
  AlertCircle,
} from 'lucide-react';
import Button from '../common/Button';
import Modal from '../common/Modal';
import { APP_CONFIG } from '../../services/api/config';

export default function PublicLayout() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const location = useLocation();
  const navigate = useNavigate();
  const { isAuthenticated, isAdmin, sessionExpiredMessage, dismissSessionExpired } = useAuth();

  useEffect(() => {
    setMobileMenuOpen(false);
    if (!location.hash) {
      window.scrollTo({ top: 0, left: 0, behavior: 'auto' });
    }
  }, [location.pathname, location.hash]);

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
    return location.pathname === path || location.pathname.startsWith(`${path}/`);
  };

  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-800">
      {/* Session Expired Alert Modal (Admin sessions only) */}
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
                navigate('/login/admin');
              }}
            >
              Sign In Again
            </Button>
          </div>
        </div>
      </Modal>

      {/* Main Navbar */}
      <header className="sticky top-0 z-40 bg-white border-b border-slate-200/90 shadow-sm shadow-slate-200/30">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex items-center justify-between gap-4 h-16">
            {/* Brand Logo */}
            <Link
              to="/"
              className="flex items-center gap-2.5 group shrink-0 rounded-xl focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 focus-visible:ring-offset-2"
            >
              <div className="w-9 h-9 sm:w-10 sm:h-10 rounded-xl bg-gradient-to-tr from-brand-700 to-indigo-500 flex items-center justify-center text-white shadow-md shadow-brand-500/20 group-hover:scale-105 transition-transform shrink-0">
                <GraduationCap className="w-5 h-5 sm:w-6 sm:h-6" />
              </div>
              <div className="whitespace-nowrap">
                <span className="text-lg sm:text-xl font-black tracking-tight text-slate-900 block leading-none">
                  QUIZORA
                </span>
                <span className="hidden sm:block text-[10px] uppercase font-bold tracking-widest text-slate-400 mt-0.5">
                  Institutional Testing
                </span>
              </div>
            </Link>

            {/* Desktop Navigation */}
            <nav className="hidden lg:flex items-center gap-0.5 xl:gap-1" aria-label="Primary navigation">
              {navLinks.map((item) => (
                <Link
                  key={item.path}
                  to={item.path}
                  className={`px-2.5 xl:px-3 py-2 rounded-lg text-[13px] xl:text-sm font-medium transition-colors whitespace-nowrap shrink-0 focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 focus-visible:ring-offset-2 ${
                    isActive(item.path)
                      ? 'text-brand-700 bg-brand-50/90 font-semibold shadow-[inset_0_-2px_0_0_#4F46E5]'
                      : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100/70'
                  }`}
                >
                  {item.label}
                </Link>
              ))}
            </nav>

            {/* Auth Action Buttons */}
            <div className="hidden sm:flex items-center gap-2 shrink-0">
              {isAuthenticated && isAdmin ? (
                <Button
                  variant="primary"
                  size="sm"
                  className="whitespace-nowrap shrink-0"
                  onClick={() => navigate('/admin')}
                >
                  Enter Admin Console
                </Button>
              ) : (
                <>
                  <Link
                    to="/login/admin"
                    className="shrink-0 rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 focus-visible:ring-offset-2"
                  >
                    <Button variant="ghost" size="sm" icon={Lock} className="whitespace-nowrap shrink-0">
                      Admin Sign In
                    </Button>
                  </Link>
                  <Link
                    to="/register"
                    className="shrink-0 rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 focus-visible:ring-offset-2"
                  >
                    <Button variant="primary" size="sm" className="whitespace-nowrap shrink-0">
                      Register Student
                    </Button>
                  </Link>
                </>
              )}
            </div>

            {/* Mobile menu trigger */}
            <button
              type="button"
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="lg:hidden p-2 rounded-lg text-slate-600 hover:text-slate-900 hover:bg-slate-100 focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500"
              aria-label="Toggle navigation menu"
              aria-expanded={mobileMenuOpen}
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
                  className={`block px-3 py-2 rounded-lg text-base font-medium focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 ${
                    isActive(item.path)
                      ? 'text-brand-700 bg-brand-50 font-semibold'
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
              ) : (
                <>
                  <Link to="/register" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="primary" className="w-full">
                      Register Student
                    </Button>
                  </Link>
                  <Link to="/login/admin" onClick={() => setMobileMenuOpen(false)}>
                    <Button variant="outline" className="w-full">
                      Admin Sign In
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
      <main className="flex-1 overflow-x-clip">
        <Outlet />
      </main>

      {/* Footer */}
      <footer className="bg-navy-900 text-slate-400 text-sm border-t border-slate-800 section-defer">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 lg:py-12">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-8 lg:gap-10">
            {/* Brand column */}
            <div className="lg:col-span-2 space-y-3.5">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-brand-600 to-indigo-500 flex items-center justify-center text-white shadow-md">
                  <GraduationCap className="w-5 h-5" />
                </div>
                <span className="text-xl font-bold tracking-tight text-white">QUIZORA</span>
              </div>
              <p className="text-slate-400 text-sm leading-relaxed max-w-sm">
                Next-generation institutional assessment, automated scoring, real-time analytics, and secure examination infrastructure.
              </p>
              <div className="flex flex-wrap items-center gap-2.5 pt-1 text-xs text-slate-400">
                <span className="inline-flex items-center gap-1.5 text-emerald-400 bg-emerald-950/60 border border-emerald-800 px-2.5 py-1 rounded-md">
                  <ShieldCheck className="w-3.5 h-3.5" /> Single-Device Integrity
                </span>
                <span className="inline-flex items-center gap-1.5 text-indigo-300 bg-indigo-950/60 border border-indigo-800 px-2.5 py-1 rounded-md">
                  <Smartphone className="w-3.5 h-3.5" /> Native Android App
                </span>
              </div>
            </div>

            {/* Platform links */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Platform</h4>
              <ul className="space-y-2">
                <li><Link to="/" className="hover:text-white transition-colors">Home</Link></li>
                <li><Link to="/features" className="hover:text-white transition-colors">Assessment Features</Link></li>
                <li><Link to="/how-it-works" className="hover:text-white transition-colors">Evaluation Workflow</Link></li>
                <li><Link to="/faq" className="hover:text-white transition-colors">Help & FAQ</Link></li>
                <li><Link to="/about" className="hover:text-white transition-colors">About {APP_CONFIG.appName}</Link></li>
                <li><Link to="/about-database" className="hover:text-white transition-colors">About Database</Link></li>
              </ul>
            </div>

            {/* Portals & App */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Portals & App</h4>
              <ul className="space-y-2">
                <li><Link to="/register" className="hover:text-white transition-colors">Student Registration</Link></li>
                <li><Link to="/app" className="hover:text-white transition-colors">Download Android App</Link></li>
                <li><Link to="/login/admin" className="hover:text-white transition-colors">Admin Sign In</Link></li>
                <li><Link to="/forgot-password" className="hover:text-white transition-colors">Recover Password / PIN</Link></li>
              </ul>
            </div>

            {/* Legal & Contact */}
            <div>
              <h4 className="text-xs font-bold uppercase tracking-wider text-white mb-3">Support & Legal</h4>
              <ul className="space-y-2">
                <li><Link to="/contact" className="hover:text-white transition-colors">Institutional Contact</Link></li>
                <li><Link to="/privacy" className="hover:text-white transition-colors">Privacy Policy</Link></li>
                <li><Link to="/terms" className="hover:text-white transition-colors">Terms of Service</Link></li>
              </ul>
            </div>
          </div>

          <div className="mt-8 pt-6 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
            <p>© {new Date().getFullYear()} {APP_CONFIG.appName}. Built for institutional excellence.</p>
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
