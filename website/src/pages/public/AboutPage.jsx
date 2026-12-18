import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldCheck, Cpu, Award, GraduationCap, Database, ArrowRight } from 'lucide-react';
import Button from '../../components/common/Button';
import { APP_CONFIG } from '../../services/api/config';

export default function AboutPage() {
  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-10">
      <div className="max-w-3xl space-y-3.5">
        <div className="quizora-eyebrow-badge">
          <GraduationCap className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>About {APP_CONFIG.appName}</span>
        </div>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          Built for Fair, Scalable Digital Examinations
        </h1>
        <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
          {APP_CONFIG.appName} brings together a responsive React web platform, a native Android application, and a server-authoritative PHP &amp; MariaDB backend so schools, colleges, and training academies can run reliable assessments without compromise.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-sm hover:shadow-md hover:border-brand-200 transition-all duration-200 space-y-3">
          <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
            <ShieldCheck className="w-5 h-5" />
          </div>
          <h2 className="text-base font-bold text-slate-900">Security First</h2>
          <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
            SHA-256 session tokens, BCrypt cost-12 password hashing, and single-device session locking protect every account.
          </p>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-sm hover:shadow-md hover:border-brand-200 transition-all duration-200 space-y-3">
          <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
            <Cpu className="w-5 h-5" />
          </div>
          <h2 className="text-base font-bold text-slate-900">Authoritative Grading</h2>
          <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
            Answer keys stay strictly on the server during live exams; evaluation and negative marking run deterministically.
          </p>
        </div>

        <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-sm hover:shadow-md hover:border-brand-200 transition-all duration-200 space-y-3">
          <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
            <Award className="w-5 h-5" />
          </div>
          <h2 className="text-base font-bold text-slate-900">Cross-Platform Sync</h2>
          <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">
            Students and faculty enjoy unified data across the web console and Android companion application.
          </p>
        </div>
      </div>

      {/* Database Architecture Documentation Link Card */}
      <div className="bg-gradient-to-br from-white via-indigo-50/40 to-sky-50/50 rounded-2xl border border-brand-200/80 p-6 sm:p-8 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
        <div className="flex items-start gap-4">
          <div className="w-12 h-12 rounded-2xl bg-brand-600 text-white flex items-center justify-center shadow-md shadow-brand-600/20 shrink-0">
            <Database className="w-6 h-6" />
          </div>
          <div className="space-y-1.5">
            <span className="text-[11px] font-bold uppercase tracking-wider text-brand-700">
              Technical Reference
            </span>
            <h2 className="text-lg sm:text-xl font-extrabold text-slate-900">
              Explore the {APP_CONFIG.appName} Database Architecture
            </h2>
            <p className="text-xs sm:text-sm text-slate-600 max-w-2xl leading-relaxed">
              Inspect all 30 normalized relational tables, 246 columns, 34 foreign key constraints, Entity Relationship Diagram, and security design principles.
            </p>
          </div>
        </div>

        <Link to="/about-database" className="shrink-0 w-full md:w-auto">
          <Button variant="primary" size="md" icon={ArrowRight} iconPosition="right" className="w-full md:w-auto whitespace-nowrap">
            About Database
          </Button>
        </Link>
      </div>
    </div>
  );
}
