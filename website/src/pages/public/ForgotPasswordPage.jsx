import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { KeyRound, Mail, AlertCircle, CheckCircle2 } from 'lucide-react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { authApi } from '../../services/api/auth';

export default function ForgotPasswordPage() {
  const [target, setTarget] = useState('PASSWORD'); // 'PASSWORD' | 'PIN'
  const [step, setStep] = useState('REQUEST'); // 'REQUEST' | 'RESET' | 'DONE'
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [newSecret, setNewSecret] = useState('');
  const [confirmSecret, setConfirmSecret] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleRequestOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      if (target === 'PIN') {
        await authApi.forgotPin(email.trim());
      } else {
        await authApi.forgotPassword(email.trim());
      }
      setStep('RESET');
    } catch (err) {
      setError(err?.message || 'Unable to send reset OTP.');
    } finally {
      setLoading(false);
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setError('');
    if (newSecret !== confirmSecret) {
      setError(`${target === 'PIN' ? 'PINs' : 'Passwords'} do not match.`);
      return;
    }
    setLoading(true);
    try {
      if (target === 'PIN') {
        await authApi.resetPin({
          email: email.trim(),
          otp: otp.trim(),
          new_pin: newSecret.trim(),
          confirm_pin: confirmSecret.trim(),
        });
      } else {
        await authApi.resetPassword({
          email: email.trim(),
          otp: otp.trim(),
          new_password: newSecret,
          confirm_password: confirmSecret,
        });
      }
      setStep('DONE');
    } catch (err) {
      setError(err?.message || 'Reset failed. Verify your OTP and try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[75vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="w-full max-w-md space-y-6">
        <div className="text-center space-y-2">
          <div className="w-12 h-12 rounded-2xl bg-brand-50 text-brand-600 flex items-center justify-center mx-auto border border-brand-100">
            <KeyRound className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-black text-slate-900">Account Recovery</h1>
          <p className="text-xs text-slate-500">Reset your Password or Security PIN via email OTP</p>
        </div>

        <Card>
          {step !== 'DONE' && (
            <div className="grid grid-cols-2 gap-2 p-1 bg-slate-100 rounded-xl mb-5">
              <button
                type="button"
                onClick={() => { setTarget('PASSWORD'); setError(''); }}
                className={`py-2 text-xs font-bold rounded-lg transition-all ${
                  target === 'PASSWORD' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500'
                }`}
              >
                Reset Password
              </button>
              <button
                type="button"
                onClick={() => { setTarget('PIN'); setError(''); }}
                className={`py-2 text-xs font-bold rounded-lg transition-all ${
                  target === 'PIN' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-500'
                }`}
              >
                Reset Security PIN
              </button>
            </div>
          )}

          {error && (
            <div className="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {step === 'REQUEST' && (
            <form onSubmit={handleRequestOtp} className="space-y-4">
              <Input
                label="Registered Email Address"
                type="email"
                icon={Mail}
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@institution.edu"
              />
              <Button type="submit" variant="primary" loading={loading} className="w-full">
                Send Recovery OTP
              </Button>
            </form>
          )}

          {step === 'RESET' && (
            <form onSubmit={handleReset} className="space-y-4">
              <Input
                label="6-Digit Recovery OTP"
                required
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                placeholder="Enter OTP sent to email"
              />
              <Input
                label={target === 'PIN' ? 'New 4–6 Digit Security PIN' : 'New Password'}
                type="password"
                required
                value={newSecret}
                onChange={(e) => setNewSecret(e.target.value)}
                placeholder={target === 'PIN' ? 'e.g. 4829' : 'Enter new password'}
              />
              <Input
                label={target === 'PIN' ? 'Confirm New PIN' : 'Confirm New Password'}
                type="password"
                required
                value={confirmSecret}
                onChange={(e) => setConfirmSecret(e.target.value)}
                placeholder="Re-enter to confirm"
              />
              <Button type="submit" variant="primary" loading={loading} className="w-full">
                Update {target === 'PIN' ? 'Security PIN' : 'Password'}
              </Button>
            </form>
          )}

          {step === 'DONE' && (
            <div className="text-center py-6 space-y-4">
              <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto" />
              <div>
                <h2 className="text-lg font-bold text-slate-900">Recovery Complete</h2>
                <p className="text-xs text-slate-600 mt-1">
                  Your {target === 'PIN' ? 'Security PIN' : 'password'} has been updated. Students can sign in via the Quizora Android app.
                </p>
              </div>
              <div className="flex flex-wrap items-center justify-center gap-2">
                <Link to="/app" className="inline-block">
                  <Button variant="primary">Get Android App</Button>
                </Link>
                <Link to="/login/admin" className="inline-block">
                  <Button variant="outline">Admin Sign In</Button>
                </Link>
              </div>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
