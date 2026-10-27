import React, { useEffect, useState } from 'react';
import { Bell, Send, CheckCircle2, AlertCircle, Users, BookOpen, FolderTree } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';

export default function AnnouncementsPage() {
  const [classes, setClasses] = useState([]);
  const [groups, setGroups] = useState([]);

  const [formData, setFormData] = useState({
    title: '',
    message: '',
    category: 'EXAM',
    targetType: 'ALL', // 'ALL' | 'CLASS' | 'GROUP'
    targetId: '',
  });

  const [loading, setLoading] = useState(false);
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  useEffect(() => {
    Promise.all([adminApi.getClasses(), adminApi.getGroups()]).then(([clsData, grpData]) => {
      const clsList = clsData?.classes || (Array.isArray(clsData) ? clsData : []);
      const grpList = grpData?.groups || (Array.isArray(grpData) ? grpData : []);
      setClasses(clsList);
      setGroups(grpList);
    });
  }, []);

  const handleBroadcast = async (e) => {
    e.preventDefault();
    setLoading(true);
    setStatusMessage({ type: '', text: '' });

    const payload = {
      title: formData.title.trim(),
      message: formData.message.trim(),
      category: formData.category,
    };

    if (formData.targetType === 'CLASS') {
      payload.class_id = formData.targetId;
    } else if (formData.targetType === 'GROUP') {
      payload.group_id = formData.targetId;
    }

    try {
      const res = await adminApi.broadcastNotification(payload);
      setStatusMessage({
        type: 'success',
        text: `Broadcast sent! Delivered to ${res?.recipients_count ?? 'targeted'} enrolled student devices.`,
      });
      setFormData({
        title: '',
        message: '',
        category: 'EXAM',
        targetType: 'ALL',
        targetId: '',
      });
    } catch (err) {
      setStatusMessage({
        type: 'error',
        text: err.message || 'Failed to dispatch broadcast announcement.',
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Institutional Broadcasts & FCM</h1>
        <p className="text-xs text-slate-500">
          Send real-time alerts and Firebase Cloud Messaging push notifications to student devices
        </p>
      </div>

      {statusMessage.text && (
        <div className={`p-4 rounded-xl text-xs flex items-center gap-2 ${
          statusMessage.type === 'success'
            ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
            : 'bg-rose-50 text-rose-800 border border-rose-200'
        }`}>
          {statusMessage.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
          ) : (
            <AlertCircle className="w-4 h-4 shrink-0 text-rose-600" />
          )}
          <span>{statusMessage.text}</span>
        </div>
      )}

      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-6">
        <form onSubmit={handleBroadcast} className="space-y-4">
          <Input
            label="Announcement Title"
            required
            placeholder="e.g. Schedule Change: CS301 Midterm Examination"
            value={formData.title}
            onChange={(e) => setFormData({ ...formData, title: e.target.value })}
          />

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                Category
              </label>
              <select
                value={formData.category}
                onChange={(e) => setFormData({ ...formData, category: e.target.value })}
                className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
              >
                <option value="EXAM">Examination Notice</option>
                <option value="GENERAL">General Academic</option>
                <option value="URGENT">Urgent Alert</option>
                <option value="SYSTEM">Platform Maintenance</option>
              </select>
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                Target Audience
              </label>
              <select
                value={formData.targetType}
                onChange={(e) => setFormData({ ...formData, targetType: e.target.value, targetId: '' })}
                className="w-full text-xs p-2.5 rounded-lg border border-slate-300 bg-white"
              >
                <option value="ALL">All Active Students (Campus-Wide)</option>
                <option value="CLASS">Specific Academic Class</option>
                <option value="GROUP">Specific Student Group</option>
              </select>
            </div>
          </div>

          {formData.targetType === 'CLASS' && (
            <Select
              label="Select Target Class"
              required
              options={classes.map((c) => ({ value: c.id, label: c.class_name }))}
              value={formData.targetId}
              onChange={(e) => setFormData({ ...formData, targetId: e.target.value })}
            />
          )}

          {formData.targetType === 'GROUP' && (
            <Select
              label="Select Target Group"
              required
              options={groups.map((g) => ({ value: g.id, label: g.name || g.group_name }))}
              value={formData.targetId}
              onChange={(e) => setFormData({ ...formData, targetId: e.target.value })}
            />
          )}

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Message Body <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={4}
              required
              placeholder="Provide complete details. This message will be recorded in student portals and pushed to connected Android devices."
              value={formData.message}
              onChange={(e) => setFormData({ ...formData, message: e.target.value })}
              className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="pt-2 flex justify-end">
            <Button
              type="submit"
              variant="primary"
              size="md"
              icon={Send}
              loading={loading}
            >
              Broadcast Notification
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
}
