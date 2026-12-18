import React, { useEffect, useState } from 'react';
import { HelpCircle, ChevronDown, ChevronUp, Loader2 } from 'lucide-react';
import { publicApi } from '../../services/api/public';
import { useAuth } from '../../context/AuthContext';
import { APP_CONFIG } from '../../services/api/config';

const PUBLIC_FAQS = [
  {
    id: 'f1',
    question: 'How do I take a scheduled assessment?',
    answer:
      'Sign in to the Quizora Android app, open the Assessments tab on the bottom navigation bar, and select an exam under Available Tests when its scheduled start window opens.',
  },
  {
    id: 'f2',
    question: 'Why was my previous session logged out automatically?',
    answer:
      'Quizora enforces a single-device active session policy. Signing in on a new phone or browser automatically invalidates older sessions to protect exam integrity.',
  },
  {
    id: 'f3',
    question: 'What happens if my network disconnects during an exam?',
    answer:
      'Your selected answers are cached and synchronized automatically. If your connection drops, reconnect and reopen the test from Available Tests to resume before the server deadline expires.',
  },
  {
    id: 'f4',
    question: 'When can I view my test scorecard and rankings?',
    answer:
      'Scores are computed immediately on the server, and full answer reviews and rankings become visible in the Android app as soon as your administrator publishes the test results.',
  },
  {
    id: 'f5',
    question: 'How do I set up my 4–6 digit Security PIN?',
    answer:
      'After signing in to the Quizora Android app with your email and password, open Profile & Security settings to set or update your quick-login Security PIN.',
  },
  {
    id: 'f6',
    question: 'My account is verified by OTP, why can I not sign in yet?',
    answer:
      'New student registrations require approval from an institutional administrator. Once approved, you can sign in through the Quizora Android app to access your assigned tests.',
  },
];

export default function FaqPage() {
  const { isAuthenticated, token } = useAuth();
  const [faqs, setFaqs] = useState(PUBLIC_FAQS);
  const [loading, setLoading] = useState(false);
  const [openIndex, setOpenIndex] = useState(0);

  useEffect(() => {
    if (!isAuthenticated || !token) {
      setFaqs(PUBLIC_FAQS);
      setLoading(false);
      return;
    }

    let active = true;
    setLoading(true);
    publicApi
      .getFaqs('', { requiresAuth: true })
      .then((res) => {
        if (!active) return;
        const list = Array.isArray(res?.faqs) && res.faqs.length > 0 ? res.faqs : PUBLIC_FAQS;
        setFaqs(list);
      })
      .catch(() => {
        if (active) setFaqs(PUBLIC_FAQS);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [isAuthenticated, token]);

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-10">
      <div className="text-center space-y-3.5">
        <div className="quizora-eyebrow-badge">
          <HelpCircle className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Help Center</span>
        </div>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          Frequently Asked Questions
        </h1>
        <p className="text-sm sm:text-base text-slate-600 max-w-xl mx-auto leading-relaxed">
          Answers to common questions about student registration, {APP_CONFIG.appName} Android app testing, timers, PIN login, and results.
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
              <div
                key={faq.id || idx}
                className={`bg-white rounded-2xl border overflow-hidden shadow-sm transition-colors ${
                  isOpen ? 'border-brand-200 ring-1 ring-brand-100' : 'border-slate-200/90 hover:border-slate-300'
                }`}
              >
                <button
                  type="button"
                  onClick={() => setOpenIndex(isOpen ? -1 : idx)}
                  aria-expanded={isOpen}
                  className="w-full px-6 py-4 text-left flex items-center justify-between gap-4 hover:bg-slate-50/70 transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500"
                >
                  <span className="text-sm font-bold text-slate-900">{faq.question}</span>
                  {isOpen ? (
                    <ChevronUp className="w-4 h-4 text-brand-600 shrink-0" />
                  ) : (
                    <ChevronDown className="w-4 h-4 text-slate-400 shrink-0" />
                  )}
                </button>
                {isOpen && (
                  <div className="px-6 pb-5 pt-2.5 text-xs sm:text-sm text-slate-600 leading-relaxed border-t border-slate-100 bg-slate-50/40">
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
