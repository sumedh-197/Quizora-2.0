import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, Users, CheckCircle2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';

export default function TestAssignmentsPage() {
  const { testId } = useParams();
  const [classes, setClasses] = useState([]);
  const [groups, setGroups] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [selectedClasses, setSelectedClasses] = useState([]);
  const [selectedGroups, setSelectedGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadData = async () => {
    setLoading(true);
    try {
      const [cRes, gRes, aRes] = await Promise.all([
        adminApi.getClasses(),
        adminApi.getGroups(),
        adminApi.getTestAssignments(testId),
      ]);
      setClasses(cRes?.classes || []);
      setGroups(gRes?.groups || []);
      setAssignments(aRes?.assignments || []);
    } catch (err) {
      setError(err?.message || 'Failed to load assignment options.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [testId]);

  const toggleItem = (list, setList, id) => {
    setList((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleAssign = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');
    try {
      await adminApi.assignTest({
        testId: Number(testId),
        assignedClasses: selectedClasses,
        assignedGroups: selectedGroups,
      });
      setSuccess('Test assignments updated successfully.');
      loadData();
    } catch (err) {
      setError(err?.message || 'Failed to assign test.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <Link to="/admin/tests">
          <Button variant="outline" size="sm" icon={ArrowLeft}>Back to Tests</Button>
        </Link>
        <div>
          <h1 className="text-2xl font-black text-slate-900">Assign Test #{testId}</h1>
          <p className="text-xs text-slate-500">Target academic classes and student groups</p>
        </div>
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

      {loading ? (
        <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
      ) : (
        <form onSubmit={handleAssign} className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <Card title="Academic Classes">
              <div className="space-y-2">
                {classes.map((c) => (
                  <label key={c.id} className="flex items-center gap-3 p-2.5 rounded-xl border border-slate-200 cursor-pointer hover:bg-slate-50">
                    <input
                      type="checkbox"
                      checked={selectedClasses.includes(c.id)}
                      onChange={() => toggleItem(selectedClasses, setSelectedClasses, c.id)}
                      className="rounded border-slate-300 text-brand-600"
                    />
                    <span className="text-sm font-semibold text-slate-900">{c.class_name}</span>
                  </label>
                ))}
              </div>
            </Card>

            <Card title="Student Groups">
              <div className="space-y-2">
                {groups.map((g) => (
                  <label key={g.id} className="flex items-center gap-3 p-2.5 rounded-xl border border-slate-200 cursor-pointer hover:bg-slate-50">
                    <input
                      type="checkbox"
                      checked={selectedGroups.includes(g.id)}
                      onChange={() => toggleItem(selectedGroups, setSelectedGroups, g.id)}
                      className="rounded border-slate-300 text-brand-600"
                    />
                    <span className="text-sm font-semibold text-slate-900">{g.group_name || g.name}</span>
                  </label>
                ))}
              </div>
            </Card>
          </div>

          <Button type="submit" variant="primary" icon={Users} loading={saving}>
            Save Test Assignments
          </Button>
        </form>
      )}

      {assignments.length > 0 && (
        <Card title="Current Assignments">
          <div className="flex flex-wrap gap-2">
            {assignments.map((a, idx) => (
              <Badge key={idx} variant="primary">
                {a.class_name || a.group_name || `Assignment #${idx + 1}`}
              </Badge>
            ))}
          </div>
        </Card>
      )}
    </div>
  );
}
