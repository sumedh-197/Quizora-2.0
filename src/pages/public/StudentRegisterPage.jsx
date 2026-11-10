import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { GraduationCap, Mail, Lock, User, Phone, MapPin, CheckCircle2, AlertCircle, ArrowLeft, BookOpen } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import { publicApi } from '../../services/api/public';
import { authApi } from '../../services/api/auth';

export default function StudentRegisterPage() {
  const [classes, setClasses] = useState([]);
  const [loadingClasses, setLoadingClasses] = useState(true);

  // Form states
  const [formData, setFormData] = useState({
    first_name: '',
    last_name: '',
    email: '',
    mobile_number: '',
    location: '',
    class_id: '',
    password: '',
    confirm_password: '',
  });

  const [step, setStep] = useState(1); // 1 = Registration form, 2 = OTP verification, 3 = Completed/Pending
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');
  const [registeredEmail, setRegisteredEmail] = useState('');

  const navigate = useNavigate();

  useEffect(() => {
    publicApi.getActiveClasses()
      .then((data) => {
        const list = data?.classes || (Array.isArray(data) ? data : []);
        setClasses(list.map((c) => ({
          value: c.id,
          label: `${c.class_name} ${c.academic_year ? `(${c.academic_year})` : ''} ${c.department ? `- ${c.department}` : ''}`,
        })));
      })
      .catch(() => {
        // Fallback default classes if server is fresh
        setClasses([
          { value: '1', label: 'Computer Science - Year 1' },
          { value: '2', label: 'Computer Science - Year 2' },
          { value: '3', label: 'Information Technology - Year 1' },
        ]);
      })
      .finally(() => setLoadingClasses(false));
  }, []);

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');

    if (formData.password !== formData.confirm_password) {
      setError('Passwords do not match.');
      return;
    }

    if (!formData.class_id) {
      setError('Please select your enrolled academic class.');
      return;
    }

    setLoading(true);
    try {
      const data = await authApi.register({
        first_name: formData.first_name.trim(),
        last_name: formData.last_name.trim(),
        email: formData.email.trim(),
        mobile_number: formData.mobile_number.trim(),
        location: formData.location.trim(),
        class_id: formData.class_id,
        password: formData.password,
      });

      setRegisteredEmail(formData.email.trim());

      if (data?.requires_otp !== false) {
        setStep(2);
        setSuccessMsg('Account registered! A verification code has been dispatched to your email.');
      } else {
        setStep(3);
      }
    } catch (err) {
      setError(err.message || 'Registration failed. Please verify your details.');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      await authApi.verifyOtp(registeredEmail, otp.trim());
      setStep(3);
    } catch (err) {
      setError(err.message || 'Invalid or expired OTP code.');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    setError('');
    try {
      await authApi.resendOtp(registeredEmail);
      setSuccessMsg('A fresh verification code has been sent.');
    } catch (err) {
      setError(err.message || 'Could not resend OTP. Please wait a moment.');
    }
  };

  return (
    <div className="min-h-[85vh] flex flex-col justify-center py-12 sm:px-6 lg:px-8">
      <div className="sm:mx-auto sm:w-full sm:max-w-xl">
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
          Student Enrollment
        </h2>
        <p className="mt-1 text-center text-xs text-slate-500">
          Create your official institutional testing profile
        </p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-xl">
        <div className="bg-white py-8 px-6 sm:px-10 rounded-2xl border border-slate-200 shadow-xl space-y-6">
          {error && (
            <div className="p-3.5 bg-rose-50 border border-rose-200 rounded-xl flex items-start gap-2.5 text-xs text-rose-700">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}

          {successMsg && (
            <div className="p-3.5 bg-emerald-50 border border-emerald-200 rounded-xl flex items-start gap-2.5 text-xs text-emerald-700">
              <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{successMsg}</span>
            </div>
          )}

          {step === 1 && (
            <form onSubmit={handleRegister} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="First Name"
                  required
                  icon={User}
                  placeholder="Jane"
                  value={formData.first_name}
                  onChange={(e) => setFormData({ ...formData, first_name: e.target.value })}
                />
                <Input
                  label="Last Name"
                  required
                  placeholder="Doe"
                  value={formData.last_name}
                  onChange={(e) => setFormData({ ...formData, last_name: e.target.value })}
                />
              </div>

              <Input
                label="Student Email Address"
                required
                type="email"
                icon={Mail}
                placeholder="student@example.edu"
                value={formData.email}
                onChange={(e) => setFormData({ ...formData, email: e.target.value })}
              />

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Mobile Number"
                  required
                  icon={Phone}
                  placeholder="+1 (555) 000-0000"
                  value={formData.mobile_number}
                  onChange={(e) => setFormData({ ...formData, mobile_number: e.target.value })}
                />
                <Input
                  label="City / Location"
                  required
                  icon={MapPin}
                  placeholder="New York, NY"
                  value={formData.location}
                  onChange={(e) => setFormData({ ...formData, location: e.target.value })}
                />
              </div>

              <Select
                label="Assigned Academic Class"
                required
                placeholder={loadingClasses ? 'Loading classes...' : 'Select your enrolled class'}
                options={classes}
                value={formData.class_id}
                onChange={(e) => setFormData({ ...formData, class_id: e.target.value })}
                helperText="Tests are distributed based on your assigned class"
              />

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Password"
                  required
                  type="password"
                  icon={Lock}
                  placeholder="••••••••••••"
                  value={formData.password}
                  onChange={(e) => setFormData({ ...formData, password: e.target.value })}
                />
                <Input
                  label="Confirm Password"
                  required
                  type="password"
                  placeholder="••••••••••••"
                  value={formData.confirm_password}
                  onChange={(e) => setFormData({ ...formData, confirm_password: e.target.value })}
                />
              </div>

              <Button
                type="submit"
                variant="primary"
                size="md"
                loading={loading}
                className="w-full mt-2"
              >
                Create Account & Proceed
              </Button>
            </form>
          )}

          {step === 2 && (
            <form onSubmit={handleVerifyOtp} className="space-y-5 text-center">
              <div className="space-y-2">
                <h3 className="text-lg font-bold text-slate-900">Enter Verification Code</h3>
                <p className="text-xs text-slate-500">
                  Please enter the 6-digit OTP code sent to <strong>{registeredEmail}</strong>
                </p>
              </div>

              <Input
                label="Verification Code"
                required
                maxLength={6}
                placeholder="123456"
                className="text-center text-lg tracking-widest font-mono"
                value={otp}
                onChange={(e) => setOtp(e.target.value)}
              />

              <Button type="submit" variant="primary" loading={loading} className="w-full">
                Verify Email Address
              </Button>

              <div className="text-center pt-2">
                <button
                  type="button"
                  onClick={handleResendOtp}
                  className="text-xs text-brand-600 font-semibold hover:underline"
                >
                  Didn't receive the code? Resend OTP
                </button>
              </div>
            </form>
          )}

          {step === 3 && (
            <div className="text-center py-6 space-y-4">
              <div className="w-14 h-14 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto">
                <CheckCircle2 className="w-8 h-8" />
              </div>
              <h3 className="text-xl font-bold text-slate-900">Registration Submitted</h3>
              <p className="text-xs text-slate-600 max-w-sm mx-auto leading-relaxed">
                Your email has been verified. In accordance with institutional policies, your admission is now pending administrator approval. Once approved, you can sign in to the Quizora 2.0 Android Mobile App to take exams and view released results.
              </p>
              <div className="pt-4 flex flex-col sm:flex-row justify-center gap-3">
                <Button variant="primary" onClick={() => navigate('/app')}>
                  Download Android APK
                </Button>
                <Button variant="outline" onClick={() => navigate('/')}>
                  Back to Home
                </Button>
              </div>
            </div>
          )}

          <div className="pt-4 border-t border-slate-100 text-center">
            <p className="text-xs text-slate-500">
              Need to recover your account?{' '}
              <Link to="/forgot-password" className="text-brand-600 font-semibold hover:underline">
                Recover Password or PIN
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
