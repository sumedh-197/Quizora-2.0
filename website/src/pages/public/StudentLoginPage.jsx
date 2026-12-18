import React, { useState, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { GraduationCap, Mail, Lock, KeyRound, AlertCircle, CheckCircle2 } from 'lucide-react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { useAuth } from '../../context/AuthContext';
import { authApi } from '../../services/api/auth';

export default function StudentLoginPage() {
  const { login, pinLogin, isAuthenticated, isStudent, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [mode, setMode] = useState('PASSWORD'); // 'PASSWORD' | 'PIN'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [pin, setPin] = useState('');
  const [remember, setRemember] = useState(true);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [needsOtp, setNeedsOtp] = useState(false);
  const [otp, setOtp] = useState('');
  const [otpMessage, setOtpMessage] = useState('');

  useEffect(() => {
    if (isAuthenticated && isStudent) {
      const dest = location.state?.from?.pathname || '/student/dashboard';
      navigate(dest, { replace: true });
    }
  }, [isAuthenticated, isStudent, navigate, location]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setOtpMessage('');
    setLoading(true);
    try {
      const data =
        mode === 'PIN'
          ? await pinLogin(email.trim(), pin.trim(), remember)
          : await login(email.trim(), password, remember);

      if (data?.user?.role !== 'STUDENT') {
        await logout();
        setError('Please sign in through the Administrator Gateway for faculty accounts.');
        return;
      }
      navigate('/student/dashboard', { replace: true });
    } catch (err) {
      if (err?.errorCode === 'EMAIL_NOT_VERIFIED') {
        setNeedsOtp(true);
      }
      setError(err?.message || 'Unable to sign in. Please verify your credentials.');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await authApi.verifyOtp(email.trim(), otp.trim());
      setNeedsOtp(false);
      setOtp('');
      setOtpMessage('Email verified! You can now sign in (subject to admin approval if newly registered).');
    } catch (err) {
      setError(err?.message || 'Invalid OTP code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    setError('');
    try {
      await authApi.resendOtp(email.trim());
      setOtpMessage('A fresh verification code has been sent to your email.');
    } catch (err) {
      setError(err?.message || 'Could not resend verification code.');
    }
  };

  return (
    <div className="min-h-[75vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="w-full max-w-md space-y-6">
        <div className="text-center space-y-2">
          <div className="w-12 h-12 rounded-2xl bg-brand-50 text-brand-600 flex items-center justify-center mx-auto border border-brand-100">
            <GraduationCap className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-black text-slate-900">Student Portal Sign In</h1>
          <p className="text-xs text-slate-500">Access your assigned tests, results, and profile</p>
        </div>

        <Card>
          <div className="grid grid-cols-2 gap-2 p-1 bg-slate-100 rounded-xl mb-5">
            <button
              type="button"
              onClick={() => { setMode('PASSWORD'); setError(''); }}
              className={`py-2 text-xs font-bold rounded-lg transition-all ${
                mode === 'PASSWORD' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500 hover:text-slate-700'
              }`}
            >
              Password Login
            </button>
            <button
              type="button"
              onClick={() => { setMode('PIN'); setError(''); }}
              className={`py-2 text-xs font-bold rounded-lg transition-all ${
                mode === 'PIN' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500 hover:text-slate-700'
              }`}
            >
              Security PIN Login
            </button>
          </div>

          {otpMessage && (
            <div className="mb-4 p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-start gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{otpMessage}</span>
            </div>
          )}

          {error && (
            <div className="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {needsOtp ? (
            <form onSubmit={handleVerifyOtp} className="space-y-4">
              <Input
                label="6-Digit Email Verification OTP"
                required
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                placeholder="Enter OTP from your email"
              />
              <div className="flex items-center justify-between gap-2">
                <Button type="submit" variant="primary" loading={loading} className="flex-1">
                  Verify Email
                </Button>
                <Button type="button" variant="outline" onClick={handleResendOtp}>
                  Resend OTP
                </Button>
              </div>
            </form>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                label="Student Email"
                type="email"
                icon={Mail}
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="student@institution.edu"
              />
              {mode === 'PASSWORD' ? (
                <Input
                  label="Password"
                  type="password"
                  icon={Lock}
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                />
              ) : (
                <Input
                  label="4–6 Digit Security PIN"
                  type="password"
                  inputMode="numeric"
                  maxLength={6}
                  icon={KeyRound}
                  required
                  value={pin}
                  onChange={(e) => setPin(e.target.value)}
                  placeholder="Enter your PIN"
                />
              )}

              <div className="flex items-center justify-between text-xs">
                <label className="flex items-center gap-2 text-slate-600 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={remember}
                    onChange={(e) => setRemember(e.target.checked)}
                    className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                  />
                  Remember device
                </label>
                <Link to="/forgot-password" className="text-brand-600 font-semibold hover:underline">
                  Forgot Password / PIN?
                </Link>
              </div>

              <Button type="submit" variant="primary" loading={loading} className="w-full">
                {mode === 'PIN' ? 'Sign In with Security PIN' : 'Sign In as Student'}
              </Button>
            </form>
          )}
        </Card>

        <p className="text-center text-xs text-slate-500">
          New to Quizora?{' '}
          <Link to="/register" className="text-brand-600 font-semibold hover:underline">
            Register Student Account
          </Link>
        </p>
      </div>
    </div>
  );
}
