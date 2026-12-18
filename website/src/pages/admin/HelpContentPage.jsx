import React, { useEffect, useState } from 'react';
import { HelpCircle, Plus, Trash2, Loader2, AlertCircle } from 'lucide-react';
import Card from '../../components/common/Card';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function HelpContentPage() {
  const [faqs, setFaqs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ question: '', answer: '', category_key: 'general', audience: 'STUDENT' });

  const loadFaqs = async () => {
    setLoading(true);
    try {
      const res = await adminApi.getHelpFaqs('ALL');
      setFaqs(res?.faqs || []);
    } catch (err) {
      setError(err?.message || 'Failed to load FAQ entries.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFaqs();
  }, []);

  const handleAdd = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      await adminApi.addHelpFaq({
        ...form,
        is_published: true,
      });
      setForm({ question: '', answer: '', category_key: 'general', audience: 'STUDENT' });
      loadFaqs();
    } catch (err) {
      setError(err?.message || 'Failed to save FAQ.');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await adminApi.deleteHelpFaq(id);
      setFaqs((prev) => prev.filter((f) => f.id !== id && f.faq_id !== id));
    } catch (err) {
      setError(err?.message || 'Failed to delete FAQ.');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-black text-slate-900">Help Center CMS</h1>
        <p className="text-xs text-slate-500 mt-0.5">Manage public and candidate Help Center FAQs</p>
      </div>

      {error && (
        <div className="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-center gap-2">
          <AlertCircle className="w-4 h-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      <Card title="Add FAQ Entry">
        <form onSubmit={handleAdd} className="space-y-4">
          <Input
            label="Question"
            required
            value={form.question}
            onChange={(e) => setForm({ ...form, question: e.target.value })}
            placeholder="e.g., How do I reset my Security PIN?"
          />
          <div className="space-y-1.5">
            <label className="block text-xs font-semibold text-slate-700">Answer</label>
            <textarea
              rows={3}
              required
              value={form.answer}
              onChange={(e) => setForm({ ...form, answer: e.target.value })}
              placeholder="Write clear instructions..."
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
            />
          </div>
          <Button type="submit" variant="primary" icon={Plus} loading={saving}>
            Publish FAQ
          </Button>
        </form>
      </Card>

      <Card title={`Published FAQs (${faqs.length})`}>
        {loading ? (
          <div className="flex justify-center py-8"><Loader2 className="w-6 h-6 animate-spin text-brand-600" /></div>
        ) : faqs.length === 0 ? (
          <EmptyState icon={HelpCircle} title="No FAQs yet" description="Create help entries above to assist students." />
        ) : (
          <div className="divide-y divide-slate-100">
            {faqs.map((f) => {
              const fid = f.id || f.faq_id;
              return (
                <div key={fid} className="py-4 flex items-start justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <h3 className="text-sm font-bold text-slate-900">{f.question}</h3>
                      <Badge variant="default">{f.category_key || 'general'}</Badge>
                    </div>
                    <p className="text-xs text-slate-600">{f.answer}</p>
                  </div>
                  <Button size="xs" variant="ghost" icon={Trash2} className="text-rose-600" onClick={() => handleDelete(fid)}>
                    Delete
                  </Button>
                </div>
              );
            })}
          </div>
        )}
      </Card>
    </div>
  );
}
