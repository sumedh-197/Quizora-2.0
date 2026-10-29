import React, { useEffect, useState } from 'react';
import { 
  TrendingUp, 
  Users, 
  ArrowRight, 
  RefreshCw, 
  Loader2, 
  CheckCircle2, 
  History, 
  AlertCircle,
  AlertTriangle,
  Lock,
  Calendar,
  Building,
  Check,
  PlusCircle,
  FolderPlus
} from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function PromotionsPage() {
  const [classes, setClasses] = useState([]);
  const [loadingClasses, setLoadingClasses] = useState(true);

  // Source selection
  const [selectedSourceClassId, setSelectedSourceClassId] = useState('');
  const [sourceClass, setSourceClass] = useState(null);

  // Destination mode: 'MANUAL' (type new class name + academic year) or 'EXISTING' (select from dropdown)
  const [destinationMode, setDestinationMode] = useState('MANUAL');
  const [manualClassName, setManualClassName] = useState('');
  const [manualAcademicYear, setManualAcademicYear] = useState('');
  const [selectedTargetClassId, setSelectedTargetClassId] = useState('');
  const [remarks, setRemarks] = useState('');

  // Eligible students in source class
  const [students, setStudents] = useState([]);
  const [selectedStudentIds, setSelectedStudentIds] = useState([]);
  const [loadingStudents, setLoadingStudents] = useState(false);

  // History audit trail
  const [history, setHistory] = useState([]);
  const [loadingHistory, setLoadingHistory] = useState(true);

  // Preview & Confirm Modal
  const [previewModalOpen, setPreviewModalOpen] = useState(false);
  const [securityPin, setSecurityPin] = useState('');
  const [actionLoading, setActionLoading] = useState(false);
  const [modalError, setModalError] = useState('');
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  // Calculate next academic year helper
  const computeNextAcademicYear = (currentYear) => {
    if (!currentYear) {
      const now = new Date().getFullYear();
      return `${now + 1}-${now + 2}`;
    }
    const trimmed = currentYear.trim();
    // Format YYYY-YYYY (e.g. 2025-2026 -> 2026-2027)
    const matchFull = trimmed.match(/^(\d{4})-(\d{4})$/);
    if (matchFull) {
      const start = parseInt(matchFull[1], 10) + 1;
      const end = parseInt(matchFull[2], 10) + 1;
      return `${start}-${end}`;
    }
    // Format YYYY-YY (e.g. 2025-26 -> 2026-27)
    const matchShort = trimmed.match(/^(\d{4})-(\d{2})$/);
    if (matchShort) {
      const start = parseInt(matchShort[1], 10) + 1;
      const end = (parseInt(matchShort[2], 10) + 1) % 100;
      return `${start}-${String(end).padStart(2, '0')}`;
    }
    const now = new Date().getFullYear();
    return `${now + 1}-${now + 2}`;
  };

  const fetchClassesList = async () => {
    setLoadingClasses(true);
    try {
      const data = await adminApi.getClasses();
      const list = data?.classes || (Array.isArray(data) ? data : []);
      setClasses(list);
    } catch (err) {
      setClasses([]);
    } finally {
      setLoadingClasses(false);
    }
  };

  const fetchHistory = async () => {
    setLoadingHistory(true);
    try {
      const data = await adminApi.getPromotionHistory();
      setHistory(data?.promotions || (Array.isArray(data) ? data : []));
    } catch (err) {
      setHistory([]);
    } finally {
      setLoadingHistory(false);
    }
  };

  useEffect(() => {
    fetchClassesList();
    fetchHistory();
  }, []);

  // When source class changes, fetch students and auto-suggest next academic year
  const handleSourceClassChange = async (classId) => {
    setSelectedSourceClassId(classId);
    setSelectedStudentIds([]);
    setStatusMessage({ type: '', text: '' });

    if (!classId) {
      setSourceClass(null);
      setStudents([]);
      setManualAcademicYear('');
      return;
    }

    const cls = classes.find((c) => String(c.id) === String(classId));
    setSourceClass(cls || null);

    if (cls?.academic_year) {
      setManualAcademicYear(computeNextAcademicYear(cls.academic_year));
    } else {
      const now = new Date().getFullYear();
      setManualAcademicYear(`${now + 1}-${now + 2}`);
    }

    setLoadingStudents(true);
    try {
      const data = await adminApi.getStudents({ class_id: classId, approval_status: 'APPROVED' });
      const list = data?.students || (Array.isArray(data) ? data : []);
      setStudents(list);
      // Default to selecting all active students
      setSelectedStudentIds(list.map((s) => s.id));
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

  // Get active destination class name & academic year for display
  const getDestinationSummary = () => {
    if (destinationMode === 'MANUAL') {
      return {
        className: manualClassName.trim() || 'New Destination Class',
        academicYear: manualAcademicYear.trim() || 'Next Session',
        isManual: true,
      };
    } else {
      const targetCls = classes.find((c) => String(c.id) === String(selectedTargetClassId));
      return {
        className: targetCls?.class_name || 'Selected Class',
        academicYear: targetCls?.academic_year || 'Current Session',
        isManual: false,
        id: targetCls?.id,
      };
    }
  };

  // Open Preview Modal with Validation Checks
  const handleOpenPreview = (e) => {
    e.preventDefault();
    setModalError('');

    if (!selectedSourceClassId) {
      setStatusMessage({ type: 'error', text: 'Please select a source/current academic class.' });
      return;
    }

    if (selectedStudentIds.length === 0) {
      setStatusMessage({ type: 'error', text: 'Please select at least one student to promote.' });
      return;
    }

    if (destinationMode === 'MANUAL') {
      if (!manualClassName.trim()) {
        setStatusMessage({ type: 'error', text: 'Please enter the destination class name (e.g. VI Class).' });
        return;
      }
      if (manualClassName.trim().length < 2) {
        setStatusMessage({ type: 'error', text: 'Destination class name must contain at least 2 characters.' });
        return;
      }
      if (!manualAcademicYear.trim()) {
        setStatusMessage({ type: 'error', text: 'Please specify the destination academic year.' });
        return;
      }
      if (
        sourceClass &&
        sourceClass.class_name.trim().toLowerCase() === manualClassName.trim().toLowerCase() &&
        sourceClass.academic_year.trim() === manualAcademicYear.trim()
      ) {
        setStatusMessage({
          type: 'error',
          text: 'Destination class name and academic year cannot be identical to the source class.',
        });
        return;
      }
    } else {
      if (!selectedTargetClassId) {
        setStatusMessage({ type: 'error', text: 'Please select an existing destination class from the list.' });
        return;
      }
      if (String(selectedTargetClassId) === String(selectedSourceClassId)) {
        setStatusMessage({ type: 'error', text: 'Destination class cannot be the same as the source class.' });
        return;
      }
    }

    setSecurityPin('');
    setPreviewModalOpen(true);
  };

  // Confirm and Execute Promotion
  const handleExecutePromotion = async (e) => {
    e.preventDefault();
    setModalError('');

    if (!securityPin.trim()) {
      setModalError('Administrator Security PIN is required to authorize promotion.');
      return;
    }

    setActionLoading(true);
    try {
      let finalTargetClassId = 0;
      let finalTargetClassName = '';

      if (destinationMode === 'MANUAL') {
        finalTargetClassName = manualClassName.trim();
        const year = manualAcademicYear.trim();

        // Check if a class with this exact name and year already exists
        const existing = classes.find(
          (c) =>
            c.class_name.trim().toLowerCase() === finalTargetClassName.toLowerCase() &&
            c.academic_year.trim() === year
        );

        if (existing) {
          finalTargetClassId = existing.id;
        } else {
          // Pre-create class with exact academic year and department if not existing
          try {
            const newClsRes = await adminApi.createClass({
              class_name: finalTargetClassName,
              academic_year: year,
              department: sourceClass?.department || 'General',
            });
            if (newClsRes?.class_id || newClsRes?.id) {
              finalTargetClassId = newClsRes.class_id || newClsRes.id;
            }
          } catch (createErr) {
            // If creation fails due to backend auto-resolution, fall back to target_class_name
            finalTargetClassName = manualClassName.trim();
          }
        }
      } else {
        finalTargetClassId = parseInt(selectedTargetClassId, 10);
      }

      // Execute atomic promotion on backend
      const result = await adminApi.promoteStudents({
        studentIds: selectedStudentIds,
        sourceClassId: parseInt(selectedSourceClassId, 10),
        targetClassId: finalTargetClassId > 0 ? finalTargetClassId : undefined,
        targetClassName: finalTargetClassName || undefined,
        remarks:
          remarks.trim() ||
          `Promoted to ${getDestinationSummary().className} (${getDestinationSummary().academicYear})`,
        pin: securityPin.trim(),
      });

      const promotedCount = result?.promoted_count || result?.count || selectedStudentIds.length;
      setStatusMessage({
        type: 'success',
        text: `Successfully promoted ${promotedCount} students to ${getDestinationSummary().className} (${getDestinationSummary().academicYear})!`,
      });

      setPreviewModalOpen(false);
      setSecurityPin('');
      setManualClassName('');

      // Refresh data
      await fetchClassesList();
      await fetchHistory();
      if (selectedSourceClassId) {
        handleSourceClassChange(selectedSourceClassId);
      }
    } catch (err) {
      if (err.errorCode === 'PIN_REQUIRED' || err.errorCode === 'INVALID_PIN_FORMAT' || err.status === 422) {
        setModalError(err.message || 'Invalid administrator security PIN.');
      } else if (err.errorCode === 'PIN_NOT_SET' || err.status === 400) {
        setModalError('No security PIN has been set for this admin account. Please set a PIN in Admin Settings first.');
      } else {
        setModalError(err.message || 'Promotion failed. Please check your credentials and try again.');
      }
    } finally {
      setActionLoading(false);
    }
  };

  const dest = getDestinationSummary();

  return (
    <div className="space-y-8">
      {/* Promotion Preview & Authorization Modal */}
      <Modal
        isOpen={previewModalOpen}
        onClose={() => !actionLoading && setPreviewModalOpen(false)}
        title="Authorize Cohort Promotion"
        subtitle="Review changes and enter your Security PIN to execute"
        maxWidth="max-w-lg"
      >
        <form onSubmit={handleExecutePromotion} className="space-y-5 text-xs">
          {modalError && (
            <div className="p-3 bg-rose-50 border border-rose-200 rounded-xl text-xs text-rose-700 flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span>{modalError}</span>
            </div>
          )}

          {/* Promotion Mapping Preview Card */}
          <div className="bg-slate-50 border border-slate-200 rounded-xl p-4 space-y-3">
            <h4 className="font-bold text-slate-800 uppercase tracking-wider text-[11px]">
              Promotion Mapping Preview
            </h4>

            <div className="grid grid-cols-2 gap-3 pb-3 border-b border-slate-200 text-xs">
              <div>
                <span className="text-slate-400 font-semibold block text-[10px] uppercase">Source Class</span>
                <p className="font-bold text-slate-900 mt-0.5">{sourceClass?.class_name || 'Source Class'}</p>
                <p className="text-[11px] text-slate-500">{sourceClass?.academic_year || 'Current Session'}</p>
              </div>

              <div>
                <span className="text-brand-600 font-semibold block text-[10px] uppercase">Destination Class</span>
                <p className="font-bold text-brand-700 mt-0.5">{dest.className}</p>
                <p className="text-[11px] text-brand-600 font-medium">{dest.academicYear}</p>
              </div>
            </div>

            <div className="flex items-center justify-between text-xs pt-1">
              <span className="text-slate-600 font-medium">Eligible Students Selected:</span>
              <Badge variant="blue" size="sm">
                {selectedStudentIds.length} Student{selectedStudentIds.length !== 1 ? 's' : ''}
              </Badge>
            </div>

            {remarks && (
              <div className="text-xs pt-1 text-slate-600">
                <span className="font-semibold text-slate-700">Remarks: </span>
                <span>{remarks}</span>
              </div>
            )}
          </div>

          {/* Security Notice */}
          <div className="p-3 bg-amber-50/70 border border-amber-200/80 rounded-xl flex items-start gap-2.5 text-xs text-amber-800">
            <AlertTriangle className="w-4 h-4 text-amber-600 shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <p className="font-semibold">Atomic Migration Protection</p>
              <p className="text-[11px] text-amber-700 leading-relaxed">
                Selected students will be transferred immediately. All past test attempts, submitted answer sheets, and grade records will remain preserved.
              </p>
            </div>
          </div>

          {/* Admin Security PIN Authorization */}
          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Administrator Security PIN <span className="text-rose-500">*</span>
            </label>
            <Input
              type="password"
              required
              maxLength={6}
              placeholder="••••"
              icon={Lock}
              className="tracking-widest font-mono text-center text-base"
              value={securityPin}
              onChange={(e) => setSecurityPin(e.target.value)}
              testTag="promotion_security_pin_input"
            />
            <p className="text-[10px] text-slate-400 mt-1 text-center">
              Enter your 4-6 digit institutional administrator security PIN
            </p>
          </div>

          <div className="flex justify-end gap-3 pt-3 border-t border-slate-100">
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={actionLoading}
              onClick={() => setPreviewModalOpen(false)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="primary"
              size="sm"
              icon={TrendingUp}
              loading={actionLoading}
              testTag="confirm_promotion_button"
            >
              Confirm & Execute Promotion
            </Button>
          </div>
        </form>
      </Modal>

      {/* Page Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Academic Class Promotions</h1>
          <p className="text-xs text-slate-500">
            Advance student cohorts to next academic year classes with custom destination naming and audit logs
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button
            size="sm"
            variant="outline"
            icon={RefreshCw}
            onClick={() => {
              fetchClassesList();
              fetchHistory();
              if (selectedSourceClassId) handleSourceClassChange(selectedSourceClassId);
            }}
          >
            Refresh
          </Button>
        </div>
      </div>

      {statusMessage.text && (
        <div
          className={`p-4 rounded-xl text-xs flex items-center gap-2 ${
            statusMessage.type === 'success'
              ? 'bg-emerald-50 text-emerald-800 border border-emerald-200'
              : 'bg-rose-50 text-rose-800 border border-rose-200'
          }`}
        >
          {statusMessage.type === 'success' ? (
            <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600" />
          ) : (
            <AlertCircle className="w-4 h-4 shrink-0 text-rose-600" />
          )}
          <span>{statusMessage.text}</span>
        </div>
      )}

      {/* Main Promotion Workbench */}
      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-slate-100 pb-4">
          <div>
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <TrendingUp className="w-5 h-5 text-brand-600" /> Cohort Progression & Advancement
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Select source class, type or choose the target cohort, and review candidate rosters
            </p>
          </div>

          {/* Mode Selector Pill */}
          <div className="flex bg-slate-100 p-1 rounded-xl text-xs font-semibold shrink-0">
            <button
              type="button"
              onClick={() => setDestinationMode('MANUAL')}
              className={`px-3 py-1.5 rounded-lg transition-all flex items-center gap-1.5 ${
                destinationMode === 'MANUAL'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <PlusCircle className="w-3.5 h-3.5 text-brand-600" />
              <span>Manual Destination</span>
            </button>
            <button
              type="button"
              onClick={() => setDestinationMode('EXISTING')}
              className={`px-3 py-1.5 rounded-lg transition-all flex items-center gap-1.5 ${
                destinationMode === 'EXISTING'
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Building className="w-3.5 h-3.5 text-indigo-600" />
              <span>Select Existing</span>
            </button>
          </div>
        </div>

        {/* Source & Destination Grid */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          {/* 1. Source Class Configuration */}
          <div className="space-y-4 p-5 bg-slate-50/70 rounded-xl border border-slate-200/70">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-slate-700">
                1. Source / Current Class
              </span>
              {sourceClass && (
                <Badge variant="blue" size="sm">
                  {students.length} Eligible
                </Badge>
              )}
            </div>

            <Select
              label="Select Current Cohort"
              placeholder="-- Choose Class to Promote --"
              options={classes.map((c) => ({
                value: c.id,
                label: `${c.class_name} (${c.academic_year || 'Session'}) ${c.department ? `- ${c.department}` : ''}`,
              }))}
              value={selectedSourceClassId}
              onChange={(e) => handleSourceClassChange(e.target.value)}
              testTag="source_class_select"
            />

            {sourceClass ? (
              <div className="p-3 bg-white rounded-lg border border-slate-200/80 text-xs space-y-1">
                <p className="font-semibold text-slate-800">{sourceClass.class_name}</p>
                <div className="flex items-center gap-4 text-slate-500 text-[11px]">
                  <span className="flex items-center gap-1">
                    <Calendar className="w-3 h-3 text-slate-400" /> {sourceClass.academic_year || 'N/A'}
                  </span>
                  <span className="flex items-center gap-1">
                    <Building className="w-3 h-3 text-slate-400" /> {sourceClass.department || 'General'}
                  </span>
                </div>
              </div>
            ) : (
              <p className="text-[11px] text-slate-400">
                Select the class from which students are advancing to begin cohort selection.
              </p>
            )}
          </div>

          {/* 2. Destination Class Configuration */}
          <div className="space-y-4 p-5 bg-indigo-50/40 rounded-xl border border-indigo-100">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold uppercase tracking-wider text-indigo-900">
                2. Target Destination Class
              </span>
              <Badge variant={destinationMode === 'MANUAL' ? 'green' : 'slate'} size="sm">
                {destinationMode === 'MANUAL' ? 'CUSTOM ENTRY' : 'EXISTING'}
              </Badge>
            </div>

            {destinationMode === 'MANUAL' ? (
              <div className="space-y-4">
                <Input
                  label="Destination Class Name"
                  required
                  placeholder="e.g. VI Class, VII Class, XI Science"
                  value={manualClassName}
                  onChange={(e) => setManualClassName(e.target.value)}
                  testTag="destination_class_name_input"
                />

                <Input
                  label="Destination Academic Year"
                  required
                  placeholder="e.g. 2026-2027"
                  value={manualAcademicYear}
                  onChange={(e) => setManualAcademicYear(e.target.value)}
                  testTag="destination_academic_year_input"
                />

                <p className="text-[11px] text-slate-500">
                  You can type any new class name. If a class matching this name and academic year does not exist yet, it will be automatically created.
                </p>
              </div>
            ) : (
              <div className="space-y-4">
                <Select
                  label="Select Existing Destination Class"
                  placeholder="-- Choose Target Class --"
                  options={classes
                    .filter((c) => String(c.id) !== String(selectedSourceClassId))
                    .map((c) => ({
                      value: c.id,
                      label: `${c.class_name} (${c.academic_year || 'Session'})`,
                    }))}
                  value={selectedTargetClassId}
                  onChange={(e) => setSelectedTargetClassId(e.target.value)}
                  testTag="destination_class_select"
                />

                <p className="text-[11px] text-slate-500">
                  Assigns the selected students to a previously created active class in the system.
                </p>
              </div>
            )}
          </div>
        </div>

        {/* Student Roster Selection */}
        {selectedSourceClassId && (
          <div className="space-y-3 pt-4 border-t border-slate-100">
            <div className="flex items-center justify-between">
              <div>
                <span className="text-xs font-bold uppercase tracking-wider text-slate-700">
                  Enrolled Students ({students.length})
                </span>
                <span className="text-xs text-slate-400 ml-2">
                  ({selectedStudentIds.length} marked for promotion)
                </span>
              </div>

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
              <div className="py-12 flex justify-center">
                <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
              </div>
            ) : students.length === 0 ? (
              <div className="p-8 bg-slate-50 rounded-xl text-center text-xs text-slate-400">
                No active approved students found in this class.
              </div>
            ) : (
              <div className="border border-slate-200 rounded-xl overflow-hidden max-h-72 overflow-y-auto divide-y divide-slate-100 text-xs">
                {students.map((student) => {
                  const isChecked = selectedStudentIds.includes(student.id);
                  return (
                    <label
                      key={student.id}
                      className={`flex items-center justify-between p-3.5 cursor-pointer hover:bg-slate-50 transition-colors ${
                        isChecked ? 'bg-brand-50/40' : ''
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
                          <p className="font-semibold text-slate-900">
                            {student.first_name} {student.last_name}
                          </p>
                          <p className="text-[11px] text-slate-500">{student.email}</p>
                        </div>
                      </div>
                      <Badge variant="slate" size="sm">
                        ID #{student.id}
                      </Badge>
                    </label>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* Remarks Input */}
        <div>
          <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
            Academic Promotion Remarks / Session Note
          </label>
          <input
            type="text"
            placeholder="e.g. Annual academic advancement for 2026-2027 academic session"
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
            className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-brand-500"
            testTag="promotion_remarks_input"
          />
        </div>

        {/* Action Button */}
        <div className="pt-4 border-t border-slate-100 flex flex-col sm:flex-row items-center justify-between gap-4">
          <div className="text-xs text-slate-500">
            {selectedStudentIds.length > 0 && (
              <span>
                Ready to advance <strong>{selectedStudentIds.length}</strong> student
                {selectedStudentIds.length !== 1 ? 's' : ''} to <strong>{dest.className}</strong> ({dest.academicYear}).
              </span>
            )}
          </div>

          <Button
            size="md"
            variant="primary"
            icon={ArrowRight}
            iconPosition="right"
            disabled={
              !selectedSourceClassId ||
              selectedStudentIds.length === 0 ||
              (destinationMode === 'MANUAL' ? !manualClassName.trim() : !selectedTargetClassId)
            }
            onClick={handleOpenPreview}
            testTag="preview_promotion_button"
          >
            Preview Promotion ({selectedStudentIds.length})
          </Button>
        </div>
      </div>

      {/* Promotion Audit Log History */}
      <div className="bg-white rounded-2xl p-6 sm:p-8 border border-slate-200 shadow-sm space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <History className="w-5 h-5 text-slate-500" /> Historical Promotion Audit Trail
            </h2>
            <p className="text-xs text-slate-500">
              Verified record of past student class upgrades and session transitions
            </p>
          </div>
          <span className="text-xs font-semibold text-slate-400">Total Logs: {history.length}</span>
        </div>

        {loadingHistory ? (
          <div className="py-8 flex justify-center">
            <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
          </div>
        ) : history.length === 0 ? (
          <div className="p-8 bg-slate-50 rounded-xl text-xs text-slate-400 text-center">
            No historical promotions logged yet. Complete your first cohort promotion above.
          </div>
        ) : (
          <div className="border border-slate-200 rounded-xl overflow-hidden text-xs">
            <div className="overflow-x-auto">
              <table className="w-full text-left">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-200 text-[10px] uppercase font-bold text-slate-500">
                    <th className="py-3 px-4">Student</th>
                    <th className="py-3 px-4">From Class</th>
                    <th className="py-3 px-4">Promoted To</th>
                    <th className="py-3 px-4">Remarks / Note</th>
                    <th className="py-3 px-4 text-right">Promotion Date</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {history.map((log, idx) => (
                    <tr key={idx} className="hover:bg-slate-50/70">
                      <td className="py-3 px-4 font-semibold text-slate-900">
                        {log.student_name || `Student #${log.student_id}`}
                      </td>
                      <td className="py-3 px-4 text-slate-500">
                        {log.from_class_name || log.old_class_name || 'Previous Session'}
                      </td>
                      <td className="py-3 px-4 font-bold text-brand-700">
                        {log.to_class_name || log.new_class_name}
                      </td>
                      <td className="py-3 px-4 text-slate-600 max-w-xs truncate">
                        {log.remarks || log.academic_year_note || 'Session Advancement'}
                      </td>
                      <td className="py-3 px-4 text-right text-[11px] text-slate-400 whitespace-nowrap">
                        {log.promoted_at || log.created_at
                          ? new Date(log.promoted_at || log.created_at).toLocaleString([], {
                              dateStyle: 'short',
                              timeStyle: 'short',
                            })
                          : 'Recent'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
