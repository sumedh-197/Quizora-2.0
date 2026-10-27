import React, { useEffect, useState, useRef } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { 
  Clock, 
  AlertTriangle, 
  CheckCircle2, 
  HelpCircle, 
  ChevronLeft, 
  ChevronRight, 
  Send, 
  Loader2, 
  ShieldCheck, 
  Award,
  ArrowRight
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import { studentApi } from '../../services/api/student';

export default function StudentTakeTestPage() {
  const { testId } = useParams();
  const navigate = useNavigate();

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [attemptData, setAttemptData] = useState(null);
  const [currentIndex, setCurrentIndex] = useState(0);

  // Selected answers map: question_id -> selected_option_id
  const [answers, setAnswers] = useState({});
  const [savingStatus, setSavingStatus] = useState('');

  // Countdown timer in seconds
  const [secondsRemaining, setSecondsRemaining] = useState(0);
  const timerRef = useRef(null);

  // Submit confirmation modal
  const [confirmSubmitOpen, setConfirmSubmitOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [submitResult, setSubmitResult] = useState(null);

  useEffect(() => {
    async function startTest() {
      setLoading(true);
      setError('');
      try {
        const data = await studentApi.startAttempt(testId);
        setAttemptData(data);

        const durationMins = data?.test?.duration_minutes || 30;
        const serverRemaining = data?.remaining_seconds !== undefined ? Number(data.remaining_seconds) : (durationMins * 60);
        setSecondsRemaining(serverRemaining);

        // Preload any already selected answers if resuming attempt
        if (data?.saved_answers) {
          setAnswers(data.saved_answers);
        }
      } catch (err) {
        setError(err.message || 'Unable to launch examination. You may have already completed it or time has expired.');
      } finally {
        setLoading(false);
      }
    }

    startTest();

    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [testId]);

  // Countdown timer loop
  useEffect(() => {
    if (secondsRemaining <= 0 || !attemptData || submitResult) return;

    timerRef.current = setInterval(() => {
      setSecondsRemaining((prev) => {
        if (prev <= 1) {
          clearInterval(timerRef.current);
          handleTimeOutSubmit();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timerRef.current);
  }, [secondsRemaining, attemptData, submitResult]);

  const handleTimeOutSubmit = async () => {
    alert('Time has expired! Submitting your answers automatically.');
    await executeSubmission();
  };

  const handleOptionSelect = async (questionId, optionId) => {
    if (submitResult) return;
    const updatedAnswers = { ...answers, [questionId]: optionId };
    setAnswers(updatedAnswers);
    setSavingStatus('Saving...');

    try {
      if (attemptData?.attempt_id) {
        await studentApi.saveAnswer({
          attemptId: attemptData.attempt_id,
          questionId,
          selectedOptionId: optionId,
          selectedOptionIds: [optionId],
        });
        setSavingStatus('Saved');
        setTimeout(() => setSavingStatus(''), 1500);
      }
    } catch (err) {
      setSavingStatus('Offline saved');
    }
  };

  const executeSubmission = async () => {
    setSubmitting(true);
    try {
      const res = await studentApi.submitAttempt({
        attemptId: attemptData.attempt_id,
        answers,
      });
      setSubmitResult(res || { is_result_published: false });
      setConfirmSubmitOpen(false);
    } catch (err) {
      alert(err.message || 'Failed to submit examination.');
    } finally {
      setSubmitting(false);
    }
  };

  const formatTime = (secs) => {
    const mins = Math.floor(secs / 60);
    const rem = secs % 60;
    return `${mins.toString().padStart(2, '0')}:${rem.toString().padStart(2, '0')}`;
  };

  if (loading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center space-y-3">
        <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
        <p className="text-sm font-semibold text-slate-700">Initializing secure examination environment...</p>
        <p className="text-xs text-slate-400">Verifying single-device session integrity</p>
      </div>
    );
  }

  if (error || !attemptData) {
    return (
      <div className="max-w-md mx-auto py-16 text-center space-y-4">
        <div className="w-12 h-12 rounded-full bg-rose-100 text-rose-600 flex items-center justify-center mx-auto">
          <AlertTriangle className="w-6 h-6" />
        </div>
        <h2 className="text-xl font-bold text-slate-900">Examination Unavailable</h2>
        <p className="text-xs text-slate-500">{error || 'Could not start examination.'}</p>
        <Link to="/student/tests">
          <Button size="sm" variant="primary">Return to My Tests</Button>
        </Link>
      </div>
    );
  }

  // If successfully submitted, show result screen!
  if (submitResult) {
    const isPub = submitResult.is_result_published === true || submitResult.is_result_published === 1 || submitResult.is_result_published === '1';
    return (
      <div className="max-w-xl mx-auto py-12 text-center space-y-6">
        <div className="w-16 h-16 rounded-2xl bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto shadow-md">
          <CheckCircle2 className="w-10 h-10" />
        </div>
        <div className="space-y-1">
          <h2 className="text-2xl font-black text-slate-900">Examination Submitted Successfully</h2>
          <p className="text-xs text-slate-500">Your answers have been permanently recorded and timestamped.</p>
        </div>

        {isPub && submitResult.percentage !== undefined ? (
          <div className="p-6 bg-white rounded-2xl border border-slate-200 shadow-sm space-y-3 max-w-sm mx-auto">
            <span className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Instant Evaluation</span>
            <div className="text-4xl font-black text-brand-600">
              {submitResult.percentage}%
            </div>
            <p className="text-xs text-slate-600 font-semibold">
              Score: {submitResult.score} / {submitResult.total_marks || attemptData?.test?.total_marks}
            </p>
          </div>
        ) : (
          <div className="p-5 bg-amber-50 rounded-xl border border-amber-200 text-xs text-amber-800 max-w-md mx-auto space-y-1">
            <p className="font-bold">Scores Under Faculty Review</p>
            <p className="text-[11px] text-amber-700">
              This examination uses Manual Result Mode. Evaluated scores and question explanations will be visible once released by faculty.
            </p>
          </div>
        )}

        <div className="flex justify-center gap-3 pt-4">
          <Link to="/student/results">
            <Button size="md" variant="primary">
              View History & Results
            </Button>
          </Link>
          <Link to="/student/dashboard">
            <Button size="md" variant="outline">
              Return to Dashboard
            </Button>
          </Link>
        </div>
      </div>
    );
  }

  const questions = attemptData.questions || [];
  const currentQuestion = questions[currentIndex];
  const totalQuestions = questions.length;
  const answeredCount = Object.keys(answers).length;

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {/* Submit Confirmation Modal */}
      <Modal
        isOpen={confirmSubmitOpen}
        onClose={() => setConfirmSubmitOpen(false)}
        title="Submit Examination?"
        subtitle="Please review your progress before final evaluation"
      >
        <div className="space-y-4 text-xs">
          <div className="p-4 bg-slate-50 rounded-xl border border-slate-100 space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-slate-500">Questions Answered:</span>
              <strong className="text-slate-800">{answeredCount} of {totalQuestions}</strong>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-slate-500">Unanswered Questions:</span>
              <strong className={totalQuestions - answeredCount > 0 ? 'text-amber-600 font-bold' : 'text-emerald-600'}>
                {totalQuestions - answeredCount}
              </strong>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-slate-500">Remaining Time:</span>
              <strong className="text-slate-800">{formatTime(secondsRemaining)}</strong>
            </div>
          </div>

          <p className="text-slate-600">
            Once submitted, your answers will be finalized and locked against changes. Are you sure you wish to finish now?
          </p>

          <div className="pt-3 border-t border-slate-100 flex justify-end gap-3">
            <Button size="sm" variant="outline" onClick={() => setConfirmSubmitOpen(false)}>
              Continue Working
            </Button>
            <Button
              size="sm"
              variant="primary"
              loading={submitting}
              onClick={executeSubmission}
            >
              Confirm & Submit
            </Button>
          </div>
        </div>
      </Modal>

      {/* Top Assessment Header */}
      <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm p-4 sm:p-5 flex flex-col sm:flex-row items-center justify-between gap-4 sticky top-20 z-30">
        <div>
          <span className="text-[10px] font-bold uppercase tracking-wider text-brand-600 bg-brand-50 px-2 py-0.5 rounded border border-brand-200">
            {attemptData.test?.subject || 'Assessment'}
          </span>
          <h1 className="text-base font-bold text-slate-900 mt-1">{attemptData.test?.title}</h1>
        </div>

        <div className="flex items-center gap-4">
          {savingStatus && (
            <span className="text-[11px] font-semibold text-slate-400 italic">
              {savingStatus}
            </span>
          )}

          {/* Countdown Clock */}
          <div className={`flex items-center gap-2 px-3 py-1.5 rounded-xl font-mono text-sm font-bold border ${
            secondsRemaining < 300
              ? 'bg-rose-50 text-rose-700 border-rose-300 animate-pulse'
              : 'bg-slate-900 text-white border-slate-800'
          }`}>
            <Clock className="w-4 h-4" />
            <span>{formatTime(secondsRemaining)}</span>
          </div>

          <Button
            size="sm"
            variant="primary"
            onClick={() => setConfirmSubmitOpen(true)}
          >
            Submit Exam
          </Button>
        </div>
      </div>

      {/* Main Question Card & Palette */}
      <div className="grid grid-cols-1 lg:grid-cols-4 gap-6">
        {/* Question Area */}
        <div className="lg:col-span-3 bg-white rounded-2xl border border-slate-200/90 shadow-sm p-6 sm:p-8 space-y-6">
          <div className="flex items-center justify-between border-b border-slate-100 pb-4">
            <div className="flex items-center gap-2">
              <span className="text-xs font-bold text-slate-400">Question {currentIndex + 1} of {totalQuestions}</span>
              <Badge variant="blue" size="sm">{currentQuestion?.marks || 1} pt</Badge>
            </div>
            {answers[currentQuestion?.id] && (
              <Badge variant="green" size="sm">Answered</Badge>
            )}
          </div>

          <h2 className="text-base sm:text-lg font-semibold text-slate-900 leading-relaxed">
            {currentQuestion?.question_text || currentQuestion?.text}
          </h2>

          {/* Options */}
          <div className="space-y-3 pt-2">
            {(currentQuestion?.options || []).map((opt, optIdx) => {
              const isSelected = answers[currentQuestion.id] === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => handleOptionSelect(currentQuestion.id, opt.id)}
                  className={`w-full text-left p-4 rounded-xl border transition-all flex items-center justify-between text-xs sm:text-sm ${
                    isSelected
                      ? 'bg-brand-50 border-brand-500 text-brand-900 font-semibold shadow-sm'
                      : 'bg-slate-50/50 border-slate-200 text-slate-700 hover:bg-slate-100/70 hover:border-slate-300'
                  }`}
                >
                  <div className="flex items-center gap-3">
                    <span className={`w-6 h-6 rounded-full flex items-center justify-center font-bold text-xs ${
                      isSelected ? 'bg-brand-600 text-white' : 'bg-slate-200 text-slate-600'
                    }`}>
                      {String.fromCharCode(65 + optIdx)}
                    </span>
                    <span>{opt.option_text || opt.text}</span>
                  </div>
                  {isSelected && (
                    <CheckCircle2 className="w-5 h-5 text-brand-600 shrink-0" />
                  )}
                </button>
              );
            })}
          </div>

          {/* Navigation Controls */}
          <div className="pt-6 border-t border-slate-100 flex items-center justify-between">
            <Button
              size="sm"
              variant="outline"
              icon={ChevronLeft}
              disabled={currentIndex === 0}
              onClick={() => setCurrentIndex(currentIndex - 1)}
            >
              Previous
            </Button>

            <span className="text-xs text-slate-400">
              {currentIndex + 1} / {totalQuestions}
            </span>

            {currentIndex < totalQuestions - 1 ? (
              <Button
                size="sm"
                variant="primary"
                icon={ChevronRight}
                iconPosition="right"
                onClick={() => setCurrentIndex(currentIndex + 1)}
              >
                Next Question
              </Button>
            ) : (
              <Button
                size="sm"
                variant="primary"
                icon={Send}
                onClick={() => setConfirmSubmitOpen(true)}
              >
                Finish & Submit
              </Button>
            )}
          </div>
        </div>

        {/* Question Palette Sidebar */}
        <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm p-5 space-y-4 h-fit">
          <div className="border-b border-slate-100 pb-3">
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-800">Question Palette</h3>
            <p className="text-[11px] text-slate-500 mt-0.5">
              {answeredCount} of {totalQuestions} completed
            </p>
          </div>

          <div className="grid grid-cols-4 sm:grid-cols-5 lg:grid-cols-4 gap-2">
            {questions.map((q, idx) => {
              const qId = q.question_id ?? q.id;
              const isAnswered = !!answers[qId];
              const isCurrent = idx === currentIndex;
              return (
                <button
                  key={qId || idx}
                  type="button"
                  onClick={() => setCurrentIndex(idx)}
                  className={`h-9 rounded-lg font-bold text-xs transition-all flex items-center justify-center ${
                    isCurrent
                      ? 'ring-2 ring-brand-600 ring-offset-2'
                      : ''
                  } ${
                    isAnswered
                      ? 'bg-brand-600 text-white'
                      : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}
                >
                  {idx + 1}
                </button>
              );
            })}
          </div>

          <div className="pt-3 border-t border-slate-100 text-[11px] text-slate-500 space-y-1.5">
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded bg-brand-600" />
              <span>Answered</span>
            </div>
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded bg-slate-200" />
              <span>Unanswered</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
