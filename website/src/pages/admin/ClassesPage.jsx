import React, { useEffect, useState } from 'react';
import { BookOpen, Plus, Trash2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function ClassesPage() {
  const [classes, setClasses] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({ class_name: '', academic_year: '2026-27', department: '' });

  const loadClasses = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getClasses();
      setClasses(res?.classes || []);
    } catch (err) {
      setError(err?.message || 'Failed to load classes.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadClasses();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      await adminApi.createClass(form);
      setShowCreate(false);
      setForm({ class_name: '', academic_year: '2026-27', department: '' });
      loadClasses();
    } catch (err) {
      setError(err?.message || 'Failed to create class.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    setError('');
    try {
      await adminApi.deleteClass(id);
      setClasses((prev) => prev.filter((c) => c.id !== id));
    } catch (err) {
      setError(err?.message || 'Failed to delete class.');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Classes & Batches</h1>
          <p className="text-xs text-slate-500 mt-0.5">Define institutional academic cohorts for enrollment and test targeting</p>
        </div>
        <Button variant="primary" icon={Plus} onClick={() => setShowCreate(true)}>
          New Class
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
        ) : classes.length === 0 ? (
          <EmptyState icon={BookOpen} title="No classes defined" description="Create your first academic class to assign students and tests." />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {classes.map((c) => (
              <div key={c.id} className="p-4 rounded-2xl border border-slate-200 bg-slate-50/50 flex flex-col justify-between gap-4">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <h3 className="text-base font-bold text-slate-900">{c.class_name}</h3>
                    <Badge variant={c.is_active !== false ? 'success' : 'default'}>
                      {c.academic_year || 'Active'}
                    </Badge>
                  </div>
                  <p className="text-xs text-slate-500 mt-1">{c.department || 'General Department'}</p>
                  {c.student_count !== undefined && (
                    <p className="text-xs font-semibold text-brand-600 mt-2">{c.student_count} enrolled student(s)</p>
                  )}
                </div>
                <div className="flex justify-end pt-2 border-t border-slate-200/70">
                  <Button size="xs" variant="ghost" icon={Trash2} className="text-rose-600 hover:bg-rose-50" onClick={() => handleDelete(c.id)}>
                    Delete
                  </Button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Create Academic Class">
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Class / Batch Name"
            required
            value={form.class_name}
            onChange={(e) => setForm({ ...form, class_name: e.target.value })}
            placeholder="e.g., B.Sc Computer Science - Year 2"
          />
          <Input
            label="Academic Year"
            required
            value={form.academic_year}
            onChange={(e) => setForm({ ...form, academic_year: e.target.value })}
            placeholder="e.g., 2026-27"
          />
          <Input
            label="Department"
            value={form.department}
            onChange={(e) => setForm({ ...form, department: e.target.value })}
            placeholder="e.g., Computer Science"
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
            <Button type="submit" variant="primary" loading={saving}>Create Class</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
