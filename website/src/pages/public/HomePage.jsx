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
import HeroDeviceShowcase from '../../components/public/HeroDeviceShowcase';
import { APP_CONFIG } from '../../services/api/config';

const HERO_FEATURES = [
  {
    icon: ShieldCheck,
    label: 'Single-Device Security',
    detail: 'Verified device session lock',
  },
  {
    icon: Clock,
    label: 'Timed Assessments',
    detail: 'Server timer & autosave',
  },
  {
    icon: CheckCircle2,
    label: 'Automated Grading',
    detail: 'Controlled score release',
  },
];

const HIGHLIGHTS = [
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

export default function HomePage() {
  return (
    <div className="space-y-12 sm:space-y-14 pb-14 overflow-x-clip">
      {/* Light White & Soft Blue Gradient Hero Section */}
      <section className="relative overflow-hidden bg-gradient-to-br from-white via-[#F3F8FF] to-[#E5EEFD] border-b border-slate-200/80 py-7 sm:py-9 lg:py-10">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_84%_22%,rgba(186,230,253,0.45),transparent_48%),radial-gradient(circle_at_30%_88%,rgba(199,210,254,0.32),transparent_45%)]"
        />

        <div className="max-w-[1320px] mx-auto px-4 sm:px-6 lg:px-8 relative z-10">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-6 xl:gap-8 items-center">
            {/* Left Column */}
            <div className="lg:col-span-6 space-y-4 sm:space-y-5 animate-hero-enter">
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/95 border border-brand-200/90 shadow-sm text-brand-700 text-xs font-bold tracking-wide uppercase">
                <ShieldCheck className="w-3.5 h-3.5 text-brand-600 shrink-0" />
                <span>{APP_CONFIG.appName} · Institutional Assessment Platform</span>
              </div>

              <h1 className="text-3xl sm:text-4xl lg:text-[2.45rem] xl:text-[2.75rem] font-extrabold tracking-tight text-slate-900 leading-[1.12] text-balance">
                High-Integrity Online Testing for{' '}
                <span className="text-transparent bg-clip-text bg-gradient-to-r from-brand-600 to-sky-600">
                  Modern Institutions
                </span>
              </h1>

              <p className="text-sm sm:text-base text-slate-600 max-w-lg leading-relaxed">
                Conduct timed MCQ assessments with single-device session security, automated server-side evaluation, faculty result controls, and a dedicated Android app for students.
              </p>

              {/* Key Feature Highlights */}
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-1">
                {HERO_FEATURES.map((feat) => {
                  const Icon = feat.icon;
                  return (
                    <div key={feat.label} className="flex items-start gap-2.5">
                      <div className="w-8 h-8 rounded-lg bg-white border border-brand-100 shadow-sm text-brand-600 flex items-center justify-center shrink-0 mt-0.5">
                        <Icon className="w-4 h-4" />
                      </div>
                      <div className="min-w-0">
                        <p className="text-xs font-bold text-slate-900 leading-tight">{feat.label}</p>
                        <p className="text-[11px] text-slate-500 leading-snug mt-0.5">{feat.detail}</p>
                      </div>
                    </div>
                  );
                })}
              </div>

              {/* Single-Row Horizontal Actions on Desktop */}
              <div className="flex flex-col sm:flex-row sm:flex-wrap lg:flex-nowrap items-stretch sm:items-center gap-2.5 pt-1">
                <Link to="/register" className="shrink-0">
                  <Button
                    variant="primary"
                    size="md"
                    icon={GraduationCap}
                    className="w-full sm:w-auto h-11 px-3.5 xl:px-4 text-[13px] xl:text-sm whitespace-nowrap shadow-md shadow-brand-600/20"
                  >
                    Student Registration
                  </Button>
                </Link>
                <Link to="/app" className="shrink-0">
                  <Button
                    variant="outline"
                    size="md"
                    icon={Smartphone}
                    className="w-full sm:w-auto h-11 px-3.5 xl:px-4 text-[13px] xl:text-sm whitespace-nowrap bg-white text-slate-800 border-slate-300 hover:border-brand-300 hover:text-brand-700 hover:bg-brand-50/40 shadow-sm"
                  >
                    Download Android App
                  </Button>
                </Link>
                <Link to="/login/admin" className="shrink-0">
                  <Button
                    variant="ghost"
                    size="md"
                    icon={Lock}
                    className="w-full sm:w-auto h-11 px-3 xl:px-3.5 text-[13px] xl:text-sm whitespace-nowrap text-slate-700 border border-slate-200/90 bg-white/90 hover:bg-white hover:border-brand-300 hover:text-brand-700 shadow-sm"
                  >
                    Admin Sign In
                  </Button>
                </Link>
              </div>
            </div>

            {/* Right Column: Sharp Multi-Device Showcase */}
            <div className="lg:col-span-6">
              <HeroDeviceShowcase />
            </div>
          </div>
        </div>
      </section>

      {/* Core Capabilities */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 section-defer">
        <div className="text-center max-w-2xl mx-auto space-y-3 mb-8">
          <div className="quizora-eyebrow-badge">
            <Sparkles className="w-3.5 h-3.5 text-brand-600 shrink-0" />
            <span>Platform Capabilities</span>
          </div>
          <h2 className="text-2xl sm:text-3xl font-extrabold text-slate-900 tracking-tight text-balance">
            Engineered for Academic Rigor
          </h2>
          <p className="text-sm text-slate-600">
            Every quiz attempt, approval queue, and result scorecard runs through an authoritative backend pipeline.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {HIGHLIGHTS.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.title}
                className="bg-white rounded-2xl border border-slate-200/90 p-5 sm:p-6 shadow-sm hover:shadow-md hover:border-brand-200 hover:-translate-y-0.5 transition-all duration-200 space-y-3"
              >
                <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900 leading-snug">{item.title}</h3>
                <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">{item.description}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Student & Administrator Workflows */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 section-defer">
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-stretch">
          <div className="bg-white rounded-2xl border border-slate-200/90 p-6 sm:p-7 shadow-sm hover:shadow-md hover:border-brand-200/80 transition-all duration-200 flex flex-col justify-between gap-5">
            <div className="space-y-3">
              <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-brand-50 border border-brand-200/80 text-brand-700 text-xs font-bold uppercase tracking-wider">
                <GraduationCap className="w-3.5 h-3.5" />
                <span>For Students</span>
              </div>
              <h3 className="text-xl sm:text-2xl font-extrabold text-slate-900 tracking-tight">
                Register Online, Test on Android
              </h3>
              <p className="text-sm text-slate-600 leading-relaxed">
                Complete student registration and OTP verification on the website, then download the official {APP_CONFIG.appName} Android app to sign in, attempt exams, and view published results.
              </p>
            </div>
            <div className="flex flex-wrap items-center gap-3">
              <Link to="/register">
                <Button variant="primary" size="md" icon={ArrowRight} iconPosition="right" className="whitespace-nowrap">
                  Register as Student
                </Button>
              </Link>
              <Link to="/app">
                <Button variant="outline" size="md" icon={Smartphone} className="whitespace-nowrap">
                  Download Android APK
                </Button>
              </Link>
            </div>
          </div>

          <div className="bg-gradient-to-br from-slate-50 to-indigo-50/60 rounded-2xl border border-slate-200/90 p-6 sm:p-7 shadow-sm hover:shadow-md hover:border-indigo-200 transition-all duration-200 flex flex-col justify-between gap-5">
            <div className="space-y-3">
              <div className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white border border-slate-200 text-slate-700 text-xs font-bold uppercase tracking-wider shadow-sm">
                <Lock className="w-3.5 h-3.5 text-indigo-600" />
                <span>For Administrators</span>
              </div>
              <h3 className="text-xl sm:text-2xl font-extrabold text-slate-900 tracking-tight">
                Centralized Web Administration
              </h3>
              <p className="text-sm text-slate-600 leading-relaxed">
                Approve newly registered candidates, organize classes and student groups, schedule timed exams, publish scorecards, and resolve helpdesk tickets from one console.
              </p>
            </div>
            <div className="flex flex-wrap items-center gap-3">
              <Link to="/login/admin">
                <Button variant="secondary" size="md" icon={Lock} className="whitespace-nowrap">
                  Admin Sign In
                </Button>
              </Link>
              <Link to="/how-it-works">
                <Button variant="outline" size="md" className="whitespace-nowrap bg-white">
                  How It Works
                </Button>
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* CTA Banner */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 section-defer">
        <div className="bg-gradient-to-r from-brand-700 to-indigo-700 rounded-2xl p-7 sm:p-10 text-white flex flex-col lg:flex-row items-center justify-between gap-6 shadow-lg">
          <div className="space-y-1.5 text-center lg:text-left">
            <h2 className="text-xl sm:text-2xl font-extrabold tracking-tight">
              Ready to get started with {APP_CONFIG.appName}?
            </h2>
            <p className="text-sm text-indigo-100 max-w-xl">
              Register your student account, download the {APP_CONFIG.appName} Android app to take exams, or sign in to the Admin Console.
            </p>
          </div>
          <div className="flex flex-wrap items-center justify-center gap-3 shrink-0">
            <Link to="/register">
              <Button variant="outline" className="bg-white/10 border-white/25 text-white hover:bg-white/20 whitespace-nowrap">
                Student Registration
              </Button>
            </Link>
            <Link to="/app">
              <Button className="bg-white text-brand-700 hover:bg-slate-100 whitespace-nowrap">
                Download Android App
              </Button>
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
