import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, Play, Clock, CheckCircle2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { studentApi } from '../../services/api/student';

export default function AssignedTestsPage() {
  const [available, setAvailable] = useState([]);
  const [completed, setCompleted] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    studentApi
      .getTests()
      .then((res) => {
        setAvailable(res?.available_tests || res?.tests || []);
        setCompleted(res?.completed_tests || []);
      })
      .catch((err) => setError(err?.message || 'Failed to load assigned tests.'))
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="flex justify-center py-20"><Loader2 className="w-7 h-7 animate-spin text-brand-600" /></div>
    );
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Assigned Tests</h1>
        <p className="text-xs text-slate-500 mt-0.5">Assessments published for your academic class and groups</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card title={`Available Tests (${available.length})`}>
        {available.length === 0 ? (
          <EmptyState icon={ClipboardList} title="No active tests available" description="Check back later when your instructor publishes new assessments." />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {available.map((t) => (
              <div key={t.id} className="p-5 rounded-2xl border border-slate-200 bg-white flex flex-col justify-between gap-4">
                <div className="space-y-2">
                  <div className="flex items-center justify-between gap-2">
                    <Badge variant="indigo">{t.subject || 'Assessment'}</Badge>
                    <span className="text-xs text-slate-500 flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5" /> {t.duration_minutes} mins
                    </span>
                  </div>
                  <h3 className="text-base font-bold text-slate-900">{t.title}</h3>
                  <p className="text-xs text-slate-500">
                    Questions: {t.total_questions ?? t.question_count ?? '—'} • Total Marks: {t.total_marks}
                  </p>
                </div>
                <Link to={`/student/tests/${t.id}/take`}>
                  <Button variant="primary" className="w-full" icon={Play}>
                    Start Assessment
                  </Button>
                </Link>
              </div>
            ))}
          </div>
        )}
      </Card>

      {completed.length > 0 && (
        <Card title={`Completed Tests (${completed.length})`}>
          <div className="divide-y divide-slate-100">
            {completed.map((t) => (
              <div key={t.id || t.attempt_id} className="py-3.5 flex items-center justify-between gap-4">
                <div>
                  <h3 className="text-sm font-bold text-slate-900">{t.title}</h3>
                  <p className="text-xs text-slate-500">{t.subject} • {t.total_marks} Marks</p>
                </div>
                <Link to="/student/results">
                  <Button size="xs" variant="outline" icon={CheckCircle2}>View Results</Button>
                </Link>
              </div>
            ))}
          </div>
        </Card>
      )}
    </div>
  );
}
