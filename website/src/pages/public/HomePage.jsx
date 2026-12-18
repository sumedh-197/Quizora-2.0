import React from 'react';
import { Link } from 'react-router-dom';
import {
  ShieldCheck,
  Clock,
  BarChart3,
  Smartphone,
  ArrowRight,
  CheckCircle2,
  Lock,
  Layers,
  GraduationCap,
  Sparkles,
} from 'lucide-react';
import Button from '../../components/common/Button';

export default function HomePage() {
  const highlights = [
    {
      icon: ShieldCheck,
      title: 'Single-Device Enforcement',
      description: 'Active sessions lock to a verified device signature, automatically revoking duplicate logins in real time.',
    },
    {
      icon: Clock,
      title: 'Server-Authoritative Timer',
      description: 'Exam deadlines are computed and enforced server-side with automatic draft answer synchronization.',
    },
    {
      icon: BarChart3,
      title: 'Instant Scorecards & Control',
      description: 'Faculty control when evaluated results are released, with question-by-question accuracy breakdowns.',
    },
    {
      icon: Layers,
      title: 'Classes, Groups & Promotions',
      description: 'Organize candidates by academic cohorts, custom batches, and audited year-over-year promotions.',
    },
  ];

  return (
    <div className="space-y-20 pb-20">
      {/* Hero Section */}
      <section className="relative overflow-hidden bg-navy-950 text-white pt-16 pb-24">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(79,70,229,0.28),transparent_50%)]" />
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            <div className="lg:col-span-7 space-y-6">
              <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-brand-950/80 border border-brand-700/60 text-brand-300 text-xs font-semibold">
                <Sparkles className="w-3.5 h-3.5 text-brand-400" />
                Quizora 2.0 Institutional Assessment Platform
              </div>
              <h1 className="text-4xl sm:text-5xl lg:text-6xl font-black tracking-tight leading-[1.1]">
                High-Integrity Online Testing for{' '}
                <span className="text-transparent bg-clip-text bg-gradient-to-r from-brand-400 to-indigo-300">
                  Modern Institutions
                </span>
              </h1>
              <p className="text-base sm:text-lg text-slate-300 max-w-2xl leading-relaxed">
                Conduct timed MCQ assessments with single-device session security, automated evaluation, faculty result-release controls, and a synchronized Android companion app.
              </p>
              <div className="flex flex-wrap items-center gap-3 pt-2">
                <Link to="/register">
                  <Button variant="primary" size="lg" icon={GraduationCap}>
                    Student Registration
                  </Button>
                </Link>
                <Link to="/login/admin">
                  <Button variant="outline" size="lg" icon={Lock} className="bg-slate-900/70 text-white border-slate-700 hover:bg-slate-800">
                    Admin Console
                  </Button>
                </Link>
                <Link to="/app">
                  <Button variant="ghost" size="lg" icon={Smartphone} className="text-slate-300 hover:text-white hover:bg-slate-800">
                    Get Android App
                  </Button>
                </Link>
              </div>
              <div className="flex flex-wrap items-center gap-6 pt-4 text-xs text-slate-400">
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-400" /> Server-Side Grading
                </span>
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-400" /> 4-6 Digit Security PIN
                </span>
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="w-4 h-4 text-emerald-400" /> Built-In Helpdesk
                </span>
              </div>
            </div>

            <div className="lg:col-span-5">
              <div className="bg-slate-900/90 border border-slate-800 rounded-3xl p-6 shadow-2xl space-y-5">
                <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                  <div>
                    <p className="text-xs font-bold uppercase tracking-wider text-brand-400">Live Architecture</p>
                    <h3 className="text-lg font-bold text-white mt-0.5">Unified Web & Android Engine</h3>
                  </div>
                  <span className="px-2.5 py-1 rounded-full text-[11px] font-bold bg-emerald-500/10 text-emerald-400 border border-emerald-500/30">
                    v2.0 Active
                  </span>
                </div>
                <div className="space-y-3 text-sm">
                  <div className="p-3.5 rounded-2xl bg-slate-800/60 border border-slate-700/60 flex items-center justify-between">
                    <span className="text-slate-300">Candidate Authentication</span>
                    <span className="text-xs font-semibold text-brand-300">Password + OTP + PIN</span>
                  </div>
                  <div className="p-3.5 rounded-2xl bg-slate-800/60 border border-slate-700/60 flex items-center justify-between">
                    <span className="text-slate-300">Question Formats</span>
                    <span className="text-xs font-semibold text-indigo-300">Single / Multi / True-False</span>
                  </div>
                  <div className="p-3.5 rounded-2xl bg-slate-800/60 border border-slate-700/60 flex items-center justify-between">
                    <span className="text-slate-300">Admin Workflows</span>
                    <span className="text-xs font-semibold text-emerald-300">Approvals, Cohorts, Triage</span>
                  </div>
                </div>
                <Link to="/register" className="block">
                  <Button variant="primary" className="w-full" icon={ArrowRight} iconPosition="right">
                    Register as a Student
                  </Button>
                </Link>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Core Capabilities */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="text-center max-w-2xl mx-auto space-y-3 mb-12">
          <p className="text-xs font-bold uppercase tracking-widest text-brand-600">Platform Capabilities</p>
          <h2 className="text-3xl font-extrabold text-slate-900 tracking-tight">
            Engineered for Academic Rigor
          </h2>
          <p className="text-sm text-slate-600">
            Every quiz attempt, approval queue, and result scorecard runs through an authoritative backend pipeline.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          {highlights.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.title}
                className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm hover:shadow-md transition-shadow space-y-3"
              >
                <div className="w-11 h-11 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900">{item.title}</h3>
                <p className="text-xs text-slate-600 leading-relaxed">{item.description}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* CTA Banner */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="bg-gradient-to-r from-brand-700 to-indigo-700 rounded-3xl p-8 sm:p-12 text-white flex flex-col lg:flex-row items-center justify-between gap-8 shadow-xl">
          <div className="space-y-2 text-center lg:text-left">
            <h2 className="text-2xl sm:text-3xl font-extrabold">Ready to get started with Quizora 2.0?</h2>
            <p className="text-sm text-indigo-100 max-w-xl">
              Register your student account, download the Quizora Android app to take exams, or sign in to the Admin Console.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-3 shrink-0">
            <Link to="/register">
              <Button variant="outline" className="bg-white/10 border-white/20 text-white hover:bg-white/20">
                Register as Student
              </Button>
            </Link>
            <Link to="/app">
              <Button className="bg-white text-brand-700 hover:bg-slate-100">
                Download Android App
              </Button>
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
