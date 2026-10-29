import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { Shield, Lock, Mail, AlertCircle, ArrowLeft, Smartphone, KeyRound } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import { useAuth } from '../../context/AuthContext';

export default function AdminLoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const { login, isAdmin, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const from = location.state?.from?.pathname || '/admin';

  if (isAuthenticated && isAdmin) {
    navigate(from, { replace: true });
    return null;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const data = await login(email.trim(), password, remember);
      if (data?.user?.role !== 'ADMIN') {
        setError('This account does not have administrator privileges. Enrolled students take examinations exclusively via the official Quizora 2.0 Android Mobile App.');
        return;
      }
      navigate(from, { replace: true });
    } catch (err) {
      setError(err.message || 'Authentication failed. Please verify your administrator credentials.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[80vh] flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <Link
          to="/"
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800 mb-6 transition-colors"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Home
        </Link>

        <div className="w-12 h-12 rounded-2xl bg-navy-950 text-indigo-400 flex items-center justify-center mx-auto shadow-md">
          <Shield className="w-7 h-7" />
        </div>
        <h2 className="mt-4 text-center text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
          Administrator Sign In
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Quizora 2.0 Academic Administration & Governance Console
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="bg-white py-8 px-6 sm:px-10 rounded-2xl border border-slate-200 shadow-xl space-y-6">
          {error && (
            <div className="p-3.5 bg-rose-50 border border-rose-200 rounded-xl flex items-start gap-2.5 text-xs text-rose-700">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Admin Email Address"
              required
              type="email"
              icon={Mail}
              placeholder="admin@quizora.edu"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              testTag="admin_email_input"
            />

            <Input
              label="Password"
              required
              type="password"
              icon={Lock}
              placeholder="••••••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              testTag="admin_password_input"
            />

            <div className="flex items-center justify-between text-xs">
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={remember}
                  onChange={(e) => setRemember(e.target.checked)}
                  className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                />
                <span className="text-slate-600">Keep me signed in</span>
              </label>

              <Link
                to="/forgot-password"
                className="text-brand-600 font-semibold hover:underline inline-flex items-center gap-1"
              >
                Forgot credentials?
              </Link>
            </div>

            <Button
              type="submit"
              variant="dark"
              size="md"
              loading={loading}
              className="w-full bg-slate-900 hover:bg-black mt-2"
              testTag="admin_login_button"
            >
              Sign In to Console
            </Button>
          </form>

          {/* Student Notice Box */}
          <div className="pt-4 border-t border-slate-100 space-y-2">
            <div className="p-3 bg-slate-50 rounded-xl border border-slate-100 text-xs text-slate-600 space-y-1.5">
              <p className="font-semibold text-slate-800 flex items-center gap-1.5">
                <Smartphone className="w-4 h-4 text-brand-600" />
                Are you an enrolled student?
              </p>
              <p className="text-[11px] text-slate-500 leading-relaxed">
                Students access examinations, real-time tests, and results exclusively on the <strong>Quizora 2.0 Android Mobile App</strong>.
              </p>
              <div className="flex items-center gap-3 pt-1 text-xs">
                <Link to="/register" className="text-brand-600 font-semibold hover:underline">
                  New Student Registration
                </Link>
                <span className="text-slate-300">•</span>
                <Link to="/app" className="text-brand-600 font-semibold hover:underline">
                  Download Android APK
                </Link>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
