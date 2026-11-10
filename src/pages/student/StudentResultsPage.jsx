import React, { useEffect, useState } from 'react';
import { Award, Clock, CheckCircle2, XCircle, RefreshCw, Loader2, Eye, AlertCircle, FileText } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';

export default function StudentResultsPage() {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Detailed attempt breakdown modal
  const [selectedAttemptId, setSelectedAttemptId] = useState(null);
  const [resultDetail, setResultDetail] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const fetchHistory = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await studentApi.getHistory();
      const list = data?.history || (Array.isArray(data) ? data : []);
      setHistory(list);
    } catch (err) {
      setError(err.message || 'Failed to load test history.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchHistory();
  }, []);

  const handleOpenDetail = async (attemptId) => {
    setSelectedAttemptId(attemptId);
    setDetailLoading(true);
    try {
      const data = await studentApi.getResultView(attemptId);
      setResultDetail(data?.result || data);
    } catch (err) {
      alert(err.message || 'Failed to load attempt breakdown.');
      setSelectedAttemptId(null);
    } finally {
      setDetailLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Detailed Result Review Modal */}
      <Modal
        isOpen={!!selectedAttemptId}
        onClose={() => {
          setSelectedAttemptId(null);
          setResultDetail(null);
        }}
        title="Examination Performance Breakdown"
        subtitle={`Attempt #${selectedAttemptId}`}
        maxWidth="max-w-3xl"
      >
        {detailLoading ? (
          <div className="py-12 flex justify-center">
            <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          </div>
        ) : resultDetail ? (
          <div className="space-y-6 text-xs">
            {/* Score Summary Box */}
            <div className="p-4 bg-slate-50 rounded-xl border border-slate-200 grid grid-cols-3 gap-4 text-center">
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Score</p>
                <p className="text-xl font-black text-slate-900 mt-0.5">
                  {resultDetail.score ?? resultDetail.marks_obtained ?? 0} / {resultDetail.total_marks || 100}
                </p>
              </div>
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Percentage</p>
                <p className="text-xl font-black text-brand-600 mt-0.5">
                  {resultDetail.percentage !== undefined ? `${resultDetail.percentage}%` : 'N/A'}
                </p>
              </div>
              <div>
                <p className="text-slate-400 font-bold uppercase text-[10px]">Status</p>
                <p className="font-bold text-slate-800 mt-1">
                  <Badge variant={resultDetail.status === 'TIMED_OUT' ? 'amber' : 'green'} size="sm">
                    {resultDetail.status || 'SUBMITTED'}
                  </Badge>
                </p>
              </div>
            </div>

            {/* If unreleased */}
            {resultDetail.is_result_published === false || resultDetail.is_result_published === 0 || resultDetail.is_result_published === '0' ? (
              <div className="p-5 bg-amber-50 rounded-xl border border-amber-200 text-amber-800 space-y-1">
                <p className="font-bold">Detailed Answers Withheld by Faculty</p>
                <p className="text-[11px] text-amber-700">
                  This examination uses Manual Result Mode. The question-by-question answer review will be unlocked as soon as your instructor completes cohort evaluations.
                </p>
              </div>
            ) : (
              /* Question Review List */
              <div className="space-y-4 max-h-[50vh] overflow-y-auto pr-1">
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">
                  Question-by-Question Evaluation
                </h4>
                {(resultDetail.questions || resultDetail.answers || []).map((q, idx) => {
                  const isCorrect = q.is_correct === true || q.is_correct === 1 || q.is_correct === '1';
                  return (
                    <div
                      key={idx}
                      className={`p-4 rounded-xl border space-y-2 ${
                        isCorrect
                          ? 'bg-emerald-50/40 border-emerald-200'
                          : 'bg-rose-50/40 border-rose-200'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-slate-700">Question {idx + 1}</span>
                        <Badge variant={isCorrect ? 'green' : 'red'} size="sm">
                          {isCorrect ? 'Correct' : 'Incorrect'}
                        </Badge>
                      </div>
                      <p className="text-slate-900 font-medium">{q.question_text || q.text}</p>
                      <div className="text-[11px] space-y-1 pt-1 text-slate-600">
                        <p>
                          <span className="font-semibold text-slate-700">Your Answer: </span>
                          <span className={isCorrect ? 'text-emerald-700 font-semibold' : 'text-rose-700 font-semibold'}>
                            {q.selected_option_text || q.student_answer || 'No answer selected'}
                          </span>
                        </p>
                        {!isCorrect && q.correct_option_text && (
                          <p>
                            <span className="font-semibold text-slate-700">Correct Answer: </span>
                            <span className="text-emerald-700 font-semibold">{q.correct_option_text}</span>
                          </p>
                        )}
                        {q.explanation && (
                          <p className="pt-1 text-slate-500 italic">Explanation: {q.explanation}</p>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        ) : null}
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Examinations History & Results</h1>
          <p className="text-xs text-slate-500">
            Review past scores, evaluated answers, and examination timestamps
          </p>
        </div>
        <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchHistory}>
          Refresh
        </Button>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading attempt history...</p>
        </div>
      ) : history.length === 0 ? (
        <EmptyState
          icon={Award}
          title="No completed examinations yet"
          description="Your test scores and performance breakdowns will appear here once you take an assigned test."
        />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm overflow-hidden text-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3 px-4">Examination</th>
                  <th className="py-3 px-4">Subject</th>
                  <th className="py-3 px-4">Score</th>
                  <th className="py-3 px-4">Percentage</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4">Completed Date</th>
                  <th className="py-3 px-4 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {history.map((item) => (
                  <tr key={item.id || item.attempt_id} className="hover:bg-slate-50/70">
                    <td className="py-3.5 px-4 font-bold text-slate-900">
                      {item.test_title || item.title || `Test #${item.test_id}`}
                    </td>
                    <td className="py-3.5 px-4 text-slate-600">{item.subject || 'General'}</td>
                    <td className="py-3.5 px-4 font-black text-slate-900">
                      {item.score !== undefined ? `${item.score} / ${item.total_marks || 100}` : 'Pending'}
                    </td>
                    <td className="py-3.5 px-4 font-black text-brand-600">
                      {item.percentage !== undefined ? `${item.percentage}%` : 'N/A'}
                    </td>
                    <td className="py-3.5 px-4">
                      <Badge
                        variant={item.status === 'TIMED_OUT' ? 'amber' : 'green'}
                        size="sm"
                      >
                        {item.status || 'SUBMITTED'}
                      </Badge>
                    </td>
                    <td className="py-3.5 px-4 text-slate-400 text-[11px]">
                      {item.submitted_at || item.created_at}
                    </td>
                    <td className="py-3.5 px-4 text-right">
                      <Button
                        size="sm"
                        variant="ghost"
                        icon={Eye}
                        onClick={() => handleOpenDetail(item.id || item.attempt_id)}
                      >
                        Review
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
