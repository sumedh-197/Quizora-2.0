import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { HelpCircle, Plus, Trash2, ArrowLeft, RefreshCw, Loader2, CheckCircle2, Award } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Modal from '../../components/common/Modal';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function QuestionBankPage() {
  const { testId } = useParams();
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [addModalOpen, setAddModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);

  const [questionText, setQuestionText] = useState('');
  const [marks, setMarks] = useState(1);
  const [options, setOptions] = useState([
    { text: '', is_correct: true },
    { text: '', is_correct: false },
    { text: '', is_correct: false },
    { text: '', is_correct: false },
  ]);

  const fetchQuestions = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getTestQuestions(testId);
      const list = data?.questions || (Array.isArray(data) ? data : []);
      setQuestions(list);
    } catch (err) {
      setError(err.message || 'Failed to load test questions.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchQuestions();
  }, [testId]);

  const handleOptionChange = (index, text) => {
    const updated = [...options];
    updated[index].text = text;
    setOptions(updated);
  };

  const handleCorrectOptionSelect = (index) => {
    const updated = options.map((opt, i) => ({
      ...opt,
      is_correct: i === index,
    }));
    setOptions(updated);
  };

  const handleAddQuestion = async (e) => {
    e.preventDefault();
    if (!questionText.trim()) {
      alert('Question text cannot be blank.');
      return;
    }
    if (options.some((opt) => !opt.text.trim())) {
      alert('Please fill out all 4 option choices.');
      return;
    }

    setActionLoading(true);
    try {
      await adminApi.addQuestion({
        test_id: testId,
        question_type: 'SINGLE_MCQ',
        question_text: questionText.trim(),
        marks: parseFloat(marks) || 1.0,
        options: options.map((opt) => ({
          option_text: opt.text.trim(),
          is_correct: opt.is_correct ? 1 : 0,
        })),
      });

      setAddModalOpen(false);
      setQuestionText('');
      setMarks(1);
      setOptions([
        { text: '', is_correct: true },
        { text: '', is_correct: false },
        { text: '', is_correct: false },
        { text: '', is_correct: false },
      ]);
      fetchQuestions();
    } catch (err) {
      alert(err.message || 'Failed to add question.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDeleteQuestion = async (questionId) => {
    if (!window.confirm('Delete this question from the examination?')) return;
    try {
      await adminApi.deleteQuestion(questionId, testId);
      setQuestions(questions.filter((q) => (q.question_id || q.id) !== questionId));
    } catch (err) {
      alert(err.message || 'Failed to delete question.');
    }
  };

  return (
    <div className="space-y-6">
      {/* Add Question Modal */}
      <Modal
        isOpen={addModalOpen}
        onClose={() => setAddModalOpen(false)}
        title="Add Question to Examination"
        subtitle={`Test ID #${testId}`}
        maxWidth="max-w-2xl"
      >
        <form onSubmit={handleAddQuestion} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Question Statement <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={3}
              required
              placeholder="e.g. Which normal form ensures that all non-key attributes are fully functionally dependent on the primary key?"
              value={questionText}
              onChange={(e) => setQuestionText(e.target.value)}
              className="w-full rounded-lg border border-slate-300 p-3 text-xs focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="w-36">
            <Input
              label="Marks"
              required
              type="number"
              min="1"
              value={marks}
              onChange={(e) => setMarks(e.target.value)}
            />
          </div>

          <div className="space-y-2 pt-2">
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider">
              Multiple Choice Options (Select the correct answer)
            </label>

            {options.map((opt, idx) => (
              <div key={idx} className="flex items-center gap-3 p-2 rounded-lg border border-slate-200">
                <input
                  type="radio"
                  name="correct_option"
                  checked={opt.is_correct}
                  onChange={() => handleCorrectOptionSelect(idx)}
                  className="w-4 h-4 text-brand-600 focus:ring-brand-500"
                  title="Mark as correct answer"
                />
                <span className="text-xs font-bold text-slate-500 w-6">
                  {String.fromCharCode(65 + idx)}.
                </span>
                <input
                  type="text"
                  required
                  placeholder={`Option ${String.fromCharCode(65 + idx)} text`}
                  value={opt.text}
                  onChange={(e) => handleOptionChange(idx, e.target.value)}
                  className="flex-1 text-xs border-0 focus:outline-none focus:ring-0 p-1"
                />
                {opt.is_correct && (
                  <Badge variant="green" size="sm">Correct Answer</Badge>
                )}
              </div>
            ))}
          </div>

          <div className="flex justify-end gap-3 pt-4 border-t border-slate-100">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => setAddModalOpen(false)}
            >
              Cancel
            </Button>
            <Button
              type="submit"
              variant="primary"
              size="sm"
              loading={actionLoading}
            >
              Save Question
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <Link
            to="/admin/tests"
            className="inline-flex items-center gap-1.5 text-xs text-slate-500 hover:text-slate-800 font-semibold mb-2"
          >
            <ArrowLeft className="w-4 h-4" /> Back to Examinations
          </Link>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">
            Question Bank — Test #{testId}
          </h1>
          <p className="text-xs text-slate-500">
            Curate questions, define answer choices, and assign point values
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchQuestions}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setAddModalOpen(true)}>
            Add Question
          </Button>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading questions from question bank...</p>
        </div>
      ) : questions.length === 0 ? (
        <EmptyState
          icon={HelpCircle}
          title="Question bank is empty"
          description="Add questions to this examination before assigning it to student cohorts."
          actionLabel="Add First Question"
          onAction={() => setAddModalOpen(true)}
        />
      ) : (
        <div className="space-y-4">
          {questions.map((q, idx) => (
            <div
              key={q.id || idx}
              className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4"
            >
              <div className="flex items-start justify-between gap-4">
                <div className="flex items-center gap-2">
                  <span className="w-6 h-6 rounded-md bg-brand-50 text-brand-700 font-bold flex items-center justify-center text-xs">
                    {idx + 1}
                  </span>
                  <Badge variant="blue" size="sm">{q.marks || 1} {q.marks === 1 ? 'Mark' : 'Marks'}</Badge>
                </div>

                <button
                  onClick={() => handleDeleteQuestion(q.question_id || q.id)}
                  className="p-1 text-slate-400 hover:text-rose-600 hover:bg-rose-50 rounded"
                  title="Delete question"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>

              <h3 className="text-sm font-semibold text-slate-900 leading-relaxed">
                {q.question_text || q.text}
              </h3>

              {/* Options */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                {(q.options || []).map((opt, optIdx) => {
                  const isCorrect = opt.is_correct === true || opt.is_correct === 1 || opt.is_correct === '1';
                  return (
                    <div
                      key={opt.id || optIdx}
                      className={`p-2.5 rounded-lg border flex items-center justify-between ${
                        isCorrect
                          ? 'bg-emerald-50/70 border-emerald-300 text-emerald-900 font-medium'
                          : 'bg-slate-50 border-slate-200 text-slate-700'
                      }`}
                    >
                      <div className="flex items-center gap-2">
                        <span className="font-bold text-slate-400">{String.fromCharCode(65 + optIdx)}.</span>
                        <span>{opt.option_text || opt.text}</span>
                      </div>
                      {isCorrect && (
                        <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
                      )}
                    </div>
                  );
                })}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
