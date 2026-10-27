import React, { useEffect, useState } from 'react';
import { ChevronDown, ChevronUp, HelpCircle, Search, MessageSquare } from 'lucide-react';
import { publicApi } from '../../services/api/public';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import { Link } from 'react-router-dom';

const DEFAULT_FAQS = [
  {
    category: 'Security & Single-Device',
    question: 'Can I take a test from multiple devices simultaneously?',
    answer: 'No. Quizora 2.0 strictly enforces a single-device session policy. Logging into an account on a second device or browser automatically invalidates the existing token and revokes earlier sessions.',
  },
  {
    category: 'Assessments',
    question: 'What happens if my internet connection drops during an exam?',
    answer: 'Quizora auto-saves your selected answer to the server as soon as you select an option. When connection restores, your progress remains intact. However, the server-side countdown timer continues to run.',
  },
  {
    category: 'Assessments',
    question: 'Why are my test results showing as "Under Review" or unreleased?',
    answer: 'If the instructor configured the assessment in "MANUAL" result mode, scores and correct answers are withheld until faculty review and publish grades for the entire cohort.',
  },
  {
    category: 'Account & Enrollment',
    question: 'Why does my student account say "PENDING APPROVAL"?',
    answer: 'For security and institutional compliance, newly registered students must be reviewed and approved by an authorized administrator before access to classroom tests is granted.',
  },
  {
    category: 'Mobile App',
    question: 'Is the mobile app identical to the web version?',
    answer: 'Yes! The native Android app interfaces directly with the same backend database and REST APIs. You can take tests, review results, and open support tickets seamlessly on either client.',
  },
  {
    category: 'Support & Helpdesk',
    question: 'How do I upload screenshot evidence with my support ticket?',
    answer: 'When creating or replying to a support ticket, click "Attach Screenshots" to upload up to 3 image files (JPG, PNG, WEBP). Screenshots are stored in secure storage and accessible only to authorized staff.',
  },
];

export default function FaqPage() {
  const [faqs, setFaqs] = useState(DEFAULT_FAQS);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [openIndex, setOpenIndex] = useState(null);
  const [selectedCategory, setSelectedCategory] = useState('ALL');

  useEffect(() => {
    publicApi.getFaqs()
      .then((data) => {
        const liveList = data?.faqs || (Array.isArray(data) ? data : null);
        if (liveList && liveList.length > 0) {
          setFaqs(liveList);
        }
      })
      .catch(() => {
        // Fallback to default FAQs
      })
      .finally(() => {
        setLoading(false);
      });
  }, []);

  const categories = ['ALL', ...Array.from(new Set(faqs.map((f) => f.category || 'General')))];

  const filteredFaqs = faqs.filter((faq) => {
    const matchesCategory = selectedCategory === 'ALL' || (faq.category || 'General') === selectedCategory;
    const matchesSearch =
      faq.question.toLowerCase().includes(search.toLowerCase()) ||
      faq.answer.toLowerCase().includes(search.toLowerCase());
    return matchesCategory && matchesSearch;
  });

  const toggleAccordion = (index) => {
    setOpenIndex(openIndex === index ? null : index);
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-12">
      {/* Header */}
      <div className="text-center space-y-4 max-w-2xl mx-auto">
        <Badge variant="blue">Knowledge Base</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          Frequently Asked Questions
        </h1>
        <p className="text-slate-600 text-sm leading-relaxed">
          Quick answers to common questions about examinations, account security, scoring policies, and the Android mobile client.
        </p>

        {/* Search Bar */}
        <div className="relative max-w-md mx-auto pt-2">
          <Search className="w-5 h-5 absolute left-3.5 top-5 text-slate-400" />
          <input
            type="text"
            placeholder="Search questions or keywords..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="w-full pl-11 pr-4 py-3 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-brand-500 shadow-sm"
          />
        </div>
      </div>

      {/* Categories Filter */}
      <div className="flex flex-wrap items-center justify-center gap-2">
        {categories.map((cat) => (
          <button
            key={cat}
            onClick={() => setSelectedCategory(cat)}
            className={`px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors ${
              selectedCategory === cat
                ? 'bg-brand-600 text-white shadow-sm'
                : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-100'
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* FAQs List */}
      <div className="space-y-3">
        {filteredFaqs.length === 0 ? (
          <div className="text-center py-12 bg-white rounded-xl border border-slate-200 text-slate-500 text-sm">
            No questions found matching your search. Try different keywords or contact support.
          </div>
        ) : (
          filteredFaqs.map((faq, idx) => {
            const isOpen = openIndex === idx;
            return (
              <div
                key={idx}
                className="bg-white rounded-xl border border-slate-200/90 overflow-hidden transition-all shadow-sm"
              >
                <button
                  type="button"
                  onClick={() => toggleAccordion(idx)}
                  className="w-full text-left px-6 py-4 flex items-center justify-between gap-4 hover:bg-slate-50/70 transition-colors"
                >
                  <span className="text-sm font-bold text-slate-900">{faq.question}</span>
                  <span className="text-slate-400 shrink-0">
                    {isOpen ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
                  </span>
                </button>
                {isOpen && (
                  <div className="px-6 pb-5 pt-1 text-xs text-slate-600 leading-relaxed border-t border-slate-100 bg-slate-50/30">
                    <p>{faq.answer}</p>
                    {faq.category && (
                      <div className="mt-3">
                        <span className="text-[10px] font-semibold text-slate-400 uppercase tracking-wider">
                          Category: {faq.category}
                        </span>
                      </div>
                    )}
                  </div>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Still need help CTA */}
      <div className="bg-slate-100 rounded-2xl p-6 sm:p-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-center sm:text-left">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 rounded-xl bg-brand-100 text-brand-700 flex items-center justify-center shrink-0">
            <MessageSquare className="w-6 h-6" />
          </div>
          <div>
            <h4 className="text-sm font-bold text-slate-900">Still have questions?</h4>
            <p className="text-xs text-slate-500">Our academic support team is ready to assist you.</p>
          </div>
        </div>
        <div className="flex gap-3">
          <Link to="/contact">
            <Button size="sm" variant="primary">
              Contact Support
            </Button>
          </Link>
          <Link to="/login/student">
            <Button size="sm" variant="outline">
              Open Support Ticket
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
