import React, { useState } from 'react';
import { Mail, Phone, MapPin, Send, CheckCircle2, AlertCircle } from 'lucide-react';
import Button from '../../components/common/Button';
import Input from '../../components/common/Input';
import Badge from '../../components/common/Badge';

export default function ContactPage() {
  const [form, setForm] = useState({
    name: '',
    email: '',
    institution: '',
    role: 'EDUCATOR',
    subject: '',
    message: '',
  });
  const [submitted, setSubmitted] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSubmit = (e) => {
    e.preventDefault();
    setLoading(true);
    // Simulate contact form dispatch
    setTimeout(() => {
      setLoading(false);
      setSubmitted(true);
    }, 800);
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-12">
      <div className="text-center space-y-3 max-w-2xl mx-auto">
        <Badge variant="blue">Get in Touch</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          Institutional Support & Inquiries
        </h1>
        <p className="text-slate-600 text-sm">
          Have questions about institutional onboarding, deployment on dedicated infrastructure, or technical requirements?
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Contact Info Card */}
        <div className="bg-navy-950 text-white rounded-2xl p-8 space-y-8 flex flex-col justify-between">
          <div className="space-y-6">
            <h3 className="text-xl font-bold">Contact Channels</h3>
            <p className="text-xs text-slate-400 leading-relaxed">
              Our academic operations desk is available Monday through Friday to support educators and institutional system administrators.
            </p>

            <div className="space-y-4 text-sm">
              <div className="flex items-start gap-3">
                <Mail className="w-5 h-5 text-indigo-400 shrink-0 mt-0.5" />
                <div>
                  <p className="text-xs text-slate-400">Institutional Email</p>
                  <p className="font-semibold text-slate-200">academic-desk@quizora.edu</p>
                </div>
              </div>

              <div className="flex items-start gap-3">
                <Phone className="w-5 h-5 text-indigo-400 shrink-0 mt-0.5" />
                <div>
                  <p className="text-xs text-slate-400">Direct Support Line</p>
                  <p className="font-semibold text-slate-200">+1 (800) 555-QUIZ</p>
                </div>
              </div>

              <div className="flex items-start gap-3">
                <MapPin className="w-5 h-5 text-indigo-400 shrink-0 mt-0.5" />
                <div>
                  <p className="text-xs text-slate-400">Operations Base</p>
                  <p className="font-semibold text-slate-200">Department of Computer Science & Academic Evaluation</p>
                </div>
              </div>
            </div>
          </div>

          <div className="p-4 bg-slate-900 rounded-xl border border-slate-800 text-xs text-slate-400">
            <p className="font-semibold text-slate-200 mb-1">Are you an enrolled student?</p>
            <p>
              Please use the in-app Helpdesk Ticket system inside the Student Portal for immediate ticket tracking with screenshot uploads.
            </p>
          </div>
        </div>

        {/* Contact Form */}
        <div className="lg:col-span-2 bg-white rounded-2xl p-8 border border-slate-200 shadow-sm">
          {submitted ? (
            <div className="text-center py-12 space-y-4">
              <div className="w-14 h-14 bg-emerald-100 text-emerald-600 rounded-full flex items-center justify-center mx-auto">
                <CheckCircle2 className="w-8 h-8" />
              </div>
              <h3 className="text-2xl font-bold text-slate-900">Message Received</h3>
              <p className="text-sm text-slate-600 max-w-md mx-auto">
                Thank you for reaching out. An institutional coordinator will review your inquiry and respond within 1 business day.
              </p>
              <Button
                variant="outline"
                size="sm"
                onClick={() => {
                  setSubmitted(false);
                  setForm({ name: '', email: '', institution: '', role: 'EDUCATOR', subject: '', message: '' });
                }}
              >
                Send Another Message
              </Button>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-5">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Your Full Name"
                  required
                  placeholder="Prof. Jane Doe"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                />
                <Input
                  label="Institutional Email"
                  required
                  type="email"
                  placeholder="jane.doe@university.edu"
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <Input
                  label="Institution / University"
                  required
                  placeholder="State University"
                  value={form.institution}
                  onChange={(e) => setForm({ ...form, institution: e.target.value })}
                />
                <div>
                  <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                    Your Role
                  </label>
                  <select
                    value={form.role}
                    onChange={(e) => setForm({ ...form, role: e.target.value })}
                    className="block w-full rounded-lg border border-slate-300 text-sm px-3.5 py-2.5 bg-white text-slate-900 focus:outline-none focus:ring-2 focus:ring-brand-500"
                  >
                    <option value="EDUCATOR">Faculty / Instructor</option>
                    <option value="ADMIN">Institutional Administrator</option>
                    <option value="STUDENT">Student</option>
                    <option value="OTHER">Other Partner</option>
                  </select>
                </div>
              </div>

              <Input
                label="Subject"
                required
                placeholder="Inquiry regarding deployment or examination scheduling"
                value={form.subject}
                onChange={(e) => setForm({ ...form, subject: e.target.value })}
              />

              <div>
                <label className="block text-xs font-semibold text-slate-700 uppercase tracking-wider mb-1.5">
                  Message Details <span className="text-rose-500">*</span>
                </label>
                <textarea
                  rows={4}
                  required
                  placeholder="Provide context regarding your department or technical questions..."
                  value={form.message}
                  onChange={(e) => setForm({ ...form, message: e.target.value })}
                  className="block w-full rounded-lg border border-slate-300 text-sm px-3.5 py-2.5 focus:outline-none focus:ring-2 focus:ring-brand-500"
                />
              </div>

              <Button
                type="submit"
                variant="primary"
                size="md"
                loading={loading}
                icon={Send}
                className="w-full sm:w-auto"
              >
                Submit Inquiry
              </Button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
