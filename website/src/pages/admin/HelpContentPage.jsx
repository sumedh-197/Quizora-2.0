import React, { useEffect, useState } from 'react';
import { HelpCircle, RefreshCw, Loader2, BookOpen, Layers } from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import EmptyState from '../../components/common/EmptyState';
import { adminApi } from '../../services/api/admin';

export default function HelpContentPage() {
  const [faqs, setFaqs] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([adminApi.getHelpFaqs(), adminApi.getHelpCategories()])
      .then(([faqData, catData]) => {
        setFaqs(faqData?.faqs || (Array.isArray(faqData) ? faqData : []));
        setCategories(catData?.categories || (Array.isArray(catData) ? catData : []));
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900 tracking-tight">Help & Knowledge Base Content</h1>
        <p className="text-xs text-slate-500">
          Curate automated support FAQs and student self-service guides
        </p>
      </div>

      {loading ? (
        <div className="py-20 flex flex-col items-center justify-center space-y-2">
          <Loader2 className="w-8 h-8 text-brand-600 animate-spin" />
          <p className="text-xs text-slate-500">Loading knowledge base articles...</p>
        </div>
      ) : (
        <div className="space-y-6">
          <div className="bg-white rounded-xl border border-slate-200/90 shadow-sm p-6 space-y-4">
            <h3 className="text-sm font-bold text-slate-900 uppercase tracking-wider">
              Published Knowledge Base Articles ({faqs.length})
            </h3>
            {faqs.length === 0 ? (
              <p className="text-xs text-slate-400 py-4 text-center">No articles found.</p>
            ) : (
              <div className="divide-y divide-slate-100 space-y-3">
                {faqs.map((faq, idx) => (
                  <div key={idx} className="pt-3 first:pt-0 space-y-1">
                    <div className="flex items-center gap-2">
                      <Badge variant="blue" size="sm">{faq.category || 'General'}</Badge>
                      <h4 className="text-xs font-bold text-slate-900">{faq.question}</h4>
                    </div>
                    <p className="text-xs text-slate-600 leading-relaxed pl-1">{faq.answer}</p>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
