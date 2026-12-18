import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { BarChart3, Globe, EyeOff, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';
import { formatDateTime } from '../../utils/formatters';

export default function ResultsPage() {
  const { testId: routeTestId } = useParams();
  const navigate = useNavigate();
  const [tests, setTests] = useState([]);
  const [selectedTestId, setSelectedTestId] = useState(routeTestId || '');
  const [testInfo, setTestInfo] = useState(null);
  const [attempts, setAttempts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [toggling, setToggling] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    adminApi
      .getTests()
      .then((res) => {
        const list = res?.tests || [];
        setTests(list);
        if (!routeTestId && list.length > 0) {
          setSelectedTestId(String(list[0].id));
        }
      })
      .catch((err) => setError(err?.message || 'Failed to load tests.'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (routeTestId) setSelectedTestId(routeTestId);
  }, [routeTestId]);

  const loadAttempts = async (tid) => {
    if (!tid) return;
    setLoading(true);
    setError('');
    try {
      const res = await adminApi.getTestAttempts(tid);
      setTestInfo(res?.test || null);
      setAttempts(res?.attempts || []);
    } catch (err) {
      setError(err?.message || 'Failed to load attempts.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (selectedTestId) loadAttempts(selectedTestId);
  }, [selectedTestId]);

  const handleTogglePublishResults = async () => {
    if (!testInfo) return;
    setToggling(true);
    try {
      await adminApi.publishResults(testInfo.id, !testInfo.is_result_published);
      loadAttempts(testInfo.id);
    } catch (err) {
      setError(err?.message || 'Failed to update result visibility.');
    } finally {
      setToggling(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900">Evaluation & Results</h1>
          <p className="text-xs text-slate-500 mt-0.5">Inspect candidate scores and control result publication</p>
        </div>
        <div className="flex items-center gap-3">
          <div className="w-64">
            <Select
              value={selectedTestId}
              onChange={(e) => {
                setSelectedTestId(e.target.value);
                navigate(`/admin/tests/${e.target.value}/results`);
              }}
              placeholder="Select a test..."
              options={tests.map((t) => ({ value: String(t.id), label: t.title }))}
            />
          </div>
          {testInfo && (
            <Button
              variant={testInfo.is_result_published ? 'outline' : 'primary'}
              icon={testInfo.is_result_published ? EyeOff : Globe}
              loading={toggling}
              onClick={handleTogglePublishResults}
            >
              {testInfo.is_result_published ? 'Withhold Results' : 'Publish Results'}
            </Button>
          )}
        </div>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card title={testInfo ? `${testInfo.title} — Attempts (${attempts.length})` : 'Test Attempts'}>
        {loading ? (
          <div className="flex justify-center py-12"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : attempts.length === 0 ? (
          <EmptyState icon={BarChart3} title="No student attempts" description="No submissions recorded for this assessment yet." />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
                  <th className="py-3 px-3">Student</th>
                  <th className="py-3 px-3">Status</th>
                  <th className="py-3 px-3">Score</th>
                  <th className="py-3 px-3">Accuracy</th>
                  <th className="py-3 px-3">Submitted</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {attempts.map((a, idx) => (
                  <tr key={a.id || a.attempt_id || idx} className="hover:bg-slate-50/70">
                    <td className="py-3 px-3">
                      <p className="font-bold text-slate-900">{a.student_name || `${a.first_name || ''} ${a.last_name || ''}`}</p>
                      <p className="text-xs text-slate-500">{a.email}</p>
                    </td>
                    <td className="py-3 px-3">
                      <Badge variant={a.status === 'SUBMITTED' || a.status === 'AUTO_SUBMITTED' ? 'success' : 'warning'}>
                        {a.status}
                      </Badge>
                    </td>
                    <td className="py-3 px-3 font-bold text-slate-900">
                      {a.score ?? 0} / {a.total_marks ?? testInfo?.total_marks ?? '—'}
                    </td>
                    <td className="py-3 px-3 text-xs font-semibold text-brand-700">
                      {a.percentage !== undefined ? `${Number(a.percentage).toFixed(1)}%` : '—'}
                    </td>
                    <td className="py-3 px-3 text-xs text-slate-500">
                      {formatDateTime(a.submission_time || a.submitted_at)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>
    </div>
  );
}
