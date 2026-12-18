import React, { useEffect, useState } from 'react';
import { TrendingUp, ArrowRight, Loader2, AlertCircle, CheckCircle2 } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Select from '../../components/common/Select';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function PromotionsPage() {
  const [classes, setClasses] = useState([]);
  const [students, setStudents] = useState([]);
  const [history, setHistory] = useState([]);
  const [sourceClassId, setSourceClassId] = useState('');
  const [targetClassId, setTargetClassId] = useState('');
  const [selectedIds, setSelectedIds] = useState([]);
  const [remarks, setRemarks] = useState('');
  const [loading, setLoading] = useState(true);
  const [promoting, setPromoting] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadInitial = async () => {
    setLoading(true);
    try {
      const [cRes, hRes] = await Promise.all([
        adminApi.getClasses(),
        adminApi.getPromotionHistory(),
      ]);
      setClasses(cRes?.classes || []);
      setHistory(hRes?.promotions || hRes?.history || []);
    } catch (err) {
      setError(err?.message || 'Failed to load promotion data.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadInitial();
  }, []);

  useEffect(() => {
    if (!sourceClassId) {
      setStudents([]);
      setSelectedIds([]);
      return;
    }
    adminApi
      .getStudents({ class_id: sourceClassId, approval_status: 'APPROVED' })
      .then((res) => {
        const list = res?.students || [];
        setStudents(list);
        setSelectedIds(list.map((s) => s.id));
      })
      .catch(() => {});
  }, [sourceClassId]);

  const toggleStudent = (id) => {
    setSelectedIds((prev) =>
      prev.includes(id) ? prev.filter((item) => item !== id) : [...prev, id]
    );
  };

  const handlePromote = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    if (!targetClassId || selectedIds.length === 0) {
      setError('Please select a target class and at least one student.');
      return;
    }
    setPromoting(true);
    try {
      const res = await adminApi.promoteStudents({
        studentIds: selectedIds,
        sourceClassId: sourceClassId ? Number(sourceClassId) : undefined,
        targetClassId: Number(targetClassId),
        remarks: remarks.trim() || 'Academic year promotion',
      });
      setSuccess(`Promoted ${res?.promoted_count ?? selectedIds.length} student(s) successfully.`);
      setRemarks('');
      loadInitial();
      setSourceClassId('');
    } catch (err) {
      setError(err?.message || 'Promotion failed.');
    } finally {
      setPromoting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Academic Promotions</h1>
        <p className="text-xs text-slate-500 mt-0.5">Bulk promote students between classes with full audit trail</p>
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

      <Card title="Bulk Promotion Wizard">
        {loading ? (
          <div className="flex justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : (
          <form onSubmit={handlePromote} className="space-y-5">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <Select
                label="Source Class"
                placeholder="Select current class..."
                value={sourceClassId}
                onChange={(e) => setSourceClassId(e.target.value)}
                options={classes.map((c) => ({ value: c.id, label: c.class_name }))}
              />
              <Select
                label="Destination Class"
                required
                placeholder="Select target class..."
                value={targetClassId}
                onChange={(e) => setTargetClassId(e.target.value)}
                options={classes
                  .filter((c) => String(c.id) !== String(sourceClassId))
                  .map((c) => ({ value: c.id, label: c.class_name }))}
              />
            </div>

            {students.length > 0 && (
              <div className="border border-slate-200 rounded-xl p-4 space-y-2 max-h-60 overflow-y-auto">
                <div className="flex items-center justify-between pb-2 border-b border-slate-100 text-xs font-bold text-slate-600">
                  <span>Students in Source Class ({selectedIds.length}/{students.length} selected)</span>
                  <button
                    type="button"
                    onClick={() => setSelectedIds(selectedIds.length === students.length ? [] : students.map((s) => s.id))}
                    className="text-brand-600 hover:underline"
                  >
                    {selectedIds.length === students.length ? 'Deselect All' : 'Select All'}
                  </button>
                </div>
                {students.map((s) => (
                  <label key={s.id} className="flex items-center gap-3 py-1.5 text-sm cursor-pointer">
                    <input
                      type="checkbox"
                      checked={selectedIds.includes(s.id)}
                      onChange={() => toggleStudent(s.id)}
                      className="rounded border-slate-300 text-brand-600"
                    />
                    <span className="font-medium text-slate-900">{s.first_name} {s.last_name}</span>
                    <span className="text-xs text-slate-500">{s.email}</span>
                  </label>
                ))}
              </div>
            )}

            <Input
              label="Academic Year / Remarks"
              value={remarks}
              onChange={(e) => setRemarks(e.target.value)}
              placeholder="e.g., Promoted to 2026-27 Academic Session"
            />

            <Button type="submit" variant="primary" icon={TrendingUp} loading={promoting} disabled={!targetClassId || selectedIds.length === 0}>
              Promote {selectedIds.length} Selected Student(s)
            </Button>
          </form>
        )}
      </Card>

      <Card title="Promotion Audit History">
        {history.length === 0 ? (
          <p className="text-xs text-slate-500">No promotion batches recorded yet.</p>
        ) : (
          <div className="divide-y divide-slate-100">
            {history.map((h, idx) => (
              <div key={h.id || idx} className="py-3 flex flex-wrap items-center justify-between gap-2 text-xs">
                <div className="flex items-center gap-2">
                  <Badge variant="primary">{h.promoted_count ?? h.student_count ?? 0} students</Badge>
                  <span className="font-semibold text-slate-900">{h.source_class_name || 'Previous'}</span>
                  <ArrowRight className="w-3.5 h-3.5 text-slate-400" />
                  <span className="font-semibold text-brand-700">{h.target_class_name || 'Target Class'}</span>
                </div>
                <span className="text-slate-400">{formatDateTime(h.created_at || h.promoted_at)}</span>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
