import React, { useState } from 'react';
import { Star, Send, CheckCircle2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Select from '../../components/common/Select';
import { studentApi } from '../../services/api/student';

export default function StudentFeedbackPage() {
  const [category, setCategory] = useState('GENERAL');
  const [rating, setRating] = useState(5);
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSending(true);
    setError('');
    try {
      await studentApi.submitFeedback({ category, rating, message: message.trim() });
      setSubmitted(true);
      setMessage('');
    } catch (err) {
      setError(err?.message || 'Failed to submit feedback.');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Share Feedback</h1>
        <p className="text-xs text-slate-500 mt-0.5">Rate your examination experience and send suggestions to administrators</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card>
        {submitted ? (
          <div className="text-center py-8 space-y-3">
            <CheckCircle2 className="w-10 h-10 text-emerald-500 mx-auto" />
            <h2 className="text-lg font-bold text-slate-900">Thank You for Your Feedback!</h2>
            <p className="text-xs text-slate-600">Your submission has been recorded for faculty review.</p>
            <Button variant="outline" size="sm" onClick={() => setSubmitted(false)}>
              Submit Another Review
            </Button>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="space-y-5">
            <Select
              label="Topic Category"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              options={[
                { value: 'GENERAL', label: 'General Experience' },
                { value: 'ASSESSMENT', label: 'Exam Interface & Questions' },
                { value: 'PERFORMANCE', label: 'Speed & Reliability' },
                { value: 'SUGGESTION', label: 'Feature Suggestion' },
              ]}
            />

            <div className="space-y-1.5">
              <label className="block text-xs font-semibold text-slate-700">Rating</label>
              <div className="flex items-center gap-2">
                {[1, 2, 3, 4, 5].map((num) => (
                  <button
                    key={num}
                    type="button"
                    onClick={() => setRating(num)}
                    className="p-1.5 rounded-lg hover:bg-slate-100 transition-colors"
                  >
                    <Star
                      className={`w-6 h-6 ${
                        num <= rating ? 'fill-amber-400 text-amber-400' : 'text-slate-300'
                      }`}
                    />
                  </button>
                ))}
                <span className="text-xs font-semibold text-slate-600 ml-2">{rating} / 5</span>
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="block text-xs font-semibold text-slate-700">Comments</label>
              <textarea
                rows={4}
                required
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                placeholder="Share your experience or suggestions..."
                className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
              />
            </div>

            <Button type="submit" variant="primary" icon={Send} loading={sending}>
              Submit Feedback
            </Button>
          </form>
        )}
      </Card>
    </div>
  );
}
