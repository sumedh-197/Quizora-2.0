import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { GraduationCap, Lock, Mail, KeyRound, AlertCircle, ArrowLeft, CheckCircle2 } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import { useAuth } from '../../context/AuthContext';
import { authApi } from '../../services/api/auth';

export default function StudentLoginPage() {
  const [loginMode, setLoginMode] = useState('password'); // 'password' | 'pin'
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [pin, setPin] = useState('');
  const [remember, setRemember] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  // Forgot password modal state
  const [forgotModalOpen, setForgotModalOpen] = useState(false);
  const [forgotEmail, setForgotEmail] = useState('');
  const [forgotOtp, setForgotOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [forgotStep, setForgotStep] = useState(1); // 1 = request OTP, 2 = submit new password
  const [forgotLoading, setForgotLoading] = useState(false);
  const [forgotError, setForgotError] = useState('');
  const [forgotSuccess, setForgotSuccess] = useState('');

  const { login, pinLogin, isStudent, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const from = location.state?.from?.pathname || '/student';

  if (isAuthenticated && isStudent) {
    navigate(from, { replace: true });
    return null;
  }

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (loginMode === 'password') {
        const data = await login(email.trim(), password, remember);
        if (data?.user?.role !== 'STUDENT') {
          setError('This login is reserved for students. Please use the Administrator Console.');
          return;
        }
      } else {
        const data = await pinLogin(email.trim(), pin.trim(), remember);
        if (data?.user?.role !== 'STUDENT') {
          setError('This login is reserved for students.');
          return;
        }
      }
      navigate(from, { replace: true });
    } catch (err) {
      setError(err.message || 'Authentication failed. Please verify your credentials or check your account status.');
    } finally {
      setLoading(false);
    }
  };

  const handleRequestForgotOtp = async (e) => {
    e.preventDefault();
    setForgotError('');
    setForgotLoading(true);
    try {
      await authApi.forgotPassword(forgotEmail.trim());
      setForgotStep(2);
      setForgotSuccess('A verification code has been dispatched to your email.');
    } catch (err) {
      setForgotError(err.message || 'Failed to dispatch reset OTP.');
    } finally {
      setForgotLoading(false);
    }
  };

  const handleResetPassword = async (e) => {
    e.preventDefault();
    setForgotError('');
    if (newPassword !== confirmPassword) {
      setForgotError('New passwords do not match.');
      return;
    }
    setForgotLoading(true);
    try {
      await authApi.resetPassword({
        email: forgotEmail.trim(),
        otp: forgotOtp.trim(),
        new_password: newPassword,
        confirm_password: confirmPassword,
      });
      setForgotSuccess('Your password has been successfully reset. You may now sign in.');
      setTimeout(() => {
        setForgotModalOpen(false);
        setForgotStep(1);
        setEmail(forgotEmail);
      }, 1500);
    } catch (err) {
      setForgotError(err.message || 'Password reset failed. Please check the OTP code.');
    } finally {
      setForgotLoading(false);
    }
  };

  return (
    <div className="min-h-[80vh] flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      {/* Forgot Password Modal */}
      <Modal
        isOpen={forgotModalOpen}
        onClose={() => {
          setForgotModalOpen(false);
          setForgotStep(1);
          setForgotError('');
          setForgotSuccess('');
        }}
        title="Reset Student Password"
        subtitle="Recover your account using a one-time verification code"
      >
        <div className="space-y-4">
          {forgotError && (
            <div className="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700 flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{forgotError}</span>
            </div>
          )}

          {forgotSuccess && (
            <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-lg text-xs text-emerald-700 flex items-start gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{forgotSuccess}</span>
            </div>
          )}

          {forgotStep === 1 ? (
            <form onSubmit={handleRequestForgotOtp} className="space-y-4">
              <Input
                label="Registered Student Email"
                required
                type="email"
                icon={Mail}
                placeholder="student@example.com"
                value={forgotEmail}
                onChange={(e) => setForgotEmail(e.target.value)}
              />
              <Button type="submit" variant="primary" loading={forgotLoading} className="w-full">
                Send Reset OTP Code
              </Button>
            </form>
          ) : (
            <form onSubmit={handleResetPassword} className="space-y-4">
              <Input
                label="6-Digit OTP Code"
                required
                maxLength={6}
                placeholder="123456"
                value={forgotOtp}
                onChange={(e) => setForgotOtp(e.target.value)}
              />
              <Input
                label="New Password"
                required
                type="password"
                placeholder="••••••••••••"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
              />
              <Input
                label="Confirm New Password"
                required
                type="password"
                placeholder="••••••••••••"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
              />
              <Button type="submit" variant="primary" loading={forgotLoading} className="w-full">
                Update Password & Sign In
              </Button>
            </form>
          )}
        </div>
      </Modal>

      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <Link
          to="/login"
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800 mb-6 transition-colors"
        >
          <ArrowLeft className="w-4 h-4" /> Back to portal selector
        </Link>

        <div className="w-12 h-12 rounded-2xl bg-brand-600 text-white flex items-center justify-center mx-auto shadow-md shadow-brand-500/20">
          <GraduationCap className="w-7 h-7" />
        </div>
        <h2 className="mt-4 text-center text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight">
          Student Sign In
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Access your examinations, attempts, and academic feedback
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="bg-white py-8 px-6 sm:px-10 rounded-2xl border border-slate-200 shadow-xl space-y-6">
          {/* Login Mode Tabs */}
          <div className="flex bg-slate-100 p-1 rounded-xl">
            <button
              type="button"
              onClick={() => {
                setLoginMode('password');
                setError('');
              }}
              className={`flex-1 py-2 text-xs font-bold rounded-lg transition-all ${
                loginMode === 'password'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800'
              }`}
            >
              Password Login
            </button>
            <button
              type="button"
              onClick={() => {
                setLoginMode('pin');
                setError('');
              }}
              className={`flex-1 py-2 text-xs font-bold rounded-lg transition-all ${
                loginMode === 'pin'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-500 hover:text-slate-800'
              }`}
            >
              PIN Quick-Login
            </button>
          </div>

          {error && (
            <div className="p-3.5 bg-rose-50 border border-rose-200 rounded-xl flex items-start gap-2.5 text-xs text-rose-700">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-4">
            <Input
              label="Student Email Address"
              required
              type="email"
              icon={Mail}
              placeholder="student@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              testTag="student_email_input"
            />

            {loginMode === 'password' ? (
              <Input
                label="Password"
                required
                type="password"
                icon={Lock}
                placeholder="••••••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                testTag="student_password_input"
              />
            ) : (
              <Input
                label="4-6 Digit Security PIN"
                required
                type="password"
                maxLength={6}
                icon={KeyRound}
                placeholder="••••"
                value={pin}
                onChange={(e) => setPin(e.target.value)}
                helperText="Use your pre-configured account security PIN"
                testTag="student_pin_input"
              />
            )}

            <div className="flex items-center justify-between text-xs">
              <label className="flex items-center gap-2 cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={remember}
                  onChange={(e) => setRemember(e.target.checked)}
                  className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                />
                <span className="text-slate-600">Remember session</span>
              </label>

              {loginMode === 'password' && (
                <button
                  type="button"
                  onClick={() => {
                    setForgotEmail(email);
                    setForgotModalOpen(true);
                  }}
                  className="text-brand-600 font-semibold hover:underline"
                >
                  Forgot password?
                </button>
              )}
            </div>

            <Button
              type="submit"
              variant="primary"
              size="md"
              loading={loading}
              className="w-full mt-2"
              testTag="student_login_button"
            >
              Sign In to Student Portal
            </Button>
          </form>

          <div className="pt-4 border-t border-slate-100 text-center space-y-2">
            <p className="text-xs text-slate-500">
              New student?{' '}
              <Link to="/register" className="text-brand-600 font-semibold hover:underline">
                Register for your class
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
