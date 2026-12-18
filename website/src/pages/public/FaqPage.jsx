import React, { useEffect, useState } from 'react';
import { HelpCircle, ChevronDown, ChevronUp, Loader2 } from 'lucide-react';
import { publicApi } from '../../services/api/public';

const FALLBACK_FAQS = [
  {
    id: 'f1',
    question: 'Why was my previous session logged out automatically?',
    answer: 'Quizora enforces a single-device active session policy. Signing in on a new browser or Android device automatically invalidates older sessions to protect exam integrity.',
  },
  {
    id: 'f2',
    question: 'When can I view my test scorecard after submitting?',
    answer: 'Scores are calculated immediately on the server, and full answer reviews become visible as soon as your institution administrator publishes the test results.',
  },
  {
    id: 'f3',
    question: 'How do I set up my 4–6 digit Security PIN?',
    answer: 'After signing in to the Student Portal, open "My Profile & Security" from the sidebar to set or update your quick-login Security PIN.',
  },
  {
    id: 'f4',
    question: 'My account is verified by OTP, why can I not sign in yet?',
    answer: 'New student registrations require approval from an institutional administrator. Once approved, you will receive access to your assigned class tests.',
  },
];

export default function FaqPage() {
  const [faqs, setFaqs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [openIndex, setOpenIndex] = useState(0);

  useEffect(() => {
    let active = true;
    publicApi
      .getFaqs()
      .then((res) => {
        if (!active) return;
        const list = Array.isArray(res?.faqs) && res.faqs.length > 0 ? res.faqs : FALLBACK_FAQS;
        setFaqs(list);
      })
      .catch(() => {
        if (active) setFaqs(FALLBACK_FAQS);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-16 space-y-10">
      <div className="text-center space-y-3">
        <div className="w-12 h-12 rounded-2xl bg-brand-50 text-brand-600 flex items-center justify-center mx-auto">
          <HelpCircle className="w-6 h-6" />
        </div>
        <h1 className="text-3xl font-black text-slate-900 tracking-tight">Frequently Asked Questions</h1>
        <p className="text-sm text-slate-600">
          Answers to common questions about candidate access, testing timers, PIN login, and results.
        </p>
      </div>

      {loading ? (
        <div className="flex justify-center py-12">
          <Loader2 className="w-6 h-6 animate-spin text-brand-600" />
        </div>
      ) : (
        <div className="space-y-3">
          {faqs.map((faq, idx) => {
            const isOpen = openIndex === idx;
            return (
              <div key={faq.id || idx} className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-sm">
                <button
                  type="button"
                  onClick={() => setOpenIndex(isOpen ? -1 : idx)}
                  className="w-full px-6 py-4 text-left flex items-center justify-between gap-4 hover:bg-slate-50 transition-colors"
                >
                  <span className="text-sm font-bold text-slate-900">{faq.question}</span>
                  {isOpen ? (
                    <ChevronUp className="w-4 h-4 text-slate-400 shrink-0" />
                  ) : (
                    <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
                  )}
                </button>
                {isOpen && (
                  <div className="px-6 pb-5 pt-1 text-xs text-slate-600 leading-relaxed border-t border-slate-100">
                    {faq.answer}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
