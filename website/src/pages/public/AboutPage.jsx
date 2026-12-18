import React from 'react';
import { ShieldCheck, Cpu, Award } from 'lucide-react';

export default function AboutPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-16 space-y-10">
      <div className="space-y-3">
        <span className="text-xs font-bold uppercase tracking-widest text-brand-600">About Quizora 2.0</span>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight">
          Built for Fair, Scalable Digital Examinations
        </h1>
        <p className="text-sm text-slate-600 leading-relaxed">
          Quizora 2.0 brings together a responsive React web platform, a native Android application, and a server-authoritative PHP & MySQL backend so schools, colleges, and training academies can run reliable assessments without compromise.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-2">
          <ShieldCheck className="w-6 h-6 text-brand-600" />
          <h2 className="text-base font-bold text-slate-900">Security First</h2>
          <p className="text-xs text-slate-600 leading-relaxed">
            SHA-256 session tokens, BCrypt cost-12 password hashing, and single-device session locking protect every account.
          </p>
        </div>
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-2">
          <Cpu className="w-6 h-6 text-brand-600" />
          <h2 className="text-base font-bold text-slate-900">Authoritative Grading</h2>
          <p className="text-xs text-slate-600 leading-relaxed">
            Answer keys stay strictly on the server during live exams; evaluation and negative marking run deterministically.
          </p>
        </div>
        <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm space-y-2">
          <Award className="w-6 h-6 text-brand-600" />
          <h2 className="text-base font-bold text-slate-900">Cross-Platform Sync</h2>
          <p className="text-xs text-slate-600 leading-relaxed">
            Students and faculty enjoy unified data across the web console and Android companion application.
          </p>
        </div>
      </div>
    </div>
  );
}
