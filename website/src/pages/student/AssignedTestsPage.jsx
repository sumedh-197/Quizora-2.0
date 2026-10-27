import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { FileCheck, Clock, Award, HelpCircle, ArrowRight, RefreshCw, Loader2, AlertCircle, CheckCircle2 } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';

export default function AssignedTestsPage() {
  const [tests, setTests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedTest, setSelectedTest] = useState(null);
  const [detailsLoading, setDetailsLoading] = useState(false);
  const [testDetails, setTestDetails] = useState(null);

  const navigate = useNavigate();

  const fetchTests = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await studentApi.getTests();
      const available = data?.available_tests || [];
      const completed = data?.completed_tests || [];
      const list = data?.tests || (available.length > 0 || completed.length > 0 ? [...available, ...completed] : (Array.isArray(data) ? data : []));
      setTests(list);
    } catch (err) {
      setError(err.message || 'Failed to load assigned tests.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTests();
  }, []);

  const handleOpenDetails = async (test) => {
    setSelectedTest(test);
    setDetailsLoading(true);
    try {
      const data = await studentApi.getTestDetails(test.id);
      setTestDetails(data?.test || data);
    } catch (err) {
      setTestDetails(test);
    } finally {
      setDetailsLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Test Instructions & Confirmation Modal */}
      <Modal
        isOpen={!!selectedTest}
        onClose={() => setSelectedTest(null)}
        title={selectedTest?.title || 'Examination Briefing'}
        subtitle={`Subject: ${selectedTest?.subject}`}
      >
        {detailsLoading ? (
          <div className="py-8 flex justify-center">
            <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
          </div>
        ) : (
          <div className="space-y-4 text-xs">
            <div className="grid grid-cols-3 gap-3 p-3 bg-slate-50 rounded-xl text-center">
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Time Limit</p>
                <p className="font-bold text-slate-800 mt-0.5">{testDetails?.duration_minutes} Minutes</p>
              </div>
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Total Marks</p>
                <p className="font-bold text-slate-800 mt-0.5">{testDetails?.total_marks}</p>
              </div>
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Questions</p>
                <p className="font-bold text-brand-600 mt-0.5">{testDetails?.total_questions || 'Multiple'}</p>
              </div>
            </div>

            <div className="space-y-1.5 p-3 bg-indigo-50/50 border border-indigo-100 rounded-xl text-indigo-900">
              <p className="font-bold text-[11px] uppercase tracking-wider">Candidate Instructions:</p>
              <p className="leading-relaxed whitespace-pre-wrap">
                {testDetails?.instructions || 'Answer all questions. Once the examination starts, the countdown timer cannot be paused. Ensure an uninterrupted internet connection.'}
              </p>
            </div>

            <div className="p-3 bg-amber-50 border border-amber-200 rounded-xl flex items-start gap-2.5 text-amber-800 text-[11px]">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-amber-600" />
              <span>
                Single-device enforcement active. Opening this test in another window will revoke previous sessions.
              </span>
            </div>

            <div className="pt-3 border-t border-slate-100 flex justify-end gap-3">
              <Button size="sm" variant="outline" onClick={() => setSelectedTest(null)}>
                Cancel
              </Button>
              <Button
                size="sm"
                variant="primary"
                onClick={() => {
                  const id = selectedTest.id;
                  setSelectedTest(null);
                  navigate(`/student/tests/${id}/take`);
                }}
              >
                Start Examination Now
              </Button>
            </div>
          </div>
        )}
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Assigned Examinations</h1>
          <p className="text-xs text-slate-500">
            Assessments distributed to your class cohort
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchTests}>
          Refresh
        </Button>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Retrieving assigned tests...</p>
        </div>
      ) : tests.length === 0 ? (
        <EmptyState
          icon={FileCheck}
          title="No examinations assigned"
          description="There are currently no active tests scheduled for your class."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {tests.map((test) => {
            const isCompleted = test.has_attempt === true || test.attempt_status === 'SUBMITTED' || test.attempt_status === 'TIMED_OUT' || test.is_attempted === true;
            const canResume = test.can_resume || test.attempt_status === 'IN_PROGRESS';
            const isUpcoming = test.is_upcoming;
            const isExpired = test.is_expired;

            return (
              <div
                key={test.id}
                className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-5 space-y-4 flex flex-col justify-between hover:shadow-md transition-shadow"
              >
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <span className="text-[10px] font-bold uppercase tracking-wider text-brand-600 bg-brand-50 px-2 py-0.5 rounded border border-brand-200">
                      {test.subject}
                    </span>
                    {canResume ? (
                      <Badge variant="amber" size="sm">In Progress</Badge>
                    ) : isCompleted ? (
                      <Badge variant="green" size="sm">Completed</Badge>
                    ) : isUpcoming ? (
                      <Badge variant="gray" size="sm">Upcoming</Badge>
                    ) : isExpired ? (
                      <Badge variant="red" size="sm">Expired</Badge>
                    ) : (
                      <Badge variant="blue" size="sm">Available</Badge>
                    )}
                  </div>

                  <div>
                    <h3 className="text-base font-bold text-slate-900">{test.title}</h3>
                    <p className="text-xs text-slate-500 mt-1 line-clamp-2">
                      {test.description || test.instructions || 'Standard multiple choice examination.'}
                    </p>
                  </div>

                  <div className="flex items-center gap-4 text-xs text-slate-600 pt-1">
                    <span className="flex items-center gap-1 font-semibold">
                      <Clock className="w-3.5 h-3.5 text-slate-400" />
                      <span>{test.duration_minutes} Mins</span>
                    </span>
                    <span className="flex items-center gap-1 font-semibold">
                      <Award className="w-3.5 h-3.5 text-slate-400" />
                      <span>{test.total_marks} Marks</span>
                    </span>
                  </div>
                </div>

                <div className="pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
                  {canResume ? (
                    <Button
                      size="sm"
                      variant="primary"
                      className="bg-amber-600 hover:bg-amber-700 text-white font-bold"
                      onClick={() => navigate(`/student/tests/${test.id}/take`)}
                    >
                      Resume Exam
                    </Button>
                  ) : isCompleted ? (
                    <Link to="/student/results">
                      <Button size="sm" variant="outline">
                        View Past Score
                      </Button>
                    </Link>
                  ) : isUpcoming ? (
                    <Button size="sm" variant="outline" disabled>
                      Scheduled
                    </Button>
                  ) : isExpired ? (
                    <Button size="sm" variant="outline" disabled>
                      Closed
                    </Button>
                  ) : (
                    <Button
                      size="sm"
                      variant="primary"
                      onClick={() => handleOpenDetails(test)}
                    >
                      Begin Exam
                    </Button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
