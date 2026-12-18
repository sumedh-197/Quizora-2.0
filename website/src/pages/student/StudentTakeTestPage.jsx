import React, { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { Clock, CheckCircle2, AlertCircle, Send, Flag, ChevronLeft, ChevronRight, Loader2 } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { studentApi } from '../../services/api/student';
import { formatDuration } from '../../utils/formatters';

export default function StudentTakeTestPage() {
  const { testId } = useParams();
  const navigate = useNavigate();

  const [attemptId, setAttemptId] = useState(null);
  const [testTitle, setTestTitle] = useState('');
  const [questions, setQuestions] = useState([]);
  const [answers, setAnswers] = useState({});
  const [flagged, setFlagged] = useState({});
  const [currentIdx, setCurrentIdx] = useState(0);
  const [remainingSeconds, setRemainingSeconds] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const timerRef = useRef(null);

  useEffect(() => {
    let active = true;
    studentApi
      .startAttempt(Number(testId))
      .then((res) => {
        if (!active) return;
        setAttemptId(res.attempt_id);
        setTestTitle(res.title || `Test #${testId}`);
        setQuestions(res.questions || []);
        setRemainingSeconds(res.remaining_seconds ?? (res.duration_minutes ? res.duration_minutes * 60 : 1800));
      })
      .catch((err) => {
        if (active) setError(err?.message || 'Unable to start test attempt.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [testId]);

  useEffect(() => {
    if (remainingSeconds === null || submitting) return;
    if (remainingSeconds <= 0) {
      handleSubmit(true);
      return;
    }
    timerRef.current = setTimeout(() => {
      setRemainingSeconds((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearTimeout(timerRef.current);
  }, [remainingSeconds, submitting]);

  const handleSelectOption = async (question, optionId) => {
    const qId = question.id;
    const isMulti = question.question_type === 'MULTI_MCQ';
    let nextSelected;
    if (isMulti) {
      const current = Array.isArray(answers[qId]) ? answers[qId] : [];
      nextSelected = current.includes(optionId)
        ? current.filter((x) => x !== optionId)
        : [...current, optionId];
    } else {
      nextSelected = [optionId];
    }

    setAnswers((prev) => ({ ...prev, [qId]: nextSelected }));

    if (attemptId) {
      try {
        await studentApi.saveAnswer({
          attemptId,
          questionId: qId,
          selectedOptionId: nextSelected[0] ?? null,
          selectedOptionIds: nextSelected,
          isMarkedForReview: !!flagged[qId],
        });
      } catch {
        // Silent autosave retry handled on final submit
      }
    }
  };

  const handleSubmit = async (auto = false) => {
    if (submitting || !attemptId) return;
    setSubmitting(true);
    setError('');
    try {
      await studentApi.submitAttempt({ attemptId, answers });
      navigate('/student/results', { replace: true });
    } catch (err) {
      setError(err?.message || (auto ? 'Auto-submission failed.' : 'Submission failed.'));
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="flex flex-col items-center justify-center py-20 gap-3">
        <Loader2 className="w-8 h-8 animate-spin text-brand-600" />
        <p className="text-sm text-slate-500">Initializing exam session & server timer...</p>
      </div>
    );
  }

  if (error && questions.length === 0) {
    return (
      <Card>
        <div className="text-center py-8 space-y-4">
          <AlertCircle className="w-10 h-10 text-rose-500 mx-auto" />
          <p className="text-sm font-semibold text-slate-800">{error}</p>
          <Button variant="outline" onClick={() => navigate('/student/tests')}>
            Back to Assigned Tests
          </Button>
        </div>
      </Card>
    );
  }

  const currentQuestion = questions[currentIdx];
  const selectedIds = currentQuestion ? answers[currentQuestion.id] || [] : [];

  return (
    <div className="space-y-6">
      {/* Header & Countdown */}
      <div className="bg-white rounded-2xl border border-slate-200 p-4 sm:p-5 flex flex-wrap items-center justify-between gap-4 shadow-sm">
        <div>
          <h1 className="text-lg font-black text-slate-900">{testTitle}</h1>
          <p className="text-xs text-slate-500">
            Question {currentIdx + 1} of {questions.length}
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className={`px-3.5 py-2 rounded-xl border text-sm font-mono font-bold flex items-center gap-2 ${
            remainingSeconds !== null && remainingSeconds < 120
              ? 'bg-rose-50 border-rose-200 text-rose-700 animate-pulse'
              : 'bg-slate-50 border-slate-200 text-slate-800'
          }`}>
            <Clock className="w-4 h-4" />
            <span>{remainingSeconds !== null ? formatDuration(remainingSeconds) : '--:--'}</span>
          </div>
          <Button variant="primary" icon={Send} loading={submitting} onClick={() => handleSubmit(false)}>
            Submit Test
          </Button>
        </div>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Question Card */}
        <div className="lg:col-span-8">
          {currentQuestion && (
            <Card>
              <div className="space-y-5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Badge variant="primary">Q{currentIdx + 1}</Badge>
                    <Badge variant="default">{currentQuestion.marks || 1} mark(s)</Badge>
                  </div>
                  <Button
                    size="xs"
                    variant={flagged[currentQuestion.id] ? 'secondary' : 'outline'}
                    icon={Flag}
                    onClick={() =>
                      setFlagged((prev) => ({
                        ...prev,
                        [currentQuestion.id]: !prev[currentQuestion.id],
                      }))
                    }
                  >
                    {flagged[currentQuestion.id] ? 'Flagged' : 'Mark for Review'}
                  </Button>
                </div>

                <h2 className="text-base sm:text-lg font-bold text-slate-900 leading-relaxed">
                  {currentQuestion.question_text}
                </h2>

                <div className="space-y-2.5">
                  {(currentQuestion.options || []).map((opt) => {
                    const checked = selectedIds.includes(opt.id);
                    return (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => handleSelectOption(currentQuestion, opt.id)}
                        className={`w-full text-left p-4 rounded-xl border transition-all flex items-center gap-3 ${
                          checked
                            ? 'bg-brand-50 border-brand-500 text-brand-900 font-semibold shadow-sm'
                            : 'bg-white border-slate-200 hover:border-slate-300 text-slate-700'
                        }`}
                      >
                        <span
                          className={`w-5 h-5 rounded-full border flex items-center justify-center shrink-0 ${
                            checked ? 'border-brand-600 bg-brand-600 text-white' : 'border-slate-300'
                          }`}
                        >
                          {checked && <CheckCircle2 className="w-3.5 h-3.5" />}
                        </span>
                        <span className="text-sm">{opt.option_text}</span>
                      </button>
                    );
                  })}
                </div>

                <div className="flex items-center justify-between pt-4 border-t border-slate-100">
                  <Button
                    variant="outline"
                    icon={ChevronLeft}
                    disabled={currentIdx === 0}
                    onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
                  >
                    Previous
                  </Button>
                  <Button
                    variant="primary"
                    icon={ChevronRight}
                    iconPosition="right"
                    disabled={currentIdx === questions.length - 1}
                    onClick={() => setCurrentIdx((i) => Math.min(questions.length - 1, i + 1))}
                  >
                    Next
                  </Button>
                </div>
              </div>
            </Card>
          )}
        </div>

        {/* Question Palette */}
        <div className="lg:col-span-4">
          <Card title="Question Palette">
            <div className="grid grid-cols-5 gap-2">
              {questions.map((q, idx) => {
                const answered = (answers[q.id] || []).length > 0;
                const isFlagged = !!flagged[q.id];
                const isCurrent = idx === currentIdx;
                return (
                  <button
                    key={q.id}
                    type="button"
                    onClick={() => setCurrentIdx(idx)}
                    className={`h-10 rounded-xl text-xs font-bold border transition-all ${
                      isCurrent ? 'ring-2 ring-brand-500 ring-offset-1 ' : ''
                    }${
                      isFlagged
                        ? 'bg-amber-50 border-amber-300 text-amber-800'
                        : answered
                        ? 'bg-emerald-50 border-emerald-300 text-emerald-800'
                        : 'bg-slate-50 border-slate-200 text-slate-600'
                    }`}
                  >
                    {idx + 1}
                  </button>
                );
              })}
            </div>
            <div className="mt-4 pt-4 border-t border-slate-100 text-xs text-slate-500 space-y-1">
              <p>Answered: {Object.values(answers).filter((a) => a.length > 0).length} / {questions.length}</p>
              <p>Flagged: {Object.values(flagged).filter(Boolean).length}</p>
            </div>
          </Card>
        </div>
      </div>
    </div>
  );
}
