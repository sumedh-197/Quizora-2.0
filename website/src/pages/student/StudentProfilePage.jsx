import React, { useEffect, useState } from 'react';
import { User, Lock, KeyRound, Send, CheckCircle2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { studentApi } from '../../services/api/student';
import { publicApi } from '../../services/api/public';
import { authApi } from '../../services/api/auth';
import { useAuth } from '../../context/AuthContext';

export default function StudentProfilePage() {
  const { user, refreshUser } = useAuth();
  const [profile, setProfile] = useState({ first_name: '', last_name: '', mobile_number: '', location: '' });
  const [classes, setClasses] = useState([]);
  const [requests, setRequests] = useState([]);
  const [classReq, setClassReq] = useState({ target_class_id: '', reason: '' });
  const [passwords, setPasswords] = useState({ current_password: '', new_password: '', confirm_password: '' });
  const [pinForm, setPinForm] = useState({ pin: '', confirm_pin: '' });
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    Promise.all([
      studentApi.getProfile().catch(() => null),
      publicApi.getActiveClasses().catch(() => null),
      studentApi.getProfileRequests().catch(() => null),
    ]).then(([pRes, cRes, rRes]) => {
      const p = pRes?.profile || user || {};
      setProfile({
        first_name: p.first_name || '',
        last_name: p.last_name || '',
        mobile_number: p.mobile_number || '',
        location: p.location || '',
      });
      setClasses(cRes?.classes || []);
      setRequests(rRes?.requests || []);
    });
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setMsg('');
    try {
      await studentApi.updateProfile(profile);
      await refreshUser();
      setMsg('Profile updated successfully.');
    } catch (err) {
      setError(err?.message || 'Failed to update profile.');
    } finally {
      setSaving(false);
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
    setSaving(true);
    try {
      await authApi.changePassword(passwords);
      setPasswords({ current_password: '', new_password: '', confirm_password: '' });
      setMsg('Password updated successfully.');
    } catch (err) {
      setError(err?.message || 'Failed to update password.');
    } finally {
      setSaving(false);
    }
  };

  const handleSetPin = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    if (pinForm.pin !== pinForm.confirm_pin) {
      setError('PINs do not match.');
      return;
    }
    setSaving(true);
    try {
      await authApi.setPin(pinForm.pin, pinForm.confirm_pin);
      setPinForm({ pin: '', confirm_pin: '' });
      await refreshUser();
      setMsg('Security PIN configured successfully.');
    } catch (err) {
      setError(err?.message || 'Failed to set Security PIN.');
    } finally {
      setSaving(false);
    }
  };

  const handleClassRequest = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    setSaving(true);
    try {
      await studentApi.submitProfileRequest({
        targetClassId: Number(classReq.target_class_id),
        reason: classReq.reason.trim(),
      });
      setClassReq({ target_class_id: '', reason: '' });
      const rRes = await studentApi.getProfileRequests();
      setRequests(rRes?.requests || []);
      setMsg('Class change request submitted for administrator approval.');
    } catch (err) {
      setError(err?.message || 'Failed to submit class change request.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">My Profile & Security</h1>
        <p className="text-xs text-slate-500 mt-0.5">Manage personal information, class transfer requests, password, and Security PIN</p>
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
        <Card title="Candidate Details">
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
            <Input
              label="Location"
              value={profile.location}
              onChange={(e) => setProfile({ ...profile, location: e.target.value })}
            />
            <Button type="submit" variant="primary" icon={User} loading={saving}>
              Save Profile
            </Button>
          </form>
        </Card>

        <Card title="Class Transfer Request">
          <form onSubmit={handleClassRequest} className="space-y-4">
            <Select
              label="Target Class"
              required
              placeholder="Select target class..."
              value={classReq.target_class_id}
              onChange={(e) => setClassReq({ ...classReq, target_class_id: e.target.value })}
              options={classes.map((c) => ({ value: c.id, label: c.class_name }))}
            />
            <Input
              label="Reason"
              required
              value={classReq.reason}
              onChange={(e) => setClassReq({ ...classReq, reason: e.target.value })}
              placeholder="Reason for requesting class transfer"
            />
            <Button type="submit" variant="outline" icon={Send} loading={saving}>
              Submit Transfer Request
            </Button>
          </form>

          {requests.length > 0 && (
            <div className="mt-5 pt-4 border-t border-slate-100 space-y-2">
              <p className="text-xs font-bold text-slate-600">Recent Requests</p>
              {requests.map((r) => (
                <div key={r.id} className="flex items-center justify-between text-xs">
                  <span className="text-slate-700">{r.target_class_name || `Class #${r.target_class_id}`}</span>
                  <Badge variant={r.status === 'APPROVED' ? 'success' : r.status === 'REJECTED' ? 'danger' : 'warning'}>
                    {r.status}
                  </Badge>
                </div>
              ))}
            </div>
          )}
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
              label="Confirm Password"
              type="password"
              required
              value={passwords.confirm_password}
              onChange={(e) => setPasswords({ ...passwords, confirm_password: e.target.value })}
            />
            <Button type="submit" variant="outline" icon={Lock} loading={saving}>
              Update Password
            </Button>
          </form>
        </Card>

        <Card title="Security PIN Setup">
          <form onSubmit={handleSetPin} className="space-y-4">
            <Input
              label="4–6 Digit Security PIN"
              type="password"
              maxLength={6}
              required
              value={pinForm.pin}
              onChange={(e) => setPinForm({ ...pinForm, pin: e.target.value })}
            />
            <Input
              label="Confirm Security PIN"
              type="password"
              maxLength={6}
              required
              value={pinForm.confirm_pin}
              onChange={(e) => setPinForm({ ...pinForm, confirm_pin: e.target.value })}
            />
            <Button type="submit" variant="outline" icon={KeyRound} loading={saving}>
              {user?.has_pin ? 'Update Security PIN' : 'Set Security PIN'}
            </Button>
          </form>
        </Card>
      </div>
    </div>
  );
}
