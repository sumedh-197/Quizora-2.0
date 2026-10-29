import React, { useEffect, useState } from 'react';
import { HelpCircle, RefreshCw, Loader2, BookOpen, Plus, Trash2, CheckCircle2, AlertCircle, Layers } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Select from '../../components/common/Select';
import Badge from '../../components/common/Badge';
import Modal from '../../components/common/Modal';
import { adminApi } from '../../services/api/admin';

export default function HelpContentPage() {
  const [faqs, setFaqs] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [audienceFilter, setAudienceFilter] = useState('ALL');
  const [addModalOpen, setAddModalOpen] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [statusMessage, setStatusMessage] = useState({ type: '', text: '' });

  const [formData, setFormData] = useState({
    category_key: 'general',
    question: '',
    answer: '',
    language_code: 'en',
    display_order: 10,
    is_published: 1,
  });

  const fetchData = async () => {
    setLoading(true);
    setStatusMessage({ type: '', text: '' });
    try {
      const [faqData, catData] = await Promise.all([
        adminApi.getHelpFaqs(audienceFilter),
        adminApi.getHelpCategories(),
      ]);
      setFaqs(faqData?.faqs || (Array.isArray(faqData) ? faqData : []));
      setCategories(catData?.categories || (Array.isArray(catData) ? catData : []));
    } catch (err) {
      setFaqs([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, [audienceFilter]);

  const handleAddFaq = async (e) => {
    e.preventDefault();
    setActionLoading(true);
    try {
      await adminApi.addHelpFaq({
        category_key: formData.category_key,
        display_order: parseInt(formData.display_order, 10) || 10,
        is_published: formData.is_published ? 1 : 0,
        language_code: formData.language_code || 'en',
        question: formData.question.trim(),
        answer: formData.answer.trim(),
        translations: {
          [formData.language_code || 'en']: {
            question: formData.question.trim(),
            answer: formData.answer.trim(),
          },
        },
      });
      setAddModalOpen(false);
      setFormData({
        category_key: 'general',
        question: '',
        answer: '',
        language_code: 'en',
        display_order: 10,
        is_published: 1,
      });
      setStatusMessage({ type: 'success', text: 'Knowledge base FAQ successfully published.' });
      fetchData();
    } catch (err) {
      alert(err.message || 'Failed to add FAQ.');
    } finally {
      setActionLoading(false);
    }
  };

  const handleDeleteFaq = async (faqId) => {
    if (!window.confirm('Are you sure you want to delete this FAQ?')) return;
    try {
      await adminApi.deleteHelpFaq(faqId);
      setFaqs(faqs.filter((f) => f.id !== faqId));
      setStatusMessage({ type: 'success', text: 'FAQ deleted successfully.' });
    } catch (err) {
      alert(err.message || 'Failed to delete FAQ.');
    }
  };

  return (
    <div className="max-w-5xl mx-auto space-y-6">
      {/* Add FAQ Modal */}
      <Modal
        isOpen={addModalOpen}
        onClose={() => setAddModalOpen(false)}
        title="Add Knowledge Base FAQ"
        subtitle="Publish a self-help troubleshooting answer for students and staff"
      >
        <form onSubmit={handleAddFaq} className="space-y-4">
          <div className="grid grid-cols-2 gap-4">
            <Select
              label="Category"
              options={[
                { value: 'general', label: 'General / Platform' },
                { value: 'exam', label: 'Examinations & Timer' },
                { value: 'account', label: 'Account & Password' },
                { value: 'technical', label: 'Network & Connectivity' },
              ]}
              value={formData.category_key}
              onChange={(e) => setFormData({ ...formData, category_key: e.target.value })}
            />

            <Input
              label="Display Priority Order"
              type="number"
              value={formData.display_order}
              onChange={(e) => setFormData({ ...formData, display_order: e.target.value })}
            />
          </div>

          <Input
            label="Question"
            required
            placeholder="e.g. How do I request a class transfer?"
            value={formData.question}
            onChange={(e) => setFormData({ ...formData, question: e.target.value })}
          />

          <div>
            <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
              Answer Explanation <span className="text-rose-500">*</span>
            </label>
            <textarea
              rows={4}
              required
              placeholder="Step-by-step guidance answering this question clearly..."
              value={formData.answer}
              onChange={(e) => setFormData({ ...formData, answer: e.target.value })}
              className="w-full text-xs p-3 rounded-lg border border-slate-300 focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div className="flex justify-end gap-3 pt-3">
            <Button type="button" variant="outline" size="sm" onClick={() => setAddModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" loading={actionLoading}>
              Publish FAQ
            </Button>
          </div>
        </form>
      </Modal>

      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Help & Knowledge Base Content</h1>
          <p className="text-xs text-slate-500">
            Curate automated support FAQs, troubleshooting categories, and student guides
          </p>
        </div>
        <div className="flex items-center gap-3">
          <Button size="sm" variant="outline" icon={RefreshCw} onClick={fetchData}>
            Refresh
          </Button>
          <Button size="sm" variant="primary" icon={Plus} onClick={() => setAddModalOpen(true)}>
            Add FAQ
          </Button>
        </div>
      </div>

      {statusMessage.text && (
        <div className={`p-4 rounded-xl text-xs flex items-center gap-2 ${
          statusMessage.type === 'success' ? 'bg-emerald-50 text-emerald-800' : 'bg-rose-50 text-rose-800'
        }`}>
          {statusMessage.type === 'success' ? <CheckCircle2 className="w-4 h-4 text-emerald-600" /> : <AlertCircle className="w-4 h-4" />}
          <span>{statusMessage.text}</span>
        </div>
      )}

      {/* Categories Bar */}
      {categories.length > 0 && (
        <div className="bg-white p-4 rounded-xl border border-slate-200/80 shadow-sm flex flex-wrap items-center gap-2">
          <span className="text-xs font-bold text-slate-500 uppercase tracking-wider mr-2">Categories:</span>
          {categories.map((cat, i) => (
            <span key={i} className="text-xs px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700 font-medium border border-slate-200">
              {cat.category_key || cat.key || cat.name || 'General'}
            </span>
          ))}
        </div>
      )}

      {/* FAQs List */}
      <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
        <div className="flex items-center justify-between border-b border-slate-100 pb-4">
          <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">
            Knowledge Base Catalog ({faqs.length})
          </h3>
          <div className="flex items-center gap-2 text-xs">
            <span className="text-slate-500">Audience:</span>
            <select
              value={audienceFilter}
              onChange={(e) => setAudienceFilter(e.target.value)}
              className="border border-slate-200 rounded-lg px-2.5 py-1 text-slate-700"
            >
              <option value="ALL">All Audiences</option>
              <option value="STUDENT">Student FAQs</option>
              <option value="ADMIN">Administrator FAQs</option>
            </select>
          </div>
        </div>

        {loading ? (
          <div className="py-16 flex flex-col items-center justify-center space-y-2">
            <Loader2 className="w-6 h-6 text-brand-600 animate-spin" />
            <p className="text-xs text-slate-400">Loading FAQs...</p>
          </div>
        ) : faqs.length === 0 ? (
          <p className="text-xs text-slate-400 py-10 text-center">No knowledge base FAQs recorded.</p>
        ) : (
          <div className="divide-y divide-slate-100">
            {faqs.map((faq) => {
              const qText = faq.question || faq.translations?.en?.question || 'Troubleshooting FAQ';
              const aText = faq.answer || faq.translations?.en?.answer || 'No answer provided.';
              return (
                <div key={faq.id} className="py-4 first:pt-0 last:pb-0 flex items-start justify-between gap-4">
                  <div className="space-y-1.5 flex-1">
                    <div className="flex items-center gap-2">
                      <Badge variant="blue" size="sm">
                        {faq.category_key || faq.category || 'General'}
                      </Badge>
                      <Badge variant="slate" size="sm">
                        {faq.audience || 'STUDENT'}
                      </Badge>
                      <h4 className="text-sm font-bold text-slate-900">{qText}</h4>
                    </div>
                    <p className="text-xs text-slate-600 leading-relaxed max-w-3xl pl-1">{aText}</p>
                  </div>

                  <button
                    onClick={() => handleDeleteFaq(faq.id)}
                    title="Delete FAQ"
                    className="p-1.5 rounded text-slate-400 hover:text-rose-600 hover:bg-rose-50 shrink-0"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
