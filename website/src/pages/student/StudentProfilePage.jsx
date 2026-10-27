import React, { useEffect, useState } from 'react';
import { User, Lock, KeyRound, BookOpen, Send, CheckCircle2, AlertCircle, Loader2 } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import { useAuth } from '../../context/AuthContext';
import { studentApi } from '../../services/api/student';
import { authApi } from '../../services/api/auth';
import { publicApi } from '../../services/api/public';

export default function StudentProfilePage() {
  const { user, refreshUser } = useAuth();

  const [profileData, setProfileData] = useState({
    first_name: '',
    last_name: '',
    mobile_number: '',
    location: '',
  });

  const [passwordData, setPasswordData] = useState({
    current_password: '',
    new_password: '',
    confirm_password: '',
  });

  const [pinData, setPinData] = useState({
    pin: '',
    confirm_pin: '',
  });

  // Transfer request modal
  const [transferModalOpen, setTransferModalOpen] = useState(false);
  const [classes, setClasses] = useState([]);
  const [targetClassId, setTargetClassId] = useState('');
  const [transferReason, setTransferReason] = useState('');
  const [transferLoading, setTransferLoading] = useState(false);

  // Status banners
  const [profileStatus, setProfileStatus] = useState({ type: '', text: '' });
  const [passwordStatus, setPasswordStatus] = useState({ type: '', text: '' });
  const [pinStatus, setPinStatus] = useState({ type: '', text: '' });
  const [transferStatus, setTransferStatus] = useState({ type: '', text: '' });

  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function loadProfile() {
      setLoading(true);
      try {
        const [profData, clsData] = await Promise.all([
          studentApi.getProfile(),
          publicApi.getActiveClasses(),
        ]);

        const u = profData?.user || profData;
        if (u) {
          setProfileData({
            first_name: u.first_name || '',
            last_name: u.last_name || '',
            mobile_number: u.mobile_number || '',
            location: u.location || '',
          });
        }

        const classList = clsData?.classes || (Array.isArray(clsData) ? clsData : []);
        setClasses(classList.map((c) => ({ value: c.id, label: `${c.class_name} (${c.academic_year || 'Current'})` })));
      } catch (err) {
        //
      } finally {
        setLoading(false);
      }
    }
    loadProfile();
  }, []);

  const handleUpdateProfile = async (e) => {
    e.preventDefault();
    setProfileStatus({ type: '', text: '' });
    try {
      await studentApi.updateProfile(profileData);
      setProfileStatus({ type: 'success', text: 'Profile information updated successfully.' });
      refreshUser();
    } catch (err) {
      setProfileStatus({ type: 'error', text: err.message || 'Failed to update profile.' });
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setPasswordStatus({ type: '', text: '' });
    if (passwordData.new_password !== passwordData.confirm_password) {
      setPasswordStatus({ type: 'error', text: 'New passwords do not match.' });
      return;
    }
    try {
      await authApi.changePassword(passwordData);
      setPasswordStatus({ type: 'success', text: 'Password successfully changed.' });
      setPasswordData({ current_password: '', new_password: '', confirm_password: '' });
    } catch (err) {
      setPasswordStatus({ type: 'error', text: err.message || 'Failed to change password.' });
    }
  };

  const handleSetPin = async (e) => {
    e.preventDefault();
    setPinStatus({ type: '', text: '' });
    if (pinData.pin !== pinData.confirm_pin) {
      setPinStatus({ type: 'error', text: 'PIN numbers do not match.' });
      return;
    }
    try {
      await authApi.setPin(pinData.pin, pinData.confirm_pin);
      setPinStatus({ type: 'success', text: 'Security PIN successfully configured.' });
      setPinData({ pin: '', confirm_pin: '' });
    } catch (err) {
      setPinStatus({ type: 'error', text: err.message || 'Failed to set security PIN.' });
    }
  };

  const handleTransferRequest = async (e) => {
    e.preventDefault();
    if (!targetClassId) return;
    setTransferLoading(true);
    setTransferStatus({ type: '', text: '' });
    try {
      await studentApi.submitProfileRequest({
        targetClassId,
        reason: transferReason.trim(),
      });
      setTransferStatus({ type: 'success', text: 'Transfer request submitted for faculty review.' });
      setTransferModalOpen(false);
      setTransferReason('');
    } catch (err) {
      alert(err.message || 'Failed to submit transfer request.');
    } finally {
      setTransferLoading(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto space-y-8">
      {/* Transfer Request Modal */}
      <Modal
        isOpen={transferModalOpen}
        onClose={() => setTransferModalOpen(false)}
        title="Request Academic Class Transfer"
        subtitle="Submit a change request to move to another academic cohort"
      >
        <form onSubmit={handleTransferRequest} className="space-y-4">
          <Select
            label="Target Class / Cohort"
            required
            placeholder="Select destination class"
            options={classes}
            value={targetClassId}
            onChange={(e) => setTargetClassId(e.target.value)}
          />

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Reason for Class Transfer <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={3}
              required
              placeholder="e.g. Approved major transfer from Department of Information Technology..."
              value={transferReason}
              onChange={(e) => setTransferReason(e.target.value)}
              className="w-full text-xs p-2.5 rounded-lg border border-slate-300 focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button size="sm" variant="outline" onClick={() => setTransferModalOpen(false)}>
              Cancel
            </Button>
            <Button size="sm" variant="primary" type="submit" loading={transferLoading}>
              Submit Transfer Request
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Student Account & Security</h1>
          <p className="text-xs text-slate-500">
            Manage your personal academic profile, security PIN, and cohort credentials
          </p>
        </div>
        <Button
          size="sm"
          variant="outline"
          icon={BookOpen}
          onClick={() => setTransferModalOpen(true)}
        >
          Request Class Transfer
        </Button>
      </div>

      {transferStatus.text && (
        <div className="p-4 bg-emerald-50 border border-emerald-200 text-xs text-emerald-800 rounded-xl flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
          <span>{transferStatus.text}</span>
        </div>
      )}

      {/* Profile & PIN Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Profile Details */}
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
            <User className="w-5 h-5 text-brand-600" />
            <h3 className="text-sm font-bold text-slate-900">Personal Information</h3>
          </div>

          {profileStatus.text && (
            <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
              profileStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
            }`}>
              {profileStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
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
              label="Contact Mobile"
              placeholder="+1 (555) 000-0000"
              value={profileData.mobile_number}
              onChange={(e) => setProfileData({ ...profileData, mobile_number: e.target.value })}
            />

            <Input
              label="Location / City"
              placeholder="City, State"
              value={profileData.location}
              onChange={(e) => setProfileData({ ...profileData, location: e.target.value })}
            />

            <div className="p-3 bg-slate-50 rounded-lg text-xs space-y-1">
              <span className="text-slate-400 font-bold uppercase text-[10px]">Academic Class</span>
              <p className="font-bold text-slate-800">{user?.class_name || 'Enrolled Class'}</p>
            </div>

            <Button type="submit" variant="primary" size="sm" className="w-full">
              Save Profile Changes
            </Button>
          </form>
        </div>

        {/* Security PIN & Password Column */}
        <div className="space-y-6">
          {/* 4-6 Digit Security PIN */}
          <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
            <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
              <KeyRound className="w-5 h-5 text-indigo-600" />
              <div>
                <h3 className="text-sm font-bold text-slate-900">4-6 Digit Security PIN</h3>
                <p className="text-[11px] text-slate-400">Used for quick mobile & web PIN sign-in</p>
              </div>
            </div>

            {pinStatus.text && (
              <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
                pinStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
              }`}>
                {pinStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
                <span>{pinStatus.text}</span>
              </div>
            )}

            <form onSubmit={handleSetPin} className="space-y-3">
              <div className="grid grid-cols-2 gap-3">
                <Input
                  label="New PIN"
                  required
                  type="password"
                  maxLength={6}
                  placeholder="••••"
                  value={pinData.pin}
                  onChange={(e) => setPinData({ ...pinData, pin: e.target.value })}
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
              </div>

              <Button type="submit" variant="outline" size="sm" className="w-full">
                Configure Security PIN
              </Button>
            </form>
          </div>

          {/* Change Password Card */}
          <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5">
            <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
              <Lock className="w-5 h-5 text-slate-700" />
              <h3 className="text-sm font-bold text-slate-900">Update Password</h3>
            </div>

            {passwordStatus.text && (
              <div className={`p-3 rounded-lg text-xs flex items-center gap-2 ${
                passwordStatus.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
              }`}>
                {passwordStatus.type === 'success' ? <CheckCircle2 className="w-4 h-4" /> : <AlertCircle className="w-4 h-4" />}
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
              <div className="grid grid-cols-2 gap-3">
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
              </div>

              <Button type="submit" variant="dark" size="sm" className="w-full bg-slate-900">
                Change Password
              </Button>
            </form>
          </div>
        </div>
      </div>
    </div>
  );
}
