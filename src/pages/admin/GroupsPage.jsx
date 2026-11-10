import React, { useEffect, useState } from 'react';
import { FolderTree, Plus, Trash2, Users, RefreshCw, Loader2, UserPlus, X } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function GroupsPage() {
  const [groups, setGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  // Group creation form
  const [groupName, setGroupName] = useState('');
  const [groupDesc, setGroupDesc] = useState('');

  // Members modal
  const [activeGroup, setActiveGroup] = useState(null);
  const [members, setMembers] = useState([]);
  const [loadingMembers, setLoadingMembers] = useState(false);

  const fetchGroups = async () => {
    setLoading(true);
    try {
      const data = await adminApi.getGroups();
      const list = data?.groups || (Array.isArray(data) ? data : []);
      setGroups(list);
    } catch (err) {
      // Handle error
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchGroups();
  }, []);

  const handleCreateGroup = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await adminApi.createGroup({
        group_name: groupName.trim(),
        name: groupName.trim(),
        description: groupDesc.trim(),
      });
      setCreateModalOpen(false);
      setGroupName('');
      setGroupDesc('');
      fetchGroups();
    } catch (err) {
      alert(err.message || 'Failed to create group.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDeleteGroup = async (groupId) => {
    if (!window.confirm('Are you sure you want to delete this group?')) return;
    try {
      await adminApi.deleteGroup(groupId);
      setGroups(groups.filter((g) => g.id !== groupId));
    } catch (err) {
      alert(err.message || 'Failed to delete group.');
    }
  };

  const handleOpenMembers = async (group) => {
    setActiveGroup(group);
    setLoadingMembers(true);
    try {
      const data = await adminApi.getGroupMembers(group.id);
      setMembers(data?.members || (Array.isArray(data) ? data : []));
    } catch (err) {
      setMembers([]);
    } finally {
      setLoadingMembers(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Create Group Modal */}
      <Modal
        isOpen={createModalOpen}
        onClose={() => setCreateModalOpen(false)}
        title="Create Student Group"
        subtitle="Group students across classes for custom test distributions"
      >
        <form onSubmit={handleCreateGroup} className="space-y-4">
          <Input
            label="Group Name"
            required
            placeholder="e.g. Honors Project Cohort"
            value={groupName}
            onChange={(e) => setGroupName(e.target.value)}
          />

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Description
            </label>
            <textarea
              rows={3}
              placeholder="e.g. Students participating in extracurricular research..."
              value={groupDesc}
              onChange={(e) => setGroupDesc(e.target.value)}
              className="w-full rounded-lg border border-slate-300 p-2.5 text-xs focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-3">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setCreateModalOpen(false)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="primary"
              size="sm"
              loading={actionLoading}
            >
              Create Group
            </Button>
          </div>
        </form>
      </Modal>

      {/* Members Modal */}
      <Modal
        isOpen={!!activeGroup}
        onClose={() => setActiveGroup(null)}
        title={activeGroup?.name || activeGroup?.group_name || 'Group Members'}
        subtitle="Assigned students in this group"
      >
        <div className="space-y-4">
          {loadingMembers ? (
            <div className="py-8 flex justify-center">
              <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
            </div>
          ) : members.length === 0 ? (
            <p className="text-xs text-slate-500 text-center py-6">
              No students are currently in this group.
            </p>
          ) : (
            <div className="space-y-2 max-h-64 overflow-y-auto divide-y divide-slate-100">
              {members.map((m) => (
                <div key={m.id} className="py-2 flex items-center justify-between text-xs">
                  <div>
                    <p className="font-semibold text-slate-800">{m.first_name} {m.last_name}</p>
                    <p className="text-[11px] text-slate-400">{m.email}</p>
                  </div>
                  <Badge variant="slate" size="sm">{m.class_name || 'Student'}</Badge>
                </div>
              ))}
            </div>
          )}
        </div>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Student Groups</h1>
          <p className="text-xs text-slate-500">
            Define custom cross-class clusters for targeted examinations
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchGroups}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setCreateModalOpen(true)}>
            New Group
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading student groups...</p>
        </div>
      ) : groups.length === 0 ? (
        <EmptyState
          icon={FolderTree}
          title="No student groups created"
          description="Create groups to assign tests to specific sets of students regardless of class."
          actionLabel="Create Group"
          onAction={() => setCreateModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {groups.map((group) => (
            <div
              key={group.id}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 flex flex-col justify-between"
            >
              <div className="space-y-3">
                <div className="flex items-start justify-between">
                  <div className="w-10 h-10 rounded-xl bg-purple-50 text-purple-600 flex items-center justify-center font-bold">
                    <FolderTree className="w-5 h-5" />
                  </div>
                  <button
                    onClick={() => handleDeleteGroup(group.id)}
                    className="p-1.5 rounded text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>

                <div>
                  <h3 className="text-base font-bold text-slate-900">
                    {group.name || group.group_name}
                  </h3>
                  <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                    {group.description || 'No description provided.'}
                  </p>
                </div>
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-between">
                <span className="text-xs text-slate-500">ID #{group.id}</span>
                <Button
                  size="sm"
                  variant="ghost"
                  icon={Users}
                  onClick={() => handleOpenMembers(group)}
                >
                  View Members
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
