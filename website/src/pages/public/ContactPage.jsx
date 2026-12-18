import React, { useState } from 'react';
import { Mail, MessageSquare, CheckCircle2, Send } from 'lucide-react';
import Input from '../../components/common/Input';
import Button from '../../components/common/Button';
import Card from '../../components/common/Card';

export default function ContactPage() {
  const [form, setForm] = useState({ name: '', email: '', subject: '', message: '' });
  const [submitted, setSubmitted] = useState(false);

  const handleSubmit = (e) => {
    e.preventDefault();
    setSubmitted(true);
  };

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-16 space-y-10">
      <div className="text-center space-y-3">
        <span className="text-xs font-bold uppercase tracking-widest text-brand-600">Institutional Support</span>
        <h1 className="text-3xl font-black text-slate-900 tracking-tight">Contact Quizora Administration</h1>
        <p className="text-sm text-slate-600">
          Have questions about onboarding your institution or candidate support? Reach out below.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <Card className="md:col-span-1 space-y-4">
          <div className="flex items-start gap-3">
            <Mail className="w-5 h-5 text-brand-600 shrink-0 mt-0.5" />
            <div>
              <p className="text-xs font-bold text-slate-900">Support Desk</p>
              <p className="text-xs text-slate-500 mt-0.5">Enrolled students can also raise tracked support tickets directly inside the Quizora Android app.</p>
            </div>
          </div>
          <div className="flex items-start gap-3 pt-2 border-t border-slate-100">
            <MessageSquare className="w-5 h-5 text-brand-600 shrink-0 mt-0.5" />
            <div>
              <p className="text-xs font-bold text-slate-900">Response Window</p>
              <p className="text-xs text-slate-500 mt-0.5">Institutional inquiries are reviewed within one academic working day.</p>
            </div>
          </div>
        </Card>

        <Card className="md:col-span-2">
          {submitted ? (
            <div className="text-center py-8 space-y-3">
              <CheckCircle2 className="w-10 h-10 text-emerald-500 mx-auto" />
              <h2 className="text-lg font-bold text-slate-900">Message Recorded</h2>
              <p className="text-xs text-slate-600 max-w-md mx-auto">
                Thank you for contacting Quizora 2.0. Enrolled students should sign in on the Quizora Android app to submit tracked examination tickets.
              </p>
              <Button variant="outline" size="sm" onClick={() => { setSubmitted(false); setForm({ name: '', email: '', subject: '', message: '' }); }}>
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
                <label className="block text-xs font-semibold text-slate-700">Message</label>
                <textarea
                  required
                  rows={4}
                  value={form.message}
                  onChange={(e) => setForm({ ...form, message: e.target.value })}
                  placeholder="Describe your inquiry..."
                  className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
                />
              </div>
              <Button type="submit" variant="primary" icon={Send}>
                Submit Inquiry
              </Button>
            </form>
          )}
        </Card>
      </div>
    </div>
  );
}
