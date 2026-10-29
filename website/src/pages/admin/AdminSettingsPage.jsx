import React, { useEffect, useState } from 'react';
import { Settings, User, Lock, Server, ShieldCheck, CheckCircle2, AlertCircle, KeyRound } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';
import { authApi } from '../../services/api/auth';
import { API_BASE_URL } from '../../services/api/client';
import { useAuth } from '../../context/AuthContext';

export default function AdminSettingsPage() {
  const { user, refreshUser } = useAuth();

  const [profileData, setProfileData] = useState({
    first_name: '',
    last_name: '',
    mobile_number: '',
  });

  const [passwordData, setPasswordData] = useState({
    current_password: '',
    new_password: '',
    confirm_password: '',
  });

  const [pinData, setPinData] = useState({
    current_pin: '',
    new_pin: '',
    confirm_pin: '',
  });

  const [hasPin, setHasPin] = useState(false);

  const [profileLoading, setProfileLoading] = useState(false);
  const [profileStatus, setProfileStatus] = useState({ type: '', text: '' });

  const [passwordLoading, setPasswordLoading] = useState(false);
  const [passwordStatus, setPasswordStatus] = useState({ type: '', text: '' });

  const [pinLoading, setPinLoading] = useState(false);
  const [pinStatus, setPinStatus] = useState({ type: '', text: '' });

  useEffect(() => {
    adminApi.getProfile()
      .then((data) => {
        const u = data?.profile || data?.user || data;
        if (u) {
          setProfileData({
            first_name: u.first_name || '',
            last_name: u.last_name || '',
            mobile_number: u.mobile_number || '',
          });
          setHasPin(!!u.has_pin || !!u.has_pin_configured);
        }
      })
      .catch(() => {});
  }, []);

  const handleUpdateProfile = async (e) => {
    e.preventDefault();
    setProfileLoading(true);
    setProfileStatus({ type: '', text: '' });
    try {
      await adminApi.updateProfile(profileData);
      setProfileStatus({ type: 'success', text: 'Profile details saved successfully.' });
      refreshUser();
    } catch (err) {
      setProfileStatus({ type: 'error', text: err.message || 'Failed to update profile.' });
    } finally {
      setProfileLoading(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setPasswordStatus({ type: '', text: '' });
    if (passwordData.new_password !== passwordData.confirm_password) {
      setPasswordStatus({ type: 'error', text: 'New passwords do not match.' });
      return;
    }
    setPasswordLoading(true);
    try {
      await authApi.changePassword(passwordData);
      setPasswordStatus({ type: 'success', text: 'Password successfully updated.' });
      setPasswordData({ current_password: '', new_password: '', confirm_password: '' });
    } catch (err) {
      setPasswordStatus({ type: 'error', text: err.message || 'Password update failed.' });
    } finally {
      setPasswordLoading(false);
    }
  };

  const handleSavePin = async (e) => {
    e.preventDefault();
    setPinStatus({ type: '', text: '' });

    if (pinData.new_pin !== pinData.confirm_pin) {
      setPinStatus({ type: 'error', text: 'Security PIN numbers do not match.' });
      return;
    }

    if (!/^\d{4,6}$/.test(pinData.new_pin)) {
      setPinStatus({ type: 'error', text: 'Security PIN must be 4 to 6 numeric digits.' });
      return;
    }

    setPinLoading(true);
    try {
      if (hasPin) {
        await authApi.changePin(pinData.current_pin, pinData.new_pin, pinData.confirm_pin);
        setPinStatus({ type: 'success', text: 'Security PIN changed successfully.' });
      } else {
        await authApi.setPin(pinData.new_pin, pinData.confirm_pin);
        setPinStatus({ type: 'success', text: 'Security PIN established successfully.' });
        setHasPin(true);
      }
      setPinData({ current_pin: '', new_pin: '', confirm_pin: '' });
      refreshUser();
    } catch (err) {
      setPinStatus({ type: 'error', text: err.message || 'Failed to update security PIN.' });
    } finally {
      setPinLoading(false);
    }
  };

  return (
    <div className="max-w-5xl mx-auto space-y-8">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">System & Account Settings</h1>
        <p className="text-xs text-slate-500">
          Manage administrator profile credentials, security PINs, and inspect live backend architecture
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {/* Profile Card */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
            <User className="w-5 h-5 text-brand-600" />
            <h3 className="text-sm font-bold text-slate-900">Administrator Profile</h3>
          </div>

          {profileStatus.text && (
            <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
              profileStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
            }`}>
              {profileStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
              <span>{profileStatus.text}</span>
            </div>
          )}

          <form onSubmit={handleUpdateProfile} className="space-y-4">
            <div className="grid grid-cols-2 gap-3">
              <Input
                label="First Name"
                required
                value={profileData.first_name}
                onChange={(e) => setProfileData({ ...profileData, first_name: e.target.value })}
              />
              <Input
                label="Last Name"
                required
                value={profileData.last_name}
                onChange={(e) => setProfileData({ ...profileData, last_name: e.target.value })}
              />
            </div>

            <Input
              label="Contact Number"
              placeholder="+1 (555) 000-0000"
              value={profileData.mobile_number}
              onChange={(e) => setProfileData({ ...profileData, mobile_number: e.target.value })}
            />

            <Button type="submit" variant="primary" size="sm" loading={profileLoading} className="w-full">
              Save Profile Details
            </Button>
          </form>
        </div>

        {/* Change Password Card */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
            <Lock className="w-5 h-5 text-brand-600" />
            <h3 className="text-sm font-bold text-slate-900">Change Admin Password</h3>
          </div>

          {passwordStatus.text && (
            <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
              passwordStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
            }`}>
              {passwordStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
              <span>{passwordStatus.text}</span>
            </div>
          )}

          <form onSubmit={handleChangePassword} className="space-y-3">
            <Input
              label="Current Password"
              required
              type="password"
              placeholder="••••••••••••"
              value={passwordData.current_password}
              onChange={(e) => setPasswordData({ ...passwordData, current_password: e.target.value })}
            />
            <Input
              label="New Password"
              required
              type="password"
              placeholder="••••••••••••"
              value={passwordData.new_password}
              onChange={(e) => setPasswordData({ ...passwordData, new_password: e.target.value })}
            />
            <Input
              label="Confirm Password"
              required
              type="password"
              placeholder="••••••••••••"
              value={passwordData.confirm_password}
              onChange={(e) => setPasswordData({ ...passwordData, confirm_password: e.target.value })}
            />

            <Button type="submit" variant="dark" size="sm" loading={passwordLoading} className="w-full bg-slate-900 mt-2">
              Save New Password
            </Button>
          </form>
        </div>

        {/* Security PIN Card */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
          <div className="flex items-center justify-between border-b border-slate-100 pb-3">
            <div className="flex items-center gap-2">
              <KeyRound className="w-5 h-5 text-brand-600" />
              <h3 className="text-sm font-bold text-slate-900">Security PIN</h3>
            </div>
            <Badge variant={hasPin ? 'green' : 'amber'} size="sm">
              {hasPin ? 'ACTIVE' : 'NOT SET'}
            </Badge>
          </div>

          {pinStatus.text && (
            <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
              pinStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
            }`}>
              {pinStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
              <span>{pinStatus.text}</span>
            </div>
          )}

          <form onSubmit={handleSavePin} className="space-y-3">
            {hasPin && (
              <Input
                label="Current PIN"
                required
                type="password"
                maxLength={6}
                placeholder="••••"
                value={pinData.current_pin}
                onChange={(e) => setPinData({ ...pinData, current_pin: e.target.value })}
              />
            )}
            <Input
              label={hasPin ? "New Security PIN (4-6 digits)" : "Set Security PIN (4-6 digits)"}
              required
              type="password"
              maxLength={6}
              placeholder="••••"
              value={pinData.new_pin}
              onChange={(e) => setPinData({ ...pinData, new_pin: e.target.value })}
            />
            <Input
              label="Confirm PIN"
              required
              type="password"
              maxLength={6}
              placeholder="••••"
              value={pinData.confirm_pin}
              onChange={(e) => setPinData({ ...pinData, confirm_pin: e.target.value })}
            />

            <Button type="submit" variant="primary" size="sm" loading={pinLoading} className="w-full mt-2">
              {hasPin ? "Update Security PIN" : "Establish Security PIN"}
            </Button>
          </form>
        </div>
      </div>

      {/* Backend & Diagnostics Box */}
      <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4 text-xs">
        <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
          <Server className="w-5 h-5 text-indigo-600" />
          <h3 className="text-sm font-bold text-slate-900">Backend Connectivity & Diagnostics</h3>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="p-3 bg-slate-50 rounded-lg">
            <p className="text-slate-400 font-bold uppercase text-[10px]">API Base URL</p>
            <p className="font-mono text-slate-800 font-semibold truncate mt-0.5">{API_BASE_URL}</p>
          </div>
          <div className="p-3 bg-slate-50 rounded-lg">
            <p className="text-slate-400 font-bold uppercase text-[10px]">Session Security</p>
            <p className="text-slate-800 font-semibold mt-0.5">SHA-256 Single-Device Enforced</p>
          </div>
          <div className="p-3 bg-slate-50 rounded-lg">
            <p className="text-slate-400 font-bold uppercase text-[10px]">Credential Scheme</p>
            <p className="text-slate-800 font-semibold mt-0.5">BCrypt 12 Multi-Salted</p>
          </div>
        </div>
      </div>
    </div>
  );
}
