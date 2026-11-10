import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FileText,
  Plus,
  Edit,
  Trash2,
  Clock,
  Award,
  Users,
  CheckCircle2,
  HelpCircle,
  RefreshCw,
  Loader2,
  Lock,
  Globe,
  Archive,
  BarChart2
} from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function TestsPage() {
  const [tests, setTests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [editingTest, setEditingTest] = useState(null);
  const [actionLoading, setActionLoading] = useState(false);

  const [formData, setFormData] = useState({
    title: '',
    subject: '',
    duration_minutes: 30,
    total_marks: 100,
    instructions: 'Answer all questions. Ensure a steady network connection.',
  });

  const fetchTests = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getTests();
      const list = data?.tests || (Array.isArray(data) ? data : []);
      setTests(list);
    } catch (err) {
      setError(err.message || 'Failed to fetch examination catalog.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTests();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await adminApi.createTest({
        title: formData.title.trim(),
        subject: formData.subject.trim(),
        duration_minutes: parseInt(formData.duration_minutes, 10),
        total_marks: parseInt(formData.total_marks, 10),
        instructions: formData.instructions.trim(),
      });
      setCreateModalOpen(false);
      setFormData({
        title: '',
        subject: '',
        duration_minutes: 30,
        total_marks: 100,
        instructions: 'Answer all questions. Ensure a steady network connection.',
      });
      fetchTests();
    } catch (err) {
      alert(err.message || 'Failed to create test.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleUpdate = async (e) => {
    e.preventDefault();
    if (!editingTest) return;
    setActionLoading(true);
    try {
      await adminApi.updateTest({
        test_id: editingTest.id,
        title: editingTest.title.trim(),
        subject: editingTest.subject.trim(),
        duration_minutes: parseInt(editingTest.duration_minutes, 10),
        total_marks: parseInt(editingTest.total_marks, 10),
        instructions: editingTest.instructions.trim(),
      });
      setEditingTest(null);
      fetchTests();
    } catch (err) {
      alert(err.message || 'Failed to update test details.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDelete = async (testId) => {
    if (!window.confirm('Are you sure you want to delete this test? This cannot be undone.')) return;
    try {
      await adminApi.deleteTest(testId);
      setTests(tests.filter((t) => t.id !== testId));
    } catch (err) {
      alert(err.message || 'Failed to delete test.');
    }
  };

  const handleTogglePublish = async (test) => {
    const nextState = !test.is_published;
    try {
      await adminApi.publishTest(test.id, nextState);
      setTests(tests.map((t) => (t.id === test.id ? { ...t, is_published: nextState } : t)));
    } catch (err) {
      alert(err.message || 'Failed to toggle publish status.');
    }
  };

  return (
    <div className="space-y-6">
      {/* Create Modal */}
      <Modal
        isOpen={createModalOpen}
        onClose={() => setCreateModalOpen(false)}
        title="Create New Examination"
        subtitle="Configure assessment metadata, duration, and instructions"
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Examination Title"
            required
            placeholder="e.g. Midterm Examination: Database Systems"
            value={formData.title}
            onChange={(e) => setFormData({ ...formData, title: e.target.value })}
          />

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Input
              label="Subject / Topic"
              required
              placeholder="Computer Science"
              value={formData.subject}
              onChange={(e) => setFormData({ ...formData, subject: e.target.value })}
            />
            <Input
              label="Duration (Minutes)"
              required
              type="number"
              min="1"
              value={formData.duration_minutes}
              onChange={(e) => setFormData({ ...formData, duration_minutes: e.target.value })}
            />
            <Input
              label="Total Marks"
              required
              type="number"
              min="1"
              value={formData.total_marks}
              onChange={(e) => setFormData({ ...formData, total_marks: e.target.value })}
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Candidate Instructions
            </label>
            <textarea
              rows={3}
              value={formData.instructions}
              onChange={(e) => setFormData({ ...formData, instructions: e.target.value })}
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
              Save Examination
            </Button>
          </div>
        </form>
      </Modal>

      {/* Edit Modal */}
      <Modal
        isOpen={!!editingTest}
        onClose={() => setEditingTest(null)}
        title="Edit Examination Details"
        subtitle={`Editing: ${editingTest?.title}`}
      >
        {editingTest && (
          <form onSubmit={handleUpdate} className="space-y-4">
            <Input
              label="Examination Title"
              required
              value={editingTest.title}
              onChange={(e) => setEditingTest({ ...editingTest, title: e.target.value })}
            />

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Input
                label="Subject"
                required
                value={editingTest.subject}
                onChange={(e) => setEditingTest({ ...editingTest, subject: e.target.value })}
              />
              <Input
                label="Duration (Mins)"
                required
                type="number"
                value={editingTest.duration_minutes}
                onChange={(e) => setEditingTest({ ...editingTest, duration_minutes: e.target.value })}
              />
              <Input
                label="Total Marks"
                required
                type="number"
                value={editingTest.total_marks}
                onChange={(e) => setEditingTest({ ...editingTest, total_marks: e.target.value })}
              />
            </div>

            <div>
              <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                Instructions
              </label>
              <textarea
                rows={3}
                value={editingTest.instructions}
                onChange={(e) => setEditingTest({ ...editingTest, instructions: e.target.value })}
                className="w-full rounded-lg border border-slate-300 p-2.5 text-xs focus:ring-2 focus:ring-brand-500"
              />
            </div>

            <div className="flex justify-end gap-3 pt-3">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => setEditingTest(null)}
              >
                Cancel
              </Button>
              <Button
                type="submit"
                variant="primary"
                size="sm"
                loading={actionLoading}
              >
                Update Details
              </Button>
            </div>
          </form>
        )}
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Examinations Management</h1>
          <p className="text-xs text-slate-500">
            Author tests, curate question banks, assign target cohorts, and oversee delivery
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchTests}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setCreateModalOpen(true)}>
            Create New Test
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading tests catalog...</p>
        </div>
      ) : tests.length === 0 ? (
        <EmptyState
          icon={FileText}
          title="No examinations created yet"
          description="Create your first test and begin adding questions to the question bank."
          actionLabel="Create Test"
          onAction={() => setCreateModalOpen(true)}
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {tests.map((test) => {
            const isPub = test.status === 'PUBLISHED' || test.status === 'LIVE' || test.is_published === true || test.is_published === 1;
            const statusLabel = test.status || (isPub ? 'PUBLISHED' : 'DRAFT');
            return (
              <div
                key={test.id}
                className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-5 flex flex-col justify-between hover:shadow-md transition-shadow"
              >
                <div className="space-y-4">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-2">
                      <Badge variant={isPub ? 'green' : test.status === 'COMPLETED' ? 'slate' : 'amber'} dot>
                        {statusLabel}
                      </Badge>
                      <span className="text-xs font-semibold text-slate-400">ID #{test.id}</span>
                    </div>

                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => setEditingTest(test)}
                        className="p-1.5 rounded text-slate-400 hover:text-slate-700 hover:bg-slate-100"
                        title="Edit Info"
                      >
                        <Edit className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() => handleDelete(test.id)}
                        className="p-1.5 rounded text-slate-400 hover:text-rose-600 hover:bg-rose-50"
                        title="Delete"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>

                  <div>
                    <h3 className="text-base font-bold text-slate-900">{test.title}</h3>
                    <p className="text-xs text-brand-600 font-semibold mt-0.5">{test.subject}</p>
                  </div>

                  <div className="grid grid-cols-3 gap-2 p-3 bg-slate-50 rounded-xl text-center text-xs">
                    <div>
                      <p className="text-slate-400 text-[10px] uppercase font-bold">Duration</p>
                      <p className="font-bold text-slate-800 mt-0.5 flex items-center justify-center gap-1">
                        <Clock className="w-3.5 h-3.5 text-slate-500" />
                        <span>{test.duration_minutes}m</span>
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-400 text-[10px] uppercase font-bold">Marks</p>
                      <p className="font-bold text-slate-800 mt-0.5 flex items-center justify-center gap-1">
                        <Award className="w-3.5 h-3.5 text-slate-500" />
                        <span>{test.total_marks}</span>
                      </p>
                    </div>
                    <div>
                      <p className="text-slate-400 text-[10px] uppercase font-bold">Questions</p>
                      <p className="font-bold text-brand-600 mt-0.5">
                        {test.question_count ?? test.total_questions ?? test.questions_count ?? 0}
                      </p>
                    </div>
                  </div>
                </div>

                <div className="pt-4 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Link to={`/admin/tests/${test.id}/questions`}>
                      <Button size="sm" variant="outline" icon={HelpCircle}>
                        Questions Bank
                      </Button>
                    </Link>
                    <Link to={`/admin/tests/${test.id}/assign`}>
                      <Button size="sm" variant="outline" icon={Users}>
                        Assign Cohorts
                      </Button>
                    </Link>
                    <Link to={`/admin/tests/${test.id}/results`}>
                      <Button size="sm" variant="ghost" icon={BarChart2}>
                        Results
                      </Button>
                    </Link>
                  </div>

                  <Button
                    size="sm"
                    variant={isPub ? 'outline' : 'primary'}
                    onClick={() => handleTogglePublish(test)}
                    className="text-xs"
                  >
                    {isPub ? 'Unpublish' : 'Publish Test'}
                  </Button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
