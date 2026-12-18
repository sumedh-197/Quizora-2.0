import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Plus, Trash2, ArrowLeft, CheckCircle2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function QuestionBankPage() {
  const { testId } = useParams();
  const [questions, setQuestions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const [qText, setQText] = useState('');
  const [qType, setQType] = useState('SINGLE_MCQ');
  const [marks, setMarks] = useState(1);
  const [options, setOptions] = useState([
    { text: '', is_correct: true },
    { text: '', is_correct: false },
    { text: '', is_correct: false },
    { text: '', is_correct: false },
  ]);

  const loadQuestions = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getTestQuestions(testId);
      setQuestions(res?.questions || []);
    } catch (err) {
      setError(err?.message || 'Failed to load questions.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadQuestions();
  }, [testId]);

  const handleOptionChange = (idx, value) => {
    setOptions((prev) => prev.map((o, i) => (i === idx ? { ...o, text: value } : o)));
  };

  const handleCorrectToggle = (idx) => {
    setOptions((prev) =>
      prev.map((o, i) => {
        if (qType === 'MULTI_MCQ') {
          return i === idx ? { ...o, is_correct: !o.is_correct } : o;
        }
        return { ...o, is_correct: i === idx };
      })
    );
  };

  const handleAdd = async (e) => {
    e.preventDefault();
    setError('');
    const validOpts = options.filter((o) => o.text.trim() !== '');
    if (validOpts.length < 2 || !validOpts.some((o) => o.is_correct)) {
      setError('Provide at least 2 options and mark at least 1 correct option.');
      return;
    }
    setSaving(true);
    try {
      await adminApi.addQuestion({
        test_id: Number(testId),
        question_text: qText.trim(),
        question_type: qType,
        marks: Number(marks),
        options: validOpts.map((o) => ({ option_text: o.text.trim(), is_correct: o.is_correct })),
      });
      setQText('');
      setOptions([
        { text: '', is_correct: true },
        { text: '', is_correct: false },
        { text: '', is_correct: false },
        { text: '', is_correct: false },
      ]);
      loadQuestions();
    } catch (err) {
      setError(err?.message || 'Failed to add question.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (qId) => {
    try {
      await adminApi.deleteQuestion(qId, Number(testId));
      setQuestions((prev) => prev.filter((q) => q.id !== qId));
    } catch (err) {
      setError(err?.message || 'Failed to delete question.');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link to="/admin/tests">
            <Button variant="outline" size="sm" icon={ArrowLeft}>Back to Tests</Button>
          </Link>
          <div>
            <h1 className="text-2xl font-black text-slate-900">Question Bank (Test #{testId})</h1>
            <p className="text-xs text-slate-500">Add and manage assessment items</p>
          </div>
        </div>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card title="Add New Question">
        <form onSubmit={handleAdd} className="space-y-4">
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Question Text</label>
            <textarea
              required
              rows={2}
              value={qText}
              onChange={(e) => setQText(e.target.value)}
              placeholder="Enter question stem..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Select
              label="Question Type"
              value={qType}
              onChange={(e) => setQType(e.target.value)}
              options={[
                { value: 'SINGLE_MCQ', label: 'Single Choice MCQ' },
                { value: 'MULTI_MCQ', label: 'Multiple Choice MCQ' },
                { value: 'TRUE_FALSE', label: 'True / False' },
              ]}
            />
            <Input
              label="Marks"
              type="number"
              min={0.5}
              step="0.5"
              value={marks}
              onChange={(e) => setMarks(e.target.value)}
            />
          </div>

          <div className="space-y-2">
            <p className="text-xs font-semibold text-slate-700">Options (select correct answer)</p>
            {options.map((opt, idx) => (
              <div key={idx} className="flex items-center gap-3">
                <input
                  type={qType === 'MULTI_MCQ' ? 'checkbox' : 'radio'}
                  name="correctOption"
                  checked={opt.is_correct}
                  onChange={() => handleCorrectToggle(idx)}
                  className="text-brand-600"
                />
                <input
                  type="text"
                  value={opt.text}
                  onChange={(e) => handleOptionChange(idx, e.target.value)}
                  placeholder={`Option ${idx + 1}`}
                  className="flex-1 rounded-xl border border-slate-200 px-3 py-2 text-sm"
                />
              </div>
            ))}
          </div>

          <Button type="submit" variant="primary" icon={Plus} loading={saving}>
            Add Question to Test
          </Button>
        </form>
      </Card>

      <Card title={`Existing Questions (${questions.length})`}>
        {loading ? (
          <div className="flex justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : questions.length === 0 ? (
          <EmptyState title="No questions yet" description="Use the form above to add questions to this test." />
        ) : (
          <div className="space-y-4">
            {questions.map((q, idx) => (
              <div key={q.id} className="p-4 rounded-xl border border-slate-200 bg-slate-50/50 space-y-2">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-brand-600">Q{idx + 1}</span>
                      <Badge variant="indigo">{q.question_type || 'SINGLE_MCQ'}</Badge>
                      <Badge variant="default">{q.marks} mark(s)</Badge>
                    </div>
                    <p className="text-sm font-bold text-slate-900 mt-1">{q.question_text}</p>
                  </div>
                  <Button size="xs" variant="ghost" icon={Trash2} className="text-rose-600" onClick={() => handleDelete(q.id)}>
                    Delete
                  </Button>
                </div>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
                  {(q.options || []).map((o, oIdx) => (
                    <div
                      key={o.id || oIdx}
                      className={`px-3 py-1.5 rounded-lg text-xs border flex items-center gap-2 ${
                        o.is_correct ? 'bg-emerald-50 border-emerald-200 text-emerald-800 font-semibold' : 'bg-white border-slate-200 text-slate-600'
                      }`}
                    >
                      {o.is_correct && <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 shrink-0" />}
                      <span>{o.option_text}</span>
                    </div>
                  ))}
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
