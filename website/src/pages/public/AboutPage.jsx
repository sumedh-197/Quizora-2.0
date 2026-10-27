import React from 'react';
import { 
  GraduationCap, 
  ShieldCheck, 
  Target, 
  Award, 
  Server, 
  Smartphone, 
  Database,
  Lock,
  Layers
} from 'lucide-react';
import Badge from '../../components/common/Badge';

export default function AboutPage() {
  const pillars = [
    {
      icon: ShieldCheck,
      title: 'Academic Integrity by Design',
      desc: 'Examinations only hold value when results are genuine. Quizora eliminates cheating vectors through single-device enforcement, server-side timer authority, and randomized question ordering.',
    },
    {
      icon: Layers,
      title: 'Institutional Grade Scalability',
      desc: 'Architected with a strictly normalized 30-table MySQL/MariaDB database, parameterized PHP REST endpoints, and resilient error recovery for high-concurrency midterms and finals.',
    },
    {
      icon: Smartphone,
      title: 'Unified Android & Web Experience',
      desc: 'Every student has equitable access whether testing on institutional computer labs or personal Android smartphones with offline-tolerant submission queues.',
    },
    {
      icon: Target,
      title: 'Zero Latency Analytics',
      desc: 'Faculty receive real-time visibility into class performance, attempt completion, and question discrimination metrics without tedious spreadsheet work.',
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-16">
      {/* Hero */}
      <div className="text-center space-y-4 max-w-3xl mx-auto">
        <Badge variant="blue">Our Mission & Principles</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          Empowering Educators & Students with Reliable Assessment Infrastructure
        </h1>
        <p className="text-slate-600 text-base leading-relaxed">
          Quizora was founded on a straightforward belief: academic testing tools should be secure, transparent, easy to deploy, and resilient under pressure.
        </p>
      </div>

      {/* Core Principles Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
        {pillars.map((pillar) => {
          const Icon = pillar.icon;
          return (
            <div
              key={pillar.title}
              className="bg-white p-8 rounded-2xl border border-slate-200/80 shadow-sm space-y-4"
            >
              <div className="w-12 h-12 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
                <Icon className="w-6 h-6" />
              </div>
              <h3 className="text-lg font-bold text-slate-900">{pillar.title}</h3>
              <p className="text-sm text-slate-600 leading-relaxed">{pillar.desc}</p>
            </div>
          );
        })}
      </div>

      {/* Tech Specifications */}
      <div className="bg-navy-950 text-white rounded-2xl p-8 sm:p-12 border border-slate-800 space-y-8">
        <div className="text-center max-w-xl mx-auto space-y-2">
          <span className="text-xs font-bold uppercase tracking-widest text-indigo-400">Technical Foundation</span>
          <h2 className="text-2xl sm:text-3xl font-bold">Quizora 2.0 Engineering Stack</h2>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-6 text-center">
          <div className="p-4 bg-slate-900/60 rounded-xl border border-slate-800 space-y-2">
            <Smartphone className="w-6 h-6 mx-auto text-indigo-400" />
            <h4 className="font-bold text-sm">Android Client</h4>
            <p className="text-xs text-slate-400">Java & XML Native Retrofit 2</p>
          </div>
          <div className="p-4 bg-slate-900/60 rounded-xl border border-slate-800 space-y-2">
            <Server className="w-6 h-6 mx-auto text-emerald-400" />
            <h4 className="font-bold text-sm">Web Portal</h4>
            <p className="text-xs text-slate-400">React 18 & Vite & Tailwind</p>
          </div>
          <div className="p-4 bg-slate-900/60 rounded-xl border border-slate-800 space-y-2">
            <Database className="w-6 h-6 mx-auto text-amber-400" />
            <h4 className="font-bold text-sm">Backend Engine</h4>
            <p className="text-xs text-slate-400">PHP 8.x REST API Engine</p>
          </div>
          <div className="p-4 bg-slate-900/60 rounded-xl border border-slate-800 space-y-2">
            <Lock className="w-6 h-6 mx-auto text-purple-400" />
            <h4 className="font-bold text-sm">Database</h4>
            <p className="text-xs text-slate-400">30 InnoDB Tables & SHA-256</p>
          </div>
        </div>
      </div>
    </div>
  );
}
