import React, { useEffect, useState } from 'react';
import { TrendingUp, Users, ArrowRight, RefreshCw, Loader2, CheckCircle2, History, AlertCircle } from 'lucide-react';
import Button from '../../components/common/Button';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function PromotionsPage() {
  const [classes, setClasses] = useState([]);
  const [selectedSourceClass, setSelectedSourceClass] = useState('');
  const [targetClassId, setTargetClassId] = useState('');
  const [remarks, setRemarks] = useState('');

  const [students, setStudents] = useState([]);
  const [selectedStudentIds, setSelectedStudentIds] = useState([]);
  const [loadingStudents, setLoadingStudents] = useState(false);

  const [history, setHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(true);

  const [actionLoading, setActionLoading] = useState(false);
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  useEffect(() => {
    adminApi.getClasses().then((data) => {
      const list = data?.classes || (Array.isArray(data) ? data : []);
      setClasses(list.map((c) => ({ value: c.id, label: `${c.class_name} (${c.academic_year || 'Current'})` })));
    });

    fetchHistory();
  }, []);

  const fetchHistory = async () => {
    setLoadingHistory(true);
    try {
      const data = await adminApi.getPromotionHistory();
      setHistory(data?.promotions || (Array.isArray(data) ? data : []));
    } catch (err) {
      //
    } finally {
      setLoadingHistory(false);
    }
  };

  const handleSourceClassChange = async (classId) => {
    setSelectedSourceClass(classId);
    setSelectedStudentIds([]);
    if (!classId) {
      setStudents([]);
      return;
    }
    setLoadingStudents(true);
    try {
      const data = await adminApi.getStudents({ class_id: classId, approval_status: 'APPROVED' });
      const list = data?.students || (Array.isArray(data) ? data : []);
      setStudents(list);
    } catch (err) {
      setStudents([]);
    } finally {
      setLoadingStudents(false);
    }
  };

  const toggleSelectAll = () => {
    if (selectedStudentIds.length === students.length) {
      setSelectedStudentIds([]);
    } else {
      setSelectedStudentIds(students.map((s) => s.id));
    }
  };

  const toggleSelectStudent = (id) => {
    if (selectedStudentIds.includes(id)) {
      setSelectedStudentIds(selectedStudentIds.filter((item) => item !== id));
    } else {
      setSelectedStudentIds([...selectedStudentIds, id]);
    }
  };

  const handlePromote = async (e) => {
    e.preventDefault();
    if (selectedStudentIds.length === 0) {
      alert('Please select at least one student to promote.');
      return;
    }
    if (!targetClassId) {
      alert('Please select the destination academic class.');
      return;
    }
    if (targetClassId === selectedSourceClass) {
      alert('Destination class must be different from current class.');
      return;
    }

    setActionLoading(true);
    setStatusMessage({ type: '', text: '' });
    try {
      const result = await adminApi.promoteStudents({
        studentIds: selectedStudentIds,
        targetClassId,
        remarks: remarks.trim() || `Promoted for new academic session`,
      });
      setStatusMessage({
        type: 'success',
        text: `Successfully promoted ${result?.promoted_count || selectedStudentIds.length} students to new class!`,
      });
      setSelectedStudentIds([]);
      handleSourceClassChange(selectedSourceClass);
      fetchHistory();
    } catch (err) {
      setStatusMessage({
        type: 'error',
        text: err.message || 'Bulk promotion failed.',
      });
    } finally {
      setActionLoading(false);
    }
  };

  return (
    <div className="space-y-8">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Class Promotions</h1>
        <p className="text-xs text-slate-500">
          Bulk advance student cohorts between academic years with full audit trail retention
        </p>
      </div>

      {statusMessage.text && (
        <div className={`p-4 rounded-xl text-xs flex items-center gap-2 ${
          statusMessage.type === 'success'
            ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
            : 'bg-rose-50 text-rose-800 border border-rose-200'
        }`}>
          {statusMessage.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
          ) : (
            <AlertCircle className="w-4 h-4 shrink-0 text-rose-600" />
          )}
          <span>{statusMessage.text}</span>
        </div>
      )}

      {/* Promotion Workbench */}
      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-6">
        <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
          <TrendingUp className="w-5 h-5 text-brand-600" /> Bulk Cohort Promotion Tool
        </h2>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <Select
            label="1. Current / Source Class"
            placeholder="Select class to view students"
            options={classes}
            value={selectedSourceClass}
            onChange={(e) => handleSourceClassChange(e.target.value)}
          />

          <Select
            label="2. Destination / Target Class"
            placeholder="Select destination class"
            options={classes}
            value={targetClassId}
            onChange={(e) => setTargetClassId(e.target.value)}
          />
        </div>

        {/* Students in Source Class */}
        {selectedSourceClass && (
          <div className="space-y-3 pt-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-slate-700">
                Enrolled Students ({students.length})
              </span>
              {students.length > 0 && (
                <button
                  type="button"
                  onClick={toggleSelectAll}
                  className="text-xs text-brand-600 font-semibold hover:underline"
                >
                  {selectedStudentIds.length === students.length ? 'Deselect All' : 'Select All Students'}
                </button>
              )}
            </div>

            {loadingStudents ? (
              <div className="py-8 flex justify-center">
                <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
              </div>
            ) : students.length === 0 ? (
              <p className="text-xs text-slate-400 py-4 text-center bg-slate-50 rounded-lg">
                No active students found in this class.
              </p>
            ) : (
              <div className="border border-slate-200 rounded-xl overflow-hidden max-h-60 overflow-y-auto divide-y divide-slate-100 text-xs">
                {students.map((student) => {
                  const isChecked = selectedStudentIds.includes(student.id);
                  return (
                    <label
                      key={student.id}
                      className={`flex items-center justify-between p-3 cursor-pointer hover:bg-slate-50 transition-colors ${
                        isChecked ? 'bg-brand-50/50' : ''
                      }`}
                    >
                      <div className="flex items-center gap-3">
                        <input
                          type="checkbox"
                          checked={isChecked}
                          onChange={() => toggleSelectStudent(student.id)}
                          className="rounded border-slate-300 text-brand-600 focus:ring-brand-500"
                        />
                        <div>
                          <p className="font-semibold text-slate-800">
                            {student.first_name} {student.last_name}
                          </p>
                          <p className="text-[11px] text-slate-400">{student.email}</p>
                        </div>
                      </div>
                      <Badge variant="slate" size="sm">ID #{student.id}</Badge>
                    </label>
                  );
                })}
              </div>
            )}
          </div>
        )}

        <div className="pt-2">
          <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
            Academic Remarks / Promotion Session Note
          </label>
          <input
            type="text"
            placeholder="e.g. End of Semester 2 Promotion to Final Year"
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
            className="w-full text-xs p-2.5 rounded-lg border border-slate-300 focus:ring-2 focus:ring-brand-500"
          />
        </div>

        <div className="pt-4 border-t border-slate-100 flex justify-end">
          <Button
            size="md"
            variant="primary"
            icon={TrendingUp}
            loading={actionLoading}
            disabled={selectedStudentIds.length === 0 || !targetClassId}
            onClick={handlePromote}
          >
            Promote Selected ({selectedStudentIds.length}) Students
          </Button>
        </div>
      </div>

      {/* Promotion History Audit */}
      <div className="space-y-4">
        <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
          <History className="w-5 h-5 text-slate-500" /> Promotion History Audit
        </h2>

        {loadingHistory ? (
          <div className="py-8 flex justify-center">
            <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
          </div>
        ) : history.length === 0 ? (
          <div className="p-6 bg-white rounded-xl border border-slate-200 text-xs text-slate-500 text-center">
            No promotion logs recorded yet.
          </div>
        ) : (
          <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden text-xs">
            <table className="w-full text-left">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3 px-4">Student</th>
                  <th className="py-3 px-4">Previous Class</th>
                  <th className="py-3 px-4">New Class</th>
                  <th className="py-3 px-4">Remarks</th>
                  <th className="py-3 px-4">Date</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {history.map((log, idx) => (
                  <tr key={idx} className="hover:bg-slate-50/70">
                    <td className="py-2.5 px-4 font-semibold text-slate-800">{log.student_name || `Student #${log.student_id}`}</td>
                    <td className="py-2.5 px-4 text-slate-500">{log.from_class_name || log.old_class_name || 'Previous'}</td>
                    <td className="py-2.5 px-4 text-brand-600 font-semibold">{log.to_class_name || log.new_class_name}</td>
                    <td className="py-2.5 px-4 text-slate-500">{log.remarks || log.academic_year_note || 'Session update'}</td>
                    <td className="py-2.5 px-4 text-slate-400 text-[11px]">{log.promoted_at || log.created_at}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
