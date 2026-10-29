import React, { useEffect, useState } from 'react';
import { Bell, Send, CheckCircle2, AlertCircle, Users, BookOpen, FolderTree, RefreshCw, Loader2, Clock } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';

export default function AnnouncementsPage() {
  const [classes, setClasses] = useState([]);
  const [groups, setGroups] = useState([]);
  const [history, setHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(false);

  const [formData, setFormData] = useState({
    title: '',
    message: '',
    category: 'EXAM',
    targetType: 'ALL', // 'ALL' | 'CLASS' | 'GROUP'
    targetId: '',
  });

  const [loading, setLoading] = useState(false);
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  const loadInitialData = async () => {
    try {
      const [clsData, grpData] = await Promise.all([adminApi.getClasses(), adminApi.getGroups()]);
      const clsList = clsData?.classes || (Array.isArray(clsData) ? clsData : []);
      const grpList = grpData?.groups || (Array.isArray(grpData) ? grpData : []);
      setClasses(clsList);
      setGroups(grpList);
    } catch (err) {}
    fetchHistory();
  };

  const fetchHistory = async () => {
    setLoadingHistory(true);
    try {
      const res = await adminApi.getAnnouncements();
      const list = res?.announcements || (Array.isArray(res) ? res : []);
      setHistory(list);
    } catch (err) {
      setHistory([]);
    } finally {
      setLoadingHistory(false);
    }
  };

  useEffect(() => {
    loadInitialData();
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
      fetchHistory();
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
    <div className="max-w-4xl mx-auto space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Institutional Broadcasts & Announcements</h1>
          <p className="text-xs text-slate-500">
            Publish high-priority academic notices and FCM notifications directly to student devices
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchHistory}>
          Refresh
        </Button>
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

      {/* Broadcast Creation Form */}
      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-6">
        <h2 className="text-sm font-bold uppercase tracking-wider text-slate-800">New Broadcast Announcement</h2>
        <form onSubmit={handleBroadcast} className="space-y-4">
          <Input
            label="Announcement Title"
            required
            placeholder="e.g. Mandatory Midterm Test Schedule Released"
            value={formData.title}
            onChange={(e) => setFormData({ ...formData, title: e.target.value })}
          />

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Select
              label="Notification Category"
              options={[
                { value: 'EXAM', label: 'Examinations & Tests' },
                { value: 'SCHEDULE', label: 'Timetable & Dates' },
                { value: 'GENERAL', label: 'General Campus Notice' },
                { value: 'URGENT', label: 'Urgent Alert' },
              ]}
              value={formData.category}
              onChange={(e) => setFormData({ ...formData, category: e.target.value })}
            />

            <Select
              label="Audience Scope"
              options={[
                { value: 'ALL', label: 'All Active Students' },
                { value: 'CLASS', label: 'Specific Academic Class' },
                { value: 'GROUP', label: 'Specific Student Group' },
              ]}
              value={formData.targetType}
              onChange={(e) => setFormData({ ...formData, targetType: e.target.value, targetId: '' })}
            />
          </div>

          {formData.targetType === 'CLASS' && (
            <Select
              label="Select Target Class"
              required
              options={classes.map((c) => ({ value: c.id, label: `${c.class_name} (${c.academic_year || 'Current'})` }))}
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
              placeholder="Provide complete details. This notice will be recorded in student portals and delivered to registered devices."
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

      {/* Broadcast History Table */}
      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-sm font-bold uppercase tracking-wider text-slate-800">Broadcast History</h2>
            <p className="text-xs text-slate-500">Log of sent notices and delivery metrics</p>
          </div>
          <span className="text-xs font-semibold text-slate-400">Total: {history.length}</span>
        </div>

        {loadingHistory ? (
          <div className="py-12 flex flex-col items-center justify-center space-y-2">
            <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
            <p className="text-xs text-slate-400">Loading history logs...</p>
          </div>
        ) : history.length === 0 ? (
          <p className="text-xs text-slate-400 py-8 text-center">No broadcast announcements recorded yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50 text-[10px] uppercase font-bold text-slate-500">
                  <th className="py-3 px-3">Title & Message</th>
                  <th className="py-3 px-3">Category</th>
                  <th className="py-3 px-3">Recipients</th>
                  <th className="py-3 px-3">Read Status</th>
                  <th className="py-3 px-3 text-right">Sent Time</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {history.map((ann) => (
                  <tr key={ann.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-3 max-w-sm">
                      <p className="font-bold text-slate-900">{ann.title}</p>
                      <p className="text-[11px] text-slate-500 line-clamp-2 mt-0.5">{ann.message}</p>
                    </td>
                    <td className="py-3 px-3">
                      <Badge variant="blue" size="sm">{ann.category || 'NOTICE'}</Badge>
                    </td>
                    <td className="py-3 px-3 font-semibold text-slate-700">
                      {ann.recipients_count ?? 'All'} Students
                    </td>
                    <td className="py-3 px-3">
                      <span className="text-xs text-slate-600 font-medium">
                        {ann.read_count ?? 0} read
                      </span>
                    </td>
                    <td className="py-3 px-3 text-right text-[11px] text-slate-400 whitespace-nowrap">
                      {ann.created_at ? new Date(ann.created_at).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' }) : 'Recent'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
