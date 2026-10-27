import React from 'react';
import { Link } from 'react-router-dom';
import {
  ShieldCheck,
  Zap,
  Users,
  Lock,
  FileText,
  Clock,
  Sparkles,
  ArrowRight,
  Database,
  Image,
  BellRing,
  RotateCcw
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';

export default function FeaturesPage() {
  const sections = [
    {
      title: 'Assessment Engine & Evaluation',
      badge: 'Core Engine',
      items: [
        {
          icon: Clock,
          title: 'Precision Countdown Timers',
          desc: 'Per-test time limits enforced client-side and server-side. Auto-submission triggers automatically when time expires.',
        },
        {
          icon: Zap,
          title: 'Dynamic Result Publication Control',
          desc: 'Choose between INSTANT feedback or MANUAL release. With manual mode, students cannot preview correct answers or question explanations until administrators release the grades.',
        },
        {
          icon: FileText,
          title: 'Immutable Assignment Lock',
          desc: 'Tests are protected by assignment immutability once published or attempted, preventing accidental mid-exam modification of questions or target classes.',
        },
      ],
    },
    {
      title: 'Security & Anti-Cheat Protocols',
      badge: 'Zero-Trust',
      items: [
        {
          icon: Lock,
          title: 'Single-Device Session Tokens',
          desc: 'Session tokens are stored as 64-character SHA-256 hashes with active flag tracking. Simultaneous logins on multiple devices or browsers are immediately rejected with HTTP 401.',
        },
        {
          icon: ShieldCheck,
          title: 'BCrypt Cost 12 Passwords & PINs',
          desc: 'Industry-standard salted hashing for both student account passwords and secondary security PINs.',
        },
        {
          icon: Database,
          title: 'Topological Foreign Key Integrity',
          desc: '30 normalized MySQL/MariaDB InnoDB tables with strict cascading rules ensure zero orphaned test responses, questions, or complaint records.',
        },
      ],
    },
    {
      title: 'Support Helpdesk & Multi-Media Tickets',
      badge: 'Helpdesk 2.0',
      items: [
        {
          icon: Image,
          title: 'Multi-Image Screenshot Attachments',
          desc: 'Students can attach up to 3 image screenshots (PNG, JPG, WEBP) per ticket or reply to illustrate technical questions.',
        },
        {
          icon: ShieldCheck,
          title: 'Strict Authorization Gateway',
          desc: 'Uploaded attachments are stored in protected directories and streamed exclusively through an authenticated PHP gateway, preventing IDOR leaks.',
        },
        {
          icon: RotateCcw,
          title: 'Two-Way Interactive Thread',
          desc: 'Students and administrators interact in a cohesive conversation thread with status transitions from OPEN to IN_PROGRESS, RESOLVED, and CLOSED.',
        },
      ],
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-16">
      {/* Header */}
      <div className="text-center space-y-4 max-w-3xl mx-auto">
        <Badge variant="blue">Capabilities & Architecture</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          Engineered for Rigorous Educational Standards
        </h1>
        <p className="text-slate-600 text-base leading-relaxed">
          Quizora 2.0 unifies institutional administration, real-time assessment delivery, and robust anti-cheating mechanisms into one modern platform.
        </p>
      </div>

      {/* Feature Blocks */}
      <div className="space-y-16">
        {sections.map((section, idx) => (
          <div key={section.title} className="space-y-6">
            <div className="flex items-center gap-3">
              <span className="text-xs font-bold text-brand-600 bg-brand-50 px-3 py-1 rounded-full border border-brand-200">
                {section.badge}
              </span>
              <h2 className="text-2xl font-bold text-slate-900">{section.title}</h2>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              {section.items.map((item) => {
                const Icon = item.icon;
                return (
                  <div
                    key={item.title}
                    className="bg-white p-6 rounded-xl border border-slate-200/80 shadow-sm hover:shadow-md transition-shadow space-y-3"
                  >
                    <div className="w-10 h-10 rounded-lg bg-indigo-50 text-brand-600 flex items-center justify-center">
                      <Icon className="w-5 h-5" />
                    </div>
                    <h3 className="text-base font-bold text-slate-900">{item.title}</h3>
                    <p className="text-xs text-slate-600 leading-relaxed">{item.desc}</p>
                  </div>
                );
              })}
            </div>
          </div>
        ))}
      </div>

      {/* Bottom CTA */}
      <div className="bg-slate-900 rounded-2xl p-8 text-white text-center space-y-6">
        <h2 className="text-2xl sm:text-3xl font-bold">Ready to modernize your testing operations?</h2>
        <p className="text-sm text-slate-400 max-w-xl mx-auto">
          Sign up your class today or sign in to the administrator portal to review active exams.
        </p>
        <div className="flex justify-center gap-4">
          <Link to="/register">
            <Button size="md" variant="primary">
              Enroll Student
            </Button>
          </Link>
          <Link to="/login/admin">
            <Button size="md" variant="outline" className="text-white border-slate-700 hover:bg-slate-800">
              Admin Portal
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
