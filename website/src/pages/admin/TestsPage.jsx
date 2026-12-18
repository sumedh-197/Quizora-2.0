import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, FileText, ListChecks, Users, BarChart3, Trash2, Globe, EyeOff, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function TestsPage() {
  const [tests, setTests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    title: '',
    subject: '',
    duration_minutes: 30,
    total_marks: 100,
    negative_mark_per_question: 0,
    instructions: '',
  });

  const loadTests = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getTests();
      setTests(res?.tests || []);
    } catch (err) {
      setError(err?.message || 'Failed to load tests.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTests();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      await adminApi.createTest({
        ...form,
        duration_minutes: Number(form.duration_minutes),
        total_marks: Number(form.total_marks),
        negative_mark_per_question: Number(form.negative_mark_per_question || 0),
      });
      setShowCreate(false);
      setForm({ title: '', subject: '', duration_minutes: 30, total_marks: 100, negative_mark_per_question: 0, instructions: '' });
      loadTests();
    } catch (err) {
      setError(err?.message || 'Failed to create test.');
    } finally {
      setSaving(false);
    }
  };

  const handleTogglePublish = async (test) => {
    const nextState = !(test.is_published || test.status === 'PUBLISHED');
    try {
      await adminApi.publishTest(test.id, nextState);
      loadTests();
    } catch (err) {
      setError(err?.message || 'Failed to toggle publish status.');
    }
  };

  const handleDelete = async (id) => {
    try {
      await adminApi.deleteTest(id);
      setTests((prev) => prev.filter((t) => t.id !== id));
    } catch (err) {
      setError(err?.message || 'Failed to delete test.');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Exams & Tests</h1>
          <p className="text-xs text-slate-500 mt-0.5">Author assessments, manage question banks, assign cohorts, and publish live</p>
        </div>
        <Button variant="primary" icon={Plus} onClick={() => setShowCreate(true)}>
          Create Test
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
          <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : tests.length === 0 ? (
          <EmptyState icon={FileText} title="No tests created" description="Create your first assessment to add questions and assign classes." />
        ) : (
          <div className="space-y-4">
            {tests.map((t) => {
              const published = !!(t.is_published || t.status === 'PUBLISHED');
              return (
                <div key={t.id} className="p-5 rounded-2xl border border-slate-200 bg-white flex flex-col lg:flex-row lg:items-center justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-base font-bold text-slate-900">{t.title}</h3>
                      <Badge variant={published ? 'success' : 'warning'}>{published ? 'Published' : 'Draft'}</Badge>
                      {t.subject && <Badge variant="indigo">{t.subject}</Badge>}
                    </div>
                    <p className="text-xs text-slate-500">
                      Duration: {t.duration_minutes} mins • Marks: {t.total_marks} • Questions: {t.question_count ?? t.total_questions ?? 0}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <Link to={`/admin/tests/${t.id}/questions`}>
                      <Button size="xs" variant="outline" icon={ListChecks}>Questions</Button>
                    </Link>
                    <Link to={`/admin/tests/${t.id}/assign`}>
                      <Button size="xs" variant="outline" icon={Users}>Assign</Button>
                    </Link>
                    <Link to={`/admin/tests/${t.id}/results`}>
                      <Button size="xs" variant="outline" icon={BarChart3}>Results</Button>
                    </Link>
                    <Button
                      size="xs"
                      variant={published ? 'outline' : 'primary'}
                      icon={published ? EyeOff : Globe}
                      onClick={() => handleTogglePublish(t)}
                    >
                      {published ? 'Unpublish' : 'Publish'}
                    </Button>
                    {!published && (
                      <Button size="xs" variant="ghost" icon={Trash2} className="text-rose-600" onClick={() => handleDelete(t.id)}>
                        Delete
                      </Button>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </Card>

      <Modal isOpen={showCreate} onClose={() => setShowCreate(false)} title="Create New Test">
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Test Title"
            required
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
            placeholder="e.g., Data Structures Midterm Exam"
          />
          <Input
            label="Subject"
            required
            value={form.subject}
            onChange={(e) => setForm({ ...form, subject: e.target.value })}
            placeholder="e.g., Computer Science"
          />
          <div className="grid grid-cols-3 gap-3">
            <Input
              label="Duration (mins)"
              type="number"
              min={1}
              required
              value={form.duration_minutes}
              onChange={(e) => setForm({ ...form, duration_minutes: e.target.value })}
            />
            <Input
              label="Total Marks"
              type="number"
              min={1}
              required
              value={form.total_marks}
              onChange={(e) => setForm({ ...form, total_marks: e.target.value })}
            />
            <Input
              label="Neg. Mark"
              type="number"
              step="0.25"
              min={0}
              value={form.negative_mark_per_question}
              onChange={(e) => setForm({ ...form, negative_mark_per_question: e.target.value })}
            />
          </div>
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Instructions</label>
            <textarea
              rows={3}
              value={form.instructions}
              onChange={(e) => setForm({ ...form, instructions: e.target.value })}
              placeholder="Candidate exam guidelines..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setShowCreate(false)}>Cancel</Button>
            <Button type="submit" variant="primary" loading={saving}>Create Draft</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
