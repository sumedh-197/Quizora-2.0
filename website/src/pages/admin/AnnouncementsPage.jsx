import React, { useEffect, useState } from 'react';
import { Megaphone, Send, Loader2, AlertCircle, CheckCircle2 } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function AnnouncementsPage() {
  const [announcements, setAnnouncements] = useState([]);
  const [classes, setClasses] = useState([]);
  const [groups, setGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [form, setForm] = useState({
    title: '',
    message: '',
    category: 'GENERAL',
    class_id: '',
    group_id: '',
  });

  const loadData = async () => {
    setLoading(true);
    try {
      const [aRes, cRes, gRes] = await Promise.all([
        adminApi.getAnnouncements(),
        adminApi.getClasses(),
        adminApi.getGroups(),
      ]);
      setAnnouncements(aRes?.announcements || aRes?.notifications || []);
      setClasses(cRes?.classes || []);
      setGroups(gRes?.groups || []);
    } catch (err) {
      setError(err?.message || 'Failed to load announcements.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleBroadcast = async (e) => {
    e.preventDefault();
    setSending(true);
    setError('');
    setSuccess('');
    try {
      const payload = {
        title: form.title.trim(),
        message: form.message.trim(),
        category: form.category,
        target_role: 'STUDENT',
      };
      if (form.class_id) payload.class_id = Number(form.class_id);
      if (form.group_id) payload.group_id = Number(form.group_id);

      const res = await adminApi.broadcastNotification(payload);
      setSuccess(`Announcement sent to ${res?.recipients_count ?? 'all'} recipient(s).`);
      setForm({ title: '', message: '', category: 'GENERAL', class_id: '', group_id: '' });
      loadData();
    } catch (err) {
      setError(err?.message || 'Broadcast failed.');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Announcements & Broadcasts</h1>
        <p className="text-xs text-slate-500 mt-0.5">Publish notices to all students, specific classes, or study groups</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}
      {success && (
        <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{success}</span>
        </div>
      )}

      <Card title="Compose Broadcast">
        <form onSubmit={handleBroadcast} className="space-y-4">
          <Input
            label="Announcement Title"
            required
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
            placeholder="e.g., Midterm Schedule Updated"
          />
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <Select
              label="Category"
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
              options={[
                { value: 'GENERAL', label: 'General Notice' },
                { value: 'EXAM', label: 'Examination Alert' },
                { value: 'RESULT', label: 'Result Update' },
              ]}
            />
            <Select
              label="Target Class (Optional)"
              placeholder="All Classes"
              value={form.class_id}
              onChange={(e) => setForm({ ...form, class_id: e.target.value })}
              options={classes.map((c) => ({ value: c.id, label: c.class_name }))}
            />
            <Select
              label="Target Group (Optional)"
              placeholder="All Groups"
              value={form.group_id}
              onChange={(e) => setForm({ ...form, group_id: e.target.value })}
              options={groups.map((g) => ({ value: g.id, label: g.group_name || g.name }))}
            />
          </div>
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Message</label>
            <textarea
              rows={3}
              required
              value={form.message}
              onChange={(e) => setForm({ ...form, message: e.target.value })}
              placeholder="Write your announcement message..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
            />
          </div>
          <Button type="submit" variant="primary" icon={Send} loading={sending}>
            Broadcast Announcement
          </Button>
        </form>
      </Card>

      <Card title="Sent Announcements">
        {loading ? (
          <div className="flex justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : announcements.length === 0 ? (
          <EmptyState icon={Megaphone} title="No broadcasts yet" description="Announcements sent to students will appear in this log." />
        ) : (
          <div className="divide-y divide-slate-100">
            {announcements.map((a) => (
              <div key={a.id} className="py-4 space-y-1">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <h3 className="text-sm font-bold text-slate-900">{a.title}</h3>
                    <Badge variant="indigo">{a.category || 'GENERAL'}</Badge>
                  </div>
                  <span className="text-xs text-slate-400">{formatDateTime(a.created_at)}</span>
                </div>
                <p className="text-xs text-slate-600">{a.message}</p>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
