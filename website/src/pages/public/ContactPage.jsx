import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Mail,
  MessageSquare,
  CheckCircle2,
  Send,
  HelpCircle,
  Smartphone,
  Database,
  ArrowRight,
} from 'lucide-react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';
import { APP_CONFIG } from '../../services/api/config';

export default function ContactPage() {
  const [form, setForm] = useState({ name: '', email: '', subject: '', message: '' });
  const [submitted, setSubmitted] = useState(false);

  const handleSubmit = (e) => {
    e.preventDefault();
    setSubmitted(true);
  };

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-10 sm:py-14 space-y-8">
      <div className="text-center max-w-2xl mx-auto space-y-3">
        <div className="quizora-eyebrow-badge">
          <Mail className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Institutional Support</span>
        </div>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          Contact {APP_CONFIG.appName} Administration
        </h1>
        <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
          Have questions about onboarding your institution or candidate support? Reach out below.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
        {/* Balanced Support Info Column */}
        <Card className="lg:col-span-5 flex flex-col" bodyClassName="p-6 flex-1 flex flex-col justify-between gap-6">
          <div className="space-y-5">
            <div className="flex items-start gap-3.5">
              <div className="w-10 h-10 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center shrink-0">
                <Mail className="w-5 h-5" />
              </div>
              <div className="space-y-1">
                <h2 className="text-sm font-bold text-slate-900">Support Desk</h2>
                <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                  Enrolled students can also raise tracked support tickets directly inside the {APP_CONFIG.appName} Android app.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-3.5 pt-4 border-t border-slate-100">
              <div className="w-10 h-10 rounded-xl bg-indigo-50 border border-indigo-100 text-indigo-600 flex items-center justify-center shrink-0">
                <MessageSquare className="w-5 h-5" />
              </div>
              <div className="space-y-1">
                <h2 className="text-sm font-bold text-slate-900">Response Window</h2>
                <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                  Institutional onboarding and administrative inquiries are reviewed within one academic working day.
                </p>
              </div>
            </div>
          </div>

          <div className="pt-4 border-t border-slate-100 space-y-2.5">
            <p className="text-[11px] font-bold uppercase tracking-wider text-slate-400">
              Quick Self-Service Resources
            </p>
            <div className="space-y-2">
              <Link
                to="/faq"
                className="flex items-center justify-between px-3.5 py-2.5 rounded-xl bg-slate-50 hover:bg-brand-50/70 border border-slate-200/80 hover:border-brand-200 text-xs font-semibold text-slate-700 hover:text-brand-700 transition-colors"
              >
                <span className="flex items-center gap-2">
                  <HelpCircle className="w-4 h-4 text-brand-600" />
                  Browse Frequently Asked Questions
                </span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
              <Link
                to="/app"
                className="flex items-center justify-between px-3.5 py-2.5 rounded-xl bg-slate-50 hover:bg-brand-50/70 border border-slate-200/80 hover:border-brand-200 text-xs font-semibold text-slate-700 hover:text-brand-700 transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Smartphone className="w-4 h-4 text-brand-600" />
                  Download Android Client
                </span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
              <Link
                to="/about-database"
                className="flex items-center justify-between px-3.5 py-2.5 rounded-xl bg-slate-50 hover:bg-brand-50/70 border border-slate-200/80 hover:border-brand-200 text-xs font-semibold text-slate-700 hover:text-brand-700 transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Database className="w-4 h-4 text-brand-600" />
                  Database Architecture Docs
                </span>
                <ArrowRight className="w-3.5 h-3.5" />
              </Link>
            </div>
          </div>
        </Card>

        {/* Balanced Inquiry Form Column */}
        <Card className="lg:col-span-7 flex flex-col" bodyClassName="p-6 sm:p-7 flex-1 flex flex-col justify-center">
          {submitted ? (
            <div className="text-center py-8 space-y-4">
              <div className="w-14 h-14 rounded-2xl bg-emerald-50 border border-emerald-200 text-emerald-600 flex items-center justify-center mx-auto">
                <CheckCircle2 className="w-8 h-8" />
              </div>
              <div className="space-y-1.5">
                <h2 className="text-lg font-bold text-slate-900">Message Recorded</h2>
                <p className="text-xs sm:text-sm text-slate-600 max-w-md mx-auto leading-relaxed">
                  Thank you for contacting {APP_CONFIG.appName}. Enrolled students should sign in on the {APP_CONFIG.appName} Android app to submit tracked examination tickets.
                </p>
              </div>
              <Button
                variant="outline"
                size="sm"
                onClick={() => {
                  setSubmitted(false);
                  setForm({ name: '', email: '', subject: '', message: '' });
                }}
              >
                Send Another Inquiry
              </Button>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Full Name"
                  required
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  placeholder="Dr. Ananya Sharma"
                />
                <Input
                  label="Email Address"
                  type="email"
                  required
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                  placeholder="name@institution.edu"
                />
              </div>

              <Input
                label="Subject"
                required
                value={form.subject}
                onChange={(e) => setForm({ ...form, subject: e.target.value })}
                placeholder="Institution onboarding or account assistance"
              />

              <div className="space-y-1.5">
                <label htmlFor="contact-message" className="block text-xs font-semibold text-slate-700">
                  Message <span className="text-rose-500">*</span>
                </label>
                <textarea
                  id="contact-message"
                  required
                  rows={4}
                  value={form.message}
                  onChange={(e) => setForm({ ...form, message: e.target.value })}
                  placeholder="Describe your inquiry..."
                  className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-slate-900 placeholder:text-slate-400 transition-colors hover:border-slate-300 focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500 resize-y"
                />
              </div>

              <div className="pt-1 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
                <p className="text-[11px] text-slate-500">
                  For exam-day issues, candidates can attach screenshots in the Android app Helpdesk.
                </p>
                <Button type="submit" variant="primary" icon={Send} className="w-full sm:w-auto shrink-0">
                  Submit Inquiry
                </Button>
              </div>
            </form>
          )}
        </Card>
      </div>
    </div>
  );
}
