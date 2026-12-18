import React, { useEffect, useState } from 'react';
import { BarChart3, Eye, CheckCircle2, XCircle, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import Modal from '../../components/common/Modal';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';
import { formatDateTime } from '../../utils/formatters';

export default function StudentResultsPage() {
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [detail, setDetail] = useState(null);
  const [loadingDetail, setLoadingDetail] = useState(false);

  useEffect(() => {
    studentApi
      .getHistory()
      .then((res) => setHistory(res?.history || []))
      .catch((err) => setError(err?.message || 'Failed to load attempt history.'))
      .finally(() => setLoading(false));
  }, []);

  const openResult = async (attemptId) => {
    setLoadingDetail(true);
    try {
      const res = await studentApi.getResultView(attemptId);
      setDetail(res);
    } catch (err) {
      setError(err?.message || 'Failed to load scorecard.');
    } finally {
      setLoadingDetail(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Results & Attempt History</h1>
        <p className="text-xs text-slate-500 mt-0.5">View evaluated scorecards once released by your instructor</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        {loading ? (
          <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : history.length === 0 ? (
          <EmptyState icon={BarChart3} title="No attempts recorded" description="Your submitted tests and released scores will appear here." />
        ) : (
          <div className="divide-y divide-slate-100">
            {history.map((item, idx) => {
              const aid = item.attempt_id || item.id;
              return (
                <div key={aid || idx} className="py-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <h3 className="text-sm font-bold text-slate-900">{item.title || item.test_title}</h3>
                      <Badge variant={item.is_result_published ? 'success' : 'warning'}>
                        {item.is_result_published ? 'Published' : 'Withheld'}
                      </Badge>
                    </div>
                    <p className="text-xs text-slate-500">
                      {item.subject} • Submitted {formatDateTime(item.submission_time || item.submitted_at)}
                    </p>
                  </div>

                  <div className="flex items-center gap-3">
                    {item.is_result_published && (
                      <div className="text-right">
                        <p className="text-sm font-black text-slate-900">
                          {item.score ?? 0} / {item.total_marks ?? '—'}
                        </p>
                        {item.percentage !== undefined && (
                          <p className="text-xs font-semibold text-brand-600">{Number(item.percentage).toFixed(1)}%</p>
                        )}
                      </div>
                    )}
                    <Button size="xs" variant="outline" icon={Eye} onClick={() => openResult(aid)}>
                      Inspect
                    </Button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </Card>

      <Modal
        isOpen={!!detail || loadingDetail}
        onClose={() => setDetail(null)}
        title={detail?.title || 'Test Scorecard'}
        size="lg"
      >
        {loadingDetail ? (
          <div className="flex justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : detail && !detail.is_published ? (
          <p className="text-sm text-slate-600">
            {detail.message || 'Your assessment was submitted successfully. Results will appear once released by your administrator.'}
          </p>
        ) : detail ? (
          <div className="space-y-4">
            <div className="grid grid-cols-3 gap-3 text-center">
              <div className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                <p className="text-xs text-slate-500">Score</p>
                <p className="text-lg font-black text-slate-900">{detail.score ?? 0} / {detail.total_marks}</p>
              </div>
              <div className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                <p className="text-xs text-slate-500">Accuracy</p>
                <p className="text-lg font-black text-brand-600">{Number(detail.percentage || 0).toFixed(1)}%</p>
              </div>
              <div className="p-3 rounded-xl bg-slate-50 border border-slate-200">
                <p className="text-xs text-slate-500">Correct</p>
                <p className="text-lg font-black text-emerald-600">{detail.correct_answers ?? '—'}</p>
              </div>
            </div>

            {(detail.questions || detail.answers || []).map((q, idx) => (
              <div key={idx} className="p-3.5 rounded-xl border border-slate-200 space-y-1 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-900">Q{idx + 1}. {q.question_text}</span>
                  {q.is_correct ? (
                    <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
                  ) : (
                    <XCircle className="w-4 h-4 text-rose-500 shrink-0" />
                  )}
                </div>
                {q.selected_option_text && <p className="text-slate-600">Your Answer: {q.selected_option_text}</p>}
                {q.correct_option_text && <p className="text-emerald-700 font-semibold">Correct Answer: {q.correct_option_text}</p>}
              </div>
            ))}
          </div>
        ) : null}
      </Modal>
    </div>
  );
}
