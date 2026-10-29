import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  GraduationCap,
  ShieldCheck,
  Zap,
  Smartphone,
  CheckCircle2,
  Lock,
  ArrowRight,
  BarChart3,
  HelpCircle,
  Users,
  FileCheck,
  Sparkles,
  Download
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { publicApi } from '../../services/api/public';

export default function HomePage() {
  const [appVersion, setAppVersion] = useState(null);

  useEffect(() => {
    publicApi.getAppVersion('android')
      .then((data) => setAppVersion(data?.version || data))
      .catch(() => {});
  }, []);

  const features = [
    {
      icon: ShieldCheck,
      title: 'Anti-Cheat & Single Device Session',
      desc: 'Active session tokens hashed with SHA-256 enforce strict single-device login. Any second login immediately revokes previous access.',
      color: 'text-indigo-600 bg-indigo-50',
    },
    {
      icon: Zap,
      title: 'Instant & Manual Scoring Modes',
      desc: 'Instant evaluation for self-paced quizzes, or delayed manual release for high-stakes class examinations with withheld answer keys.',
      color: 'text-amber-600 bg-amber-50',
    },
    {
      icon: Smartphone,
      title: 'Synchronized Android & Web Client',
      desc: 'Real-time parity between the native Android Java/XML application and the responsive Web Portal through unified REST APIs.',
      color: 'text-emerald-600 bg-emerald-50',
    },
    {
      icon: Users,
      title: 'Academic Hierarchy & Batch Control',
      desc: 'Full support for Classes, Batches, Student Groups, and one-click bulk promotions between academic years with audit trails.',
      color: 'text-blue-600 bg-blue-50',
    },
    {
      icon: HelpCircle,
      title: 'Integrated Helpdesk & Ticket Inbox',
      desc: 'Students can open priority support tickets with multi-image screenshots, and administrators resolve them directly from the web console.',
      color: 'text-purple-600 bg-purple-50',
    },
    {
      icon: BarChart3,
      title: 'Comprehensive Analytics & Logs',
      desc: 'Track student completion rates, average scores, and audit security events without manual data collation.',
      color: 'text-rose-600 bg-rose-50',
    },
  ];

  return (
    <div className="space-y-20 lg:space-y-28 pb-16">
      {/* Hero Section */}
      <section className="relative overflow-hidden pt-12 lg:pt-20">
        {/* Decorative background glow */}
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[350px] bg-gradient-to-tr from-brand-300/30 to-indigo-400/20 blur-3xl -z-10 rounded-full pointer-events-none" />

        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 text-center space-y-8">
          <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-full bg-brand-50 border border-brand-200 text-brand-700 text-xs font-semibold shadow-sm animate-fade-in">
            <Sparkles className="w-4 h-4 text-brand-600" />
            <span>Quizora 2.0 Academic Testing Architecture</span>
            {appVersion?.latest_version && (
              <span className="bg-brand-200/70 text-brand-900 px-2 py-0.5 rounded-full text-[10px]">
                v{appVersion.latest_version} Live
              </span>
            )}
          </div>

          <h1 className="text-4xl sm:text-5xl lg:text-6xl font-black text-slate-900 tracking-tight max-w-4xl mx-auto leading-[1.15]">
            Secure, Institutional Assessments with <span className="bg-clip-text text-transparent bg-gradient-to-r from-brand-600 to-indigo-600">Zero Compromise</span>
          </h1>

          <p className="text-lg sm:text-xl text-slate-600 max-w-2xl mx-auto font-normal leading-relaxed">
            From scheduled classroom midterms to large-scale semester exams. Automated scoring, tamper-evident sessions, and unified Android & web access.
          </p>

          {/* Action CTAs */}
          <div className="flex flex-col sm:flex-row items-center justify-center gap-4 pt-4">
            <Link to="/register">
              <Button size="lg" variant="primary" icon={ArrowRight} iconPosition="right" className="w-full sm:w-auto shadow-lg shadow-brand-500/25">
                Register as Student
              </Button>
            </Link>
            <Link to="/login/admin">
              <Button size="lg" variant="outline" className="w-full sm:w-auto bg-white">
                Admin Console
              </Button>
            </Link>
            <Link to="/app">
              <Button size="lg" variant="ghost" icon={Smartphone} className="w-full sm:w-auto text-slate-700">
                Download APK
              </Button>
            </Link>
          </div>

          {/* Trust badges */}
          <div className="pt-8 border-t border-slate-200/60 max-w-3xl mx-auto flex flex-wrap items-center justify-center gap-6 text-xs text-slate-500 font-medium">
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-emerald-500" /> Single-Device Enforcement
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-emerald-500" /> BCrypt 12 Credential Storage
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-emerald-500" /> Firebase Cloud Messaging Alerts
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="w-4 h-4 text-emerald-500" /> Strict Role-Based Access Control
            </span>
          </div>
        </div>
      </section>

      {/* Interactive Platform Preview */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="bg-gradient-to-b from-navy-900 to-navy-950 rounded-2xl p-6 sm:p-10 text-white shadow-2xl border border-slate-800">
          <div className="flex flex-col md:flex-row items-center justify-between gap-6 mb-8 pb-6 border-b border-slate-800">
            <div>
              <span className="text-xs uppercase font-bold text-indigo-400 tracking-wider">Unified Platform Ecosystem</span>
              <h2 className="text-2xl sm:text-3xl font-bold mt-1">Dual-Engine Assessment Experience</h2>
            </div>
            <div className="flex items-center gap-3">
              <Link to="/login/admin">
                <Button size="sm" variant="primary">
                  Admin Console
                </Button>
              </Link>
              <Link to="/login/student">
                <Button size="sm" variant="outline" className="text-white border-slate-700 hover:bg-slate-800">
                  Student Portal
                </Button>
              </Link>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="bg-slate-900/80 rounded-xl p-5 border border-slate-800 space-y-3">
              <div className="w-9 h-9 rounded-lg bg-indigo-500/20 text-indigo-400 flex items-center justify-center font-bold">
                1
              </div>
              <h3 className="font-semibold text-base text-white">Create & Assign Tests</h3>
              <p className="text-xs text-slate-400 leading-relaxed">
                Design timed assessments, configure MCQ/TF question banks, assign to specific classes or student groups, and enforce assignment lock protection.
              </p>
            </div>

            <div className="bg-slate-900/80 rounded-xl p-5 border border-slate-800 space-y-3">
              <div className="w-9 h-9 rounded-lg bg-emerald-500/20 text-emerald-400 flex items-center justify-center font-bold">
                2
              </div>
              <h3 className="font-semibold text-base text-white">Take on Android or Web</h3>
              <p className="text-xs text-slate-400 leading-relaxed">
                Students launch assessments with live timer countdowns, autosaved responses, anti-tampering guards, and single-device token checks.
              </p>
            </div>

            <div className="bg-slate-900/80 rounded-xl p-5 border border-slate-800 space-y-3">
              <div className="w-9 h-9 rounded-lg bg-amber-500/20 text-amber-400 flex items-center justify-center font-bold">
                3
              </div>
              <h3 className="font-semibold text-base text-white">Evaluate & Review</h3>
              <p className="text-xs text-slate-400 leading-relaxed">
                Instant percentage and score calculation. Withhold answer explanations until admin manual release to safeguard examination integrity.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Feature Grid */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="text-center space-y-3 mb-12">
          <Badge variant="blue">Enterprise Architecture</Badge>
          <h2 className="text-3xl font-extrabold text-slate-900">Engineered for Academic Integrity</h2>
          <p className="text-slate-600 text-sm max-w-xl mx-auto">
            Every feature is purpose-built to eliminate common testing pitfalls, cheating vectors, and administrative overhead.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {features.map((feat) => {
            const Icon = feat.icon;
            return (
              <div
                key={feat.title}
                className="bg-white rounded-xl p-6 border border-slate-200/80 shadow-sm hover:shadow-md transition-shadow space-y-3"
              >
                <div className={`w-12 h-12 rounded-xl flex items-center justify-center ${feat.color}`}>
                  <Icon className="w-6 h-6" />
                </div>
                <h3 className="text-base font-bold text-slate-900">{feat.title}</h3>
                <p className="text-xs text-slate-600 leading-relaxed">{feat.desc}</p>
              </div>
            );
          })}
        </div>
      </section>

      {/* Native App Banner CTA */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="bg-gradient-to-r from-brand-700 via-indigo-700 to-brand-900 rounded-2xl p-8 sm:p-12 text-white shadow-xl flex flex-col md:flex-row items-center justify-between gap-8">
          <div className="space-y-4 max-w-xl text-center md:text-left">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/10 text-brand-100 text-xs font-semibold backdrop-blur-sm">
              <Smartphone className="w-3.5 h-3.5" /> Native Android 2.0 APK Available
            </span>
            <h2 className="text-2xl sm:text-3xl font-black">
              Prefer testing on physical Android devices?
            </h2>
            <p className="text-sm text-brand-100 leading-relaxed">
              Install the official Quizora 2.0 Android package directly on phones and tablets. Features offline-resilient caching, FCM push notifications, and PIN biometric quick-login.
            </p>
          </div>
          <div className="flex flex-col sm:flex-row gap-3 shrink-0">
            <Link to="/app">
              <Button size="lg" variant="dark" icon={Download} className="bg-slate-900 hover:bg-black text-white shadow-md">
                Get Android APK
              </Button>
            </Link>
            <Link to="/features">
              <Button size="lg" variant="outline" className="text-white border-white/40 hover:bg-white/10">
                Explore Specs
              </Button>
            </Link>
          </div>
        </div>
      </section>
    </div>
  );
}
