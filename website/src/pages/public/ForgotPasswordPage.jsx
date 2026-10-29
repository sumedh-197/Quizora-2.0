import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { KeyRound, Mail, Lock, ShieldCheck, ArrowLeft, CheckCircle2, AlertCircle, Smartphone } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import { authApi } from '../../services/api/auth';

export default function ForgotPasswordPage() {
  const [mode, setMode] = useState('password'); // 'password' or 'pin'
  const [step, setStep] = useState(1); // 1 = Request OTP, 2 = Reset with OTP, 3 = Completed
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newSecret, setNewSecret] = useState('');
  const [confirmSecret, setConfirmSecret] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const handleRequestOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      if (mode === 'password') {
        await authApi.forgotPassword(email.trim());
      } else {
        await authApi.forgotPin(email.trim());
      }
      setStep(2);
      setSuccessMsg(`A verification code has been dispatched to ${email.trim()}`);
    } catch (err) {
      setError(err.message || 'Failed to dispatch recovery OTP. Please ensure this email is registered.');
    } finally {
      setLoading(false);
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setError('');
    if (newSecret !== confirmSecret) {
      setError(mode === 'password' ? 'Passwords do not match.' : 'Security PINs do not match.');
      return;
    }

    if (mode === 'pin' && !/^\d{4,6}$/.test(newSecret)) {
      setError('Security PIN must be 4 to 6 numeric digits.');
      return;
    }

    setLoading(true);
    try {
      if (mode === 'password') {
        await authApi.resetPassword({
          email: email.trim(),
          otp: otp.trim(),
          new_password: newSecret,
          confirm_password: confirmSecret,
        });
      } else {
        await authApi.resetPin({
          email: email.trim(),
          otp: otp.trim(),
          new_pin: newSecret,
          confirm_pin: confirmSecret,
        });
      }
      setStep(3);
    } catch (err) {
      setError(err.message || 'Verification failed. Please check the code and try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    setError('');
    try {
      if (mode === 'password') {
        await authApi.forgotPassword(email.trim());
      } else {
        await authApi.forgotPin(email.trim());
      }
      setSuccessMsg('A new verification code has been sent.');
    } catch (err) {
      setError(err.message || 'Could not resend code. Please try again shortly.');
    }
  };

  return (
    <div className="min-h-[80vh] flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-md">
        <Link
          to="/login/admin"
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-800 mb-6 transition-colors"
        >
          <ArrowLeft className="w-4 h-4" /> Back to sign in
        </Link>

        <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-brand-600 to-indigo-600 text-white flex items-center justify-center mx-auto shadow-md">
          <KeyRound className="w-6 h-6" />
        </div>
        <h2 className="mt-4 text-center text-2xl font-extrabold text-slate-900 tracking-tight">
          Account Credential Recovery
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Reset your password or account security PIN using verified email OTP
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md">
        <div className="bg-white py-8 px-6 sm:px-10 rounded-2xl border border-slate-200 shadow-xl space-y-6">
          {/* Recovery Type Selector */}
          {step === 1 && (
            <div className="flex rounded-xl bg-slate-100 p-1 text-xs font-semibold">
              <button
                type="button"
                onClick={() => { setMode('password'); setError(''); }}
                className={`flex-1 py-2 rounded-lg transition-all ${
                  mode === 'password'
                    ? 'bg-white text-slate-900 shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Reset Password
              </button>
              <button
                type="button"
                onClick={() => { setMode('pin'); setError(''); }}
                className={`flex-1 py-2 rounded-lg transition-all ${
                  mode === 'pin'
                    ? 'bg-white text-slate-900 shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Recover Security PIN
              </button>
            </div>
          )}

          {error && (
            <div className="p-3.5 bg-rose-50 border border-rose-200 rounded-xl flex items-start gap-2.5 text-xs text-rose-700">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {successMsg && step === 2 && (
            <div className="p-3.5 bg-emerald-50 border border-emerald-200 rounded-xl flex items-start gap-2.5 text-xs text-emerald-700">
              <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{successMsg}</span>
            </div>
          )}

          {step === 1 && (
            <form onSubmit={handleRequestOtp} className="space-y-4">
              <Input
                label="Registered Institutional Email"
                required
                type="email"
                icon={Mail}
                placeholder="name@university.edu"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />

              <Button
                type="submit"
                variant="primary"
                loading={loading}
                className="w-full mt-2"
              >
                Send Verification Code
              </Button>
            </form>
          )}

          {step === 2 && (
            <form onSubmit={handleReset} className="space-y-4">
              <div className="p-3 bg-slate-50 rounded-xl text-xs text-slate-600 border border-slate-100">
                Recovery for: <span className="font-semibold text-slate-900">{email}</span> ({mode === 'password' ? 'Password' : 'PIN'})
              </div>

              <Input
                label="6-Digit Verification Code (OTP)"
                required
                maxLength={6}
                placeholder="123456"
                className="text-center tracking-widest font-mono text-base"
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
              />

              <Input
                label={mode === 'password' ? 'New Password' : 'New Security PIN (4-6 digits)'}
                required
                type={mode === 'password' ? 'password' : 'password'}
                icon={Lock}
                placeholder={mode === 'password' ? '••••••••••••' : '••••'}
                value={newSecret}
                onChange={(e) => setNewSecret(e.target.value)}
              />

              <Input
                label={mode === 'password' ? 'Confirm New Password' : 'Confirm Security PIN'}
                required
                type={mode === 'password' ? 'password' : 'password'}
                icon={Lock}
                placeholder={mode === 'password' ? '••••••••••••' : '••••'}
                value={confirmSecret}
                onChange={(e) => setConfirmSecret(e.target.value)}
              />

              <Button
                type="submit"
                variant="primary"
                loading={loading}
                className="w-full mt-2"
              >
                {mode === 'password' ? 'Update Password' : 'Reset Security PIN'}
              </Button>

              <div className="text-center pt-2">
                <button
                  type="button"
                  onClick={handleResend}
                  className="text-xs text-brand-600 font-semibold hover:underline"
                >
                  Didn't receive the code? Resend
                </button>
              </div>
            </form>
          )}

          {step === 3 && (
            <div className="text-center py-6 space-y-4">
              <div className="w-14 h-14 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto">
                <CheckCircle2 className="w-8 h-8" />
              </div>
              <h3 className="text-lg font-bold text-slate-900">
                {mode === 'password' ? 'Password Successfully Reset' : 'Security PIN Updated'}
              </h3>
              <p className="text-xs text-slate-600 leading-relaxed max-w-sm mx-auto">
                Your credentials have been securely updated in the database. You can now use your updated credentials to sign in.
              </p>
              <div className="pt-3 flex flex-col sm:flex-row justify-center gap-3">
                <Link to="/login/admin">
                  <Button variant="primary" size="sm" className="w-full sm:w-auto">
                    Admin Sign In
                  </Button>
                </Link>
                <Link to="/app">
                  <Button variant="outline" size="sm" icon={Smartphone} className="w-full sm:w-auto">
                    Download Android App
                  </Button>
                </Link>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
