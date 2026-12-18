import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { UserPlus, AlertCircle, CheckCircle2, MailCheck } from 'lucide-react';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { authApi } from '../../services/api/auth';
import { publicApi } from '../../services/api/public';
import { APP_CONFIG } from '../../services/api/config';

export default function StudentRegisterPage() {
  const [classes, setClasses] = useState([]);
  const [form, setForm] = useState({
    first_name: '',
    last_name: '',
    email: '',
    mobile_number: '',
    location: '',
    class_id: '',
    password: '',
    confirm_password: '',
  });
  const [step, setStep] = useState('REGISTER'); // 'REGISTER' | 'OTP' | 'DONE'
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');

  useEffect(() => {
    publicApi
      .getActiveClasses()
      .then((res) => {
        setClasses(res?.classes || []);
      })
      .catch(() => {});
  }, []);

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    if (form.password !== form.confirm_password) {
      setError('Passwords do not match.');
      return;
    }
    setLoading(true);
    try {
      const res = await authApi.register({
        first_name: form.first_name.trim(),
        last_name: form.last_name.trim(),
        email: form.email.trim(),
        mobile_number: form.mobile_number.trim(),
        location: form.location.trim(),
        class_id: form.class_id ? Number(form.class_id) : undefined,
        password: form.password,
      });
      if (res?.requires_otp === false) {
        setStep('DONE');
      } else {
        setInfo('Registration created! Please enter the verification OTP sent to your email.');
        setStep('OTP');
      }
    } catch (err) {
      setError(err?.message || 'Registration failed. Please verify your details.');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await authApi.verifyOtp(form.email.trim(), otp.trim());
      setStep('DONE');
    } catch (err) {
      setError(err?.message || 'Invalid or expired OTP.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    setError('');
    try {
      await authApi.resendOtp(form.email.trim());
      setInfo('A new OTP has been sent to your email.');
    } catch (err) {
      setError(err?.message || 'Failed to resend OTP.');
    }
  };

  return (
    <div className="min-h-[75vh] flex items-center justify-center py-12 px-4 sm:px-6 lg:px-8">
      <div className="w-full max-w-lg space-y-6">
        <div className="text-center space-y-2">
          <div className="w-12 h-12 rounded-2xl bg-brand-50 text-brand-600 flex items-center justify-center mx-auto border border-brand-100">
            <UserPlus className="w-6 h-6" />
          </div>
          <h1 className="text-2xl font-black text-slate-900">Student Registration</h1>
          <p className="text-xs text-slate-500">Create your institutional candidate account</p>
        </div>

        <Card>
          {error && (
            <div className="mb-4 p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}
          {info && (
            <div className="mb-4 p-3 rounded-xl bg-sky-50 border border-sky-200 text-sky-800 text-xs flex items-start gap-2">
              <MailCheck className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{info}</span>
            </div>
          )}

          {step === 'REGISTER' && (
            <form onSubmit={handleRegister} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="First Name"
                  required
                  value={form.first_name}
                  onChange={(e) => setForm({ ...form, first_name: e.target.value })}
                  placeholder="Aarav"
                />
                <Input
                  label="Last Name"
                  required
                  value={form.last_name}
                  onChange={(e) => setForm({ ...form, last_name: e.target.value })}
                  placeholder="Patel"
                />
              </div>
              <Input
                label="Email Address"
                type="email"
                required
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
                placeholder="aarav@institution.edu"
              />
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Mobile Number"
                  required
                  value={form.mobile_number}
                  onChange={(e) => setForm({ ...form, mobile_number: e.target.value })}
                  placeholder="9876543210"
                />
                <Input
                  label="City / Location"
                  value={form.location}
                  onChange={(e) => setForm({ ...form, location: e.target.value })}
                  placeholder="Pune"
                />
              </div>
              <Select
                label="Academic Class / Batch"
                required
                placeholder="Select your class..."
                value={form.class_id}
                onChange={(e) => setForm({ ...form, class_id: e.target.value })}
                options={classes.map((c) => ({
                  value: c.id,
                  label: `${c.class_name}${c.academic_year ? ` (${c.academic_year})` : ''}`,
                }))}
              />
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Password"
                  type="password"
                  required
                  value={form.password}
                  onChange={(e) => setForm({ ...form, password: e.target.value })}
                  placeholder="Min. 6 characters"
                />
                <Input
                  label="Confirm Password"
                  type="password"
                  required
                  value={form.confirm_password}
                  onChange={(e) => setForm({ ...form, confirm_password: e.target.value })}
                  placeholder="Re-enter password"
                />
              </div>
              <Button type="submit" variant="primary" loading={loading} className="w-full">
                Register & Send Verification OTP
              </Button>
            </form>
          )}

          {step === 'OTP' && (
            <form onSubmit={handleVerifyOtp} className="space-y-4">
              <Input
                label="6-Digit Email OTP"
                required
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
                placeholder="Enter 6-digit code"
              />
              <div className="flex items-center gap-3">
                <Button type="submit" variant="primary" loading={loading} className="flex-1">
                  Verify Email OTP
                </Button>
                <Button type="button" variant="outline" onClick={handleResendOtp}>
                  Resend
                </Button>
              </div>
            </form>
          )}

          {step === 'DONE' && (
            <div className="text-center py-6 space-y-5">
              <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto" />
              <div className="space-y-2">
                <h2 className="text-lg font-bold text-slate-900">Registration Complete</h2>
                <p className="text-xs text-slate-600 max-w-sm mx-auto leading-relaxed">
                  Your account has been verified and submitted for administrator approval. Please download and sign in on the <strong>Quizora Android app</strong> to attempt tests and access your student dashboard.
                </p>
              </div>
              <div className="flex flex-col sm:flex-row items-center justify-center gap-3 pt-1">
                <a href={APP_CONFIG.apkDownloadPath} download={APP_CONFIG.apkFilename}>
                  <Button variant="primary">Download Quizora Android App</Button>
                </a>
                <Link to="/app">
                  <Button variant="outline">View App Instructions</Button>
                </Link>
              </div>
            </div>
          )}
        </Card>

        <p className="text-center text-xs text-slate-500">
          Already registered?{' '}
          <Link to="/app" className="text-brand-600 font-semibold hover:underline">
            Download the Quizora Android App to sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
