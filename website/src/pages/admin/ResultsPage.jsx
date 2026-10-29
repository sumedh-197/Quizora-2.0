import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { 
  Award, 
  CheckCircle2, 
  Clock, 
  RefreshCw, 
  Loader2, 
  ArrowLeft, 
  Eye, 
  EyeOff, 
  BarChart3, 
  AlertCircle 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function ResultsPage() {
  const { testId: routeTestId } = useParams();
  const [tests, setTests] = useState([]);
  const [selectedTestId, setSelectedTestId] = useState(routeTestId || '');

  const [testData, setTestData] = useState(null);
  const [attempts, setAttempts] = useState([]);
  const [loading, setLoading] = useState(false);
  const [publishLoading, setPublishLoading] = useState(false);

  useEffect(() => {
    adminApi.getTests()
      .then((data) => {
        const list = data?.tests || (Array.isArray(data) ? data : []);
        setTests(list);
        if (!selectedTestId && list.length > 0) {
          setSelectedTestId(list[0].id);
        }
      })
      .catch(() => setTests([]));
  }, []);

  const fetchAttempts = async (tId) => {
    if (!tId) return;
    setLoading(true);
    try {
      const data = await adminApi.getTestAttempts(tId);
      setTestData(data?.test || null);
      setAttempts(data?.attempts || (Array.isArray(data) ? data : []));
    } catch (err) {
      setAttempts([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (selectedTestId) {
      fetchAttempts(selectedTestId);
    }
  }, [selectedTestId]);

  const handleTogglePublishResults = async () => {
    if (!testData) return;
    const nextState = !testData.is_result_published;
    setPublishLoading(true);
    try {
      await adminApi.publishResults(testData.id, nextState);
      setTestData({ ...testData, is_result_published: nextState });
    } catch (err) {
      alert(err.message || 'Failed to toggle result publication.');
    } finally {
      setPublishLoading(false);
    }
  };

  const isPublished = testData?.is_result_published === true || testData?.is_result_published === 1 || testData?.is_result_published === '1';

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Examinations & Score Releases</h1>
          <p className="text-xs text-slate-500">
            Review candidate attempts, score distributions, and control student answer release
          </p>
        </div>
        <div className="flex items-center gap-3">
          <select
            value={selectedTestId}
            onChange={(e) => setSelectedTestId(e.target.value)}
            className="text-xs font-semibold bg-white border border-slate-300 rounded-lg px-3 py-2 text-slate-700 focus:outline-none focus:ring-2 focus:ring-brand-500"
          >
            {tests.map((t) => (
              <option key={t.id} value={t.id}>
                {t.title} (#{t.id})
              </option>
            ))}
          </select>

          <Button
            size="sm"
            variant="outline"
            icon={RefreshCw}
            onClick={() => fetchAttempts(selectedTestId)}
          >
            Refresh
          </Button>
        </div>
      </div>

      {/* Control Banner for Selected Test */}
      {testData && (
        <div className="bg-white rounded-xl p-6 border border-slate-200/90 shadow-sm flex flex-col md:flex-row items-center justify-between gap-4">
          <div className="space-y-1 text-center md:text-left">
            <div className="flex items-center justify-center md:justify-start gap-2">
              <h2 className="text-lg font-bold text-slate-900">{testData.title}</h2>
              <Badge variant={isPublished ? 'green' : 'amber'} dot size="sm">
                {isPublished ? 'RESULTS RELEASED' : 'WITHHELD / UNDER REVIEW'}
              </Badge>
            </div>
            <p className="text-xs text-slate-500">
              Duration: {testData.duration_minutes}m • Total Marks: {testData.total_marks} • Total Attempts: {attempts.length}
            </p>
          </div>

          <div className="flex items-center gap-3">
            <Button
              size="sm"
              variant={isPublished ? 'outline' : 'primary'}
              icon={isPublished ? EyeOff : Eye}
              loading={publishLoading}
              onClick={handleTogglePublishResults}
            >
              {isPublished ? 'Withhold Scores from Students' : 'Release Scores & Answers'}
            </Button>
          </div>
        </div>
      )}

      {/* Attempts Table */}
      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading attempt logs and evaluations...</p>
        </div>
      ) : attempts.length === 0 ? (
        <EmptyState
          icon={Award}
          title="No student attempts yet"
          description="When students launch and complete this test, their evaluated answers and percentage will populate here."
        />
      ) : (
        <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm overflow-hidden text-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-500">
                  <th className="py-3 px-4">Student</th>
                  <th className="py-3 px-4">Class</th>
                  <th className="py-3 px-4">Score</th>
                  <th className="py-3 px-4">Percentage</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-4">Submitted At</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {attempts.map((attempt) => (
                  <tr key={attempt.id || attempt.attempt_id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-4 font-semibold text-slate-900">
                      {attempt.student_name || attempt.first_name ? `${attempt.first_name} ${attempt.last_name}` : `Student #${attempt.user_id}`}
                    </td>
                    <td className="py-3 px-4 text-slate-600">{attempt.class_name || 'N/A'}</td>
                    <td className="py-3 px-4 font-bold text-slate-900">
                      {attempt.score ?? 0} / {testData?.total_marks || attempt.total_marks || 100}
                    </td>
                    <td className="py-3 px-4 font-bold text-brand-600">
                      {attempt.percentage ?? 0}%
                    </td>
                    <td className="py-3 px-4">
                      <Badge
                        variant={
                          attempt.status === 'COMPLETED' || attempt.status === 'SUBMITTED'
                            ? 'green'
                            : attempt.status === 'TIMED_OUT'
                            ? 'amber'
                            : 'slate'
                        }
                        size="sm"
                      >
                        {attempt.status || 'SUBMITTED'}
                      </Badge>
                    </td>
                    <td className="py-3 px-4 text-slate-400 text-[11px]">
                      {attempt.submitted_at || attempt.end_time || attempt.created_at}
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
