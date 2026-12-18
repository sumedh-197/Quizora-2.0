import React, { useEffect, useState } from 'react';
import { Layers, Plus, Trash2, Users, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function GroupsPage() {
  const [groups, setGroups] = useState([]);
  const [allStudents, setAllStudents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState({ group_name: '', description: '' });
  const [saving, setSaving] = useState(false);

  const [selectedGroup, setSelectedGroup] = useState(null);
  const [members, setMembers] = useState([]);
  const [selectedStudentId, setSelectedStudentId] = useState('');

  const loadData = async () => {
    setLoading(true);
    try {
      const [gRes, sRes] = await Promise.all([
        adminApi.getGroups(),
        adminApi.getStudents({ approval_status: 'APPROVED' }),
      ]);
      setGroups(gRes?.groups || []);
      setAllStudents(sRes?.students || []);
    } catch (err) {
      setError(err?.message || 'Failed to load student groups.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await adminApi.createGroup({
        group_name: form.group_name,
        name: form.group_name,
        description: form.description,
      });
      setShowCreate(false);
      setForm({ group_name: '', description: '' });
      loadData();
    } catch (err) {
      setError(err?.message || 'Failed to create group.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await adminApi.deleteGroup(id);
      setGroups((prev) => prev.filter((g) => g.id !== id));
    } catch (err) {
      setError(err?.message || 'Failed to delete group.');
    }
  };

  const openMembers = async (group) => {
    setSelectedGroup(group);
    try {
      const res = await adminApi.getGroupMembers(group.id);
      setMembers(res?.members || res?.students || []);
    } catch (err) {
      setError(err?.message || 'Failed to load group members.');
    }
  };

  const handleMemberAction = async (studentId, action) => {
    if (!selectedGroup || !studentId) return;
    try {
      await adminApi.updateGroupMembers({
        groupId: selectedGroup.id,
        studentIds: [Number(studentId)],
        action,
      });
      openMembers(selectedGroup);
      setSelectedStudentId('');
    } catch (err) {
      setError(err?.message || 'Failed to update group members.');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Student Groups</h1>
          <p className="text-xs text-slate-500 mt-0.5">Organize cross-class cohorts for targeted exams and broadcasts</p>
        </div>
        <Button variant="primary" icon={Plus} onClick={() => setShowCreate(true)}>
          Create Group
        </Button>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        {loading ? (
          <div className="flex justify-center py-12">
            <Loader2 className="w-6 h-6 animate-spin text-brand-600" />
          </div>
        ) : groups.length === 0 ? (
          <EmptyState icon={Layers} title="No groups created" description="Create custom groups to assign tests or announcements to subsets of students." />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {groups.map((g) => (
              <div key={g.id} className="p-5 rounded-2xl border border-slate-200 bg-white flex flex-col justify-between gap-4">
                <div>
                  <h3 className="text-base font-bold text-slate-900">{g.group_name || g.name}</h3>
                  <p className="text-xs text-slate-500 mt-1">{g.description || 'No description provided'}</p>
                </div>
                <div className="flex items-center justify-between pt-3 border-t border-slate-100">
                  <Button size="xs" variant="outline" icon={Users} onClick={() => openMembers(g)}>
                    Manage Members
                  </Button>
                  <Button size="xs" variant="ghost" icon={Trash2} className="text-rose-600" onClick={() => handleDelete(g.id)}>
                    Delete
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Create Student Group">
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Group Name"
            required
            value={form.group_name}
            onChange={(e) => setForm({ ...form, group_name: e.target.value })}
            placeholder="e.g., Honors Math Cohort"
          />
          <Input
            label="Description"
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
            placeholder="Optional description..."
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
            <Button type="submit" variant="primary" loading={saving}>Create Group</Button>
          </div>
        </form>
      </Modal>

      <Modal
        isOpen={!!selectedGroup}
        onClose={() => setSelectedGroup(null)}
        title={`Members: ${selectedGroup?.group_name || selectedGroup?.name || ''}`}
        size="lg"
      >
        <div className="space-y-4">
          <div className="flex gap-2">
            <select
              value={selectedStudentId}
              onChange={(e) => setSelectedStudentId(e.target.value)}
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
            >
              <option value="">Select approved student to add...</option>
              {allStudents.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.first_name} {s.last_name} ({s.email})
                </option>
              ))}
            </select>
            <Button variant="primary" size="sm" onClick={() => handleMemberAction(selectedStudentId, 'ADD')} disabled={!selectedStudentId}>
              Add
            </Button>
          </div>

          <div className="divide-y divide-slate-100 max-h-72 overflow-y-auto">
            {members.length === 0 ? (
              <p className="text-xs text-slate-500 py-4 text-center">No members in this group yet.</p>
            ) : (
              members.map((m) => (
                <div key={m.id || m.user_id} className="py-2.5 flex items-center justify-between">
                  <div>
                    <p className="text-sm font-semibold text-slate-900">{m.first_name} {m.last_name}</p>
                    <p className="text-xs text-slate-500">{m.email}</p>
                  </div>
                  <Button
                    size="xs"
                    variant="ghost"
                    className="text-rose-600"
                    onClick={() => handleMemberAction(m.id || m.user_id, 'REMOVE')}
                  >
                    Remove
                  </Button>
                </div>
              ))
            )}
          </div>
        </div>
      </Modal>
    </div>
  );
}
