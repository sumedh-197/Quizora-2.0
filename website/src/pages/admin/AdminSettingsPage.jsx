import React, { useEffect, useState } from 'react';
import { Settings, Lock, KeyRound, CheckCircle2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import { adminApi } from '../../services/api/admin';
import { authApi } from '../../services/api/auth';
import { useAuth } from '../../context/AuthContext';

export default function AdminSettingsPage() {
  const { user, refreshUser } = useAuth();
  const [profile, setProfile] = useState({ first_name: '', last_name: '', mobile_number: '' });
  const [passwords, setPasswords] = useState({ current_password: '', new_password: '', confirm_password: '' });
  const [pinForm, setPinForm] = useState({ pin: '', confirm_pin: '' });
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPass, setSavingPass] = useState(false);
  const [savingPin, setSavingPin] = useState(false);
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    adminApi
      .getProfile()
      .then((res) => {
        const p = res?.profile || res?.user || user || {};
        setProfile({
          first_name: p.first_name || '',
          last_name: p.last_name || '',
          mobile_number: p.mobile_number || '',
        });
      })
      .catch(() => {
        if (user) {
          setProfile({
            first_name: user.first_name || '',
            last_name: user.last_name || '',
            mobile_number: user.mobile_number || '',
          });
        }
      });
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSavingProfile(true);
    setError('');
    setMsg('');
    try {
      await adminApi.updateProfile(profile);
      await refreshUser();
      setMsg('Administrator profile updated.');
    } catch (err) {
      setError(err?.message || 'Failed to update profile.');
    } finally {
      setSavingProfile(false);
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    if (passwords.new_password !== passwords.confirm_password) {
      setError('New passwords do not match.');
      return;
    }
    setSavingPass(true);
    try {
      await authApi.changePassword(passwords);
      setPasswords({ current_password: '', new_password: '', confirm_password: '' });
      setMsg('Administrator password updated.');
    } catch (err) {
      setError(err?.message || 'Failed to update password.');
    } finally {
      setSavingPass(false);
    }
  };

  const handleSetPin = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    if (pinForm.pin !== pinForm.confirm_pin) {
      setError('Security PINs do not match.');
      return;
    }
    setSavingPin(true);
    try {
      await authApi.setPin(pinForm.pin, pinForm.confirm_pin);
      setPinForm({ pin: '', confirm_pin: '' });
      setMsg('Security PIN updated.');
    } catch (err) {
      setError(err?.message || 'Failed to set Security PIN.');
    } finally {
      setSavingPin(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Administrator Settings</h1>
        <p className="text-xs text-slate-500 mt-0.5">Manage faculty profile, password, and Security PIN</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}
      {msg && (
        <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{msg}</span>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <Card title="Profile Information">
          <form onSubmit={handleSaveProfile} className="space-y-4">
            <div className="grid grid-cols-2 gap-4">
              <Input
                label="First Name"
                required
                value={profile.first_name}
                onChange={(e) => setProfile({ ...profile, first_name: e.target.value })}
              />
              <Input
                label="Last Name"
                required
                value={profile.last_name}
                onChange={(e) => setProfile({ ...profile, last_name: e.target.value })}
              />
            </div>
            <Input
              label="Mobile Number"
              value={profile.mobile_number}
              onChange={(e) => setProfile({ ...profile, mobile_number: e.target.value })}
            />
            <Button type="submit" variant="primary" icon={Settings} loading={savingProfile}>
              Save Profile
            </Button>
          </form>
        </Card>

        <Card title="Change Password">
          <form onSubmit={handleChangePassword} className="space-y-4">
            <Input
              label="Current Password"
              type="password"
              required
              value={passwords.current_password}
              onChange={(e) => setPasswords({ ...passwords, current_password: e.target.value })}
            />
            <Input
              label="New Password"
              type="password"
              required
              value={passwords.new_password}
              onChange={(e) => setPasswords({ ...passwords, new_password: e.target.value })}
            />
            <Input
              label="Confirm New Password"
              type="password"
              required
              value={passwords.confirm_password}
              onChange={(e) => setPasswords({ ...passwords, confirm_password: e.target.value })}
            />
            <Button type="submit" variant="outline" icon={Lock} loading={savingPass}>
              Update Password
            </Button>
          </form>
        </Card>

        <Card title="Administrator Security PIN">
          <form onSubmit={handleSetPin} className="space-y-4">
            <Input
              label="New 4–6 Digit PIN"
              type="password"
              maxLength={6}
              required
              value={pinForm.pin}
              onChange={(e) => setPinForm({ ...pinForm, pin: e.target.value })}
            />
            <Input
              label="Confirm PIN"
              type="password"
              maxLength={6}
              required
              value={pinForm.confirm_pin}
              onChange={(e) => setPinForm({ ...pinForm, confirm_pin: e.target.value })}
            />
            <Button type="submit" variant="outline" icon={KeyRound} loading={savingPin}>
              Save Security PIN
            </Button>
          </form>
        </Card>
      </div>
    </div>
  );
}
