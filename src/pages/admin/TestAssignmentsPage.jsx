import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Users, ArrowLeft, RefreshCw, Loader2, CheckCircle2, AlertTriangle, Lock, ShieldCheck } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { adminApi } from '../../services/api/admin';

export default function TestAssignmentsPage() {
  const { testId } = useParams();
  const [classes, setClasses] = useState([]);
  const [groups, setGroups] = useState([]);
  const [assignedClasses, setAssignedClasses] = useState([]);
  const [assignedGroups, setAssignedGroups] = useState([]);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);
  const [isLocked, setIsLocked] = useState(false);
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  useEffect(() => {
    async function loadData() {
      setLoading(true);
      try {
        const [clsData, grpData, assignData] = await Promise.all([
          adminApi.getClasses(),
          adminApi.getGroups(),
          adminApi.getTestAssignments(testId),
        ]);

        const classList = clsData?.classes || (Array.isArray(clsData) ? clsData : []);
        const groupList = grpData?.groups || (Array.isArray(grpData) ? grpData : []);
        setClasses(classList);
        setGroups(groupList);

        const activeAssignedClasses = assignData?.assigned_classes || assignData?.classes || [];
        const activeAssignedGroups = assignData?.assigned_groups || assignData?.groups || [];
        setAssignedClasses(activeAssignedClasses.map((c) => (typeof c === 'object' ? c.id || c.class_id : c)));
        setAssignedGroups(activeAssignedGroups.map((g) => (typeof g === 'object' ? g.id || g.group_id : g)));

        if (assignData?.is_locked || assignData?.attempts_count > 0) {
          setIsLocked(true);
        }
      } catch (err) {
        // Handle error
      } finally {
        setLoading(false);
      }
    }
    loadData();
  }, [testId]);

  const toggleClass = (id) => {
    if (isLocked) return;
    if (assignedClasses.includes(id)) {
      setAssignedClasses(assignedClasses.filter((cId) => cId !== id));
    } else {
      setAssignedClasses([...assignedClasses, id]);
    }
  };

  const toggleGroup = (id) => {
    if (isLocked) return;
    if (assignedGroups.includes(id)) {
      setAssignedGroups(assignedGroups.filter((gId) => gId !== id));
    } else {
      setAssignedGroups([...assignedGroups, id]);
    }
  };

  const handleSaveAssignments = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    setStatusMessage({ type: '', text: '' });
    try {
      await adminApi.assignTest({
        testId,
        assignedClasses,
        assignedGroups,
      });
      setStatusMessage({
        type: 'success',
        text: 'Examination successfully distributed to selected cohorts!',
      });
    } catch (err) {
      if (err.errorCode === 'ASSIGNMENT_LOCKED' || err.status === 403) {
        setIsLocked(true);
      }
      setStatusMessage({
        type: 'error',
        text: err.message || 'Failed to update cohort assignments.',
      });
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {/* Header */}
      <div>
        <Link
          to="/admin/tests"
          className="inline-flex items-center gap-1.5 text-xs text-slate-500 hover:text-slate-800 font-semibold mb-2"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Examinations
        </Link>
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
              Cohort Assignments — Test #{testId}
            </h1>
            <p className="text-xs text-slate-500">
              Select classes or targeted student groups authorized to take this assessment
            </p>
          </div>
          {isLocked && (
            <Badge variant="red" dot size="sm">
              ASSIGNMENT LOCKED
            </Badge>
          )}
        </div>
      </div>

      {isLocked && (
        <div className="p-4 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-800 flex items-start gap-3">
          <Lock className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
          <div>
            <p className="font-bold">Assignment Parameters Locked</p>
            <p className="mt-0.5">
              This examination is already live or has active student attempts. To preserve academic integrity and fair evaluation, target classes cannot be altered mid-exam.
            </p>
          </div>
        </div>
      )}

      {statusMessage.text && (
        <div className={`p-4 rounded-xl text-xs flex items-center gap-2 ${
          statusMessage.type === 'success'
            ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
            : 'bg-rose-50 text-rose-800 border border-rose-200'
        }`}>
          {statusMessage.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
          ) : (
            <AlertTriangle className="w-4 h-4 shrink-0 text-rose-600" />
          )}
          <span>{statusMessage.text}</span>
        </div>
      )}

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading cohort options...</p>
        </div>
      ) : (
        <form onSubmit={handleSaveAssignments} className="space-y-6">
          {/* Classes Checklist */}
          <div className="bg-white rounded-xl border border-slate-200 p-6 space-y-4">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <h3 className="text-sm font-bold text-slate-900">Academic Classes</h3>
                <p className="text-xs text-slate-500">Assign this test to entire academic batches</p>
              </div>
              <Badge variant="blue" size="sm">{assignedClasses.length} Selected</Badge>
            </div>

            {classes.length === 0 ? (
              <p className="text-xs text-slate-400 py-4 text-center">No classes configured.</p>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {classes.map((cls) => {
                  const isChecked = assignedClasses.includes(cls.id);
                  return (
                    <label
                      key={cls.id}
                      className={`flex items-center justify-between p-3.5 rounded-xl border cursor-pointer transition-all ${
                        isChecked
                          ? 'bg-brand-50/60 border-brand-300 text-brand-900'
                          : 'bg-slate-50/50 border-slate-200 text-slate-700 hover:bg-slate-100/70'
                      } ${isLocked ? 'opacity-60 cursor-not-allowed' : ''}`}
                    >
                      <div className="flex items-center gap-3">
                        <input
                          type="checkbox"
                          disabled={isLocked}
                          checked={isChecked}
                          onChange={() => toggleClass(cls.id)}
                          className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                        />
                        <div>
                          <p className="text-xs font-bold text-slate-900">{cls.class_name}</p>
                          <p className="text-[11px] text-slate-500">{cls.department || 'General'}</p>
                        </div>
                      </div>
                      <span className="text-[10px] text-slate-400 font-semibold">{cls.academic_year}</span>
                    </label>
                  );
                })}
              </div>
            )}
          </div>

          {/* Student Groups Checklist */}
          <div className="bg-white rounded-xl border border-slate-200 p-6 space-y-4">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <h3 className="text-sm font-bold text-slate-900">Custom Student Groups</h3>
                <p className="text-xs text-slate-500">Distribute to targeted extracurricular or research groups</p>
              </div>
              <Badge variant="purple" size="sm">{assignedGroups.length} Selected</Badge>
            </div>

            {groups.length === 0 ? (
              <p className="text-xs text-slate-400 py-4 text-center">No student groups configured.</p>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {groups.map((grp) => {
                  const isChecked = assignedGroups.includes(grp.id);
                  return (
                    <label
                      key={grp.id}
                      className={`flex items-center justify-between p-3.5 rounded-xl border cursor-pointer transition-all ${
                        isChecked
                          ? 'bg-purple-50/60 border-purple-300 text-purple-900'
                          : 'bg-slate-50/50 border-slate-200 text-slate-700 hover:bg-slate-100/70'
                      } ${isLocked ? 'opacity-60 cursor-not-allowed' : ''}`}
                    >
                      <div className="flex items-center gap-3">
                        <input
                          type="checkbox"
                          disabled={isLocked}
                          checked={isChecked}
                          onChange={() => toggleGroup(grp.id)}
                          className="rounded border-slate-300 text-purple-600 focus:ring-purple-500"
                        />
                        <div>
                          <p className="text-xs font-bold text-slate-900">{grp.name || grp.group_name}</p>
                          <p className="text-[11px] text-slate-500 truncate max-w-xs">{grp.description || 'Custom group'}</p>
                        </div>
                      </div>
                      <span className="text-[10px] text-slate-400">ID #{grp.id}</span>
                    </label>
                  );
                })}
              </div>
            )}
          </div>

          <div className="flex justify-end pt-2">
            <Button
              type="submit"
              variant="primary"
              size="md"
              loading={actionLoading}
              disabled={isLocked}
            >
              Save Cohort Assignments
            </Button>
          </div>
        </form>
      )}
    </div>
  );
}
