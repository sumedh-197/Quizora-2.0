import React, { useEffect, useState } from 'react';
import { BookOpen, Plus, RefreshCw, Loader2, Calendar, Building, Users } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function ClassesPage() {
  const [classes, setClasses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState('');

  const [formData, setFormData] = useState({
    class_name: '',
    academic_year: `${new Date().getFullYear()}-${new Date().getFullYear() + 1}`,
    department: 'Computer Science',
  });

  const fetchClasses = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getClasses();
      const list = data?.classes || (Array.isArray(data) ? data : []);
      setClasses(list);
    } catch (err) {
      setError(err.message || 'Failed to fetch academic classes.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchClasses();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await adminApi.createClass({
        class_name: formData.class_name.trim(),
        academic_year: formData.academic_year.trim(),
        department: formData.department.trim(),
      });
      setCreateModalOpen(false);
      setFormData({
        class_name: '',
        academic_year: `${new Date().getFullYear()}-${new Date().getFullYear() + 1}`,
        department: 'Computer Science',
      });
      fetchClasses();
    } catch (err) {
      alert(err.message || 'Failed to create academic class.');
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Create Class Modal */}
      <Modal
        isOpen={createModalOpen}
        onClose={() => setCreateModalOpen(false)}
        title="Add Academic Class"
        subtitle="Define a cohort for test assignment and student enrollment"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Class / Cohort Name"
            required
            placeholder="e.g. CS Year 3 - Distributed Systems"
            value={formData.class_name}
            onChange={(e) => setFormData({ ...formData, class_name: e.target.value })}
          />

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Academic Year"
              required
              placeholder="2026-2027"
              value={formData.academic_year}
              onChange={(e) => setFormData({ ...formData, academic_year: e.target.value })}
            />
            <Input
              label="Department / Faculty"
              required
              placeholder="Computer Science"
              value={formData.department}
              onChange={(e) => setFormData({ ...formData, department: e.target.value })}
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
              Create Class
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Academic Classes & Batches</h1>
          <p className="text-xs text-slate-500">
            Structure academic cohorts, assign exam batches, and organize students
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchClasses}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setCreateModalOpen(true)}>
            New Class
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading academic classes...</p>
        </div>
      ) : classes.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="No classes created"
          description="Create your first academic class to begin enrolling students."
          actionLabel="Create Class"
          onAction={() => setCreateModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {classes.map((cls) => (
            <div
              key={cls.id}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 hover:shadow-md transition-shadow"
            >
              <div className="flex items-start justify-between">
                <div className="w-10 h-10 rounded-xl bg-indigo-50 text-brand-600 flex items-center justify-center font-bold">
                  <BookOpen className="w-5 h-5" />
                </div>
                <Badge variant={cls.is_active !== 0 ? 'green' : 'slate'} size="sm">
                  {cls.is_active !== 0 ? 'ACTIVE' : 'INACTIVE'}
                </Badge>
              </div>

              <div>
                <h3 className="text-base font-bold text-slate-900">{cls.class_name}</h3>
                <p className="text-xs text-slate-500 mt-1 flex items-center gap-2">
                  <Building className="w-3.5 h-3.5 text-slate-400" />
                  <span>{cls.department || 'General Faculty'}</span>
                </p>
              </div>

              <div className="pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
                <span className="flex items-center gap-1.5">
                  <Calendar className="w-3.5 h-3.5 text-slate-400" />
                  <span>{cls.academic_year || 'Current Year'}</span>
                </span>
                <span className="font-semibold text-slate-700">Class ID: #{cls.id}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
