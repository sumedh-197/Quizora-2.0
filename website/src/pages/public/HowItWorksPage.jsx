import React from 'react';
import { Link } from 'react-router-dom';
import { UserPlus, MailCheck, UserCheck, ClipboardCheck, BarChart2, ArrowRight, GitBranch } from 'lucide-react';
import Button from '../../components/common/Button';
import { APP_CONFIG } from '../../services/api/config';

const STEPS = [
  {
    step: '01',
    icon: UserPlus,
    title: 'Student Registration & Class Selection',
    description: 'Students create an account, select their institutional class/batch, and submit registration details.',
  },
  {
    step: '02',
    icon: MailCheck,
    title: 'OTP Email Verification',
    description: 'A hashed 6-digit verification code confirms candidate email ownership before entering the approval queue.',
  },
  {
    step: '03',
    icon: UserCheck,
    title: 'Administrator Verification',
    description: 'Institution administrators review pending registrations, approve eligible candidates, and organize groups.',
  },
  {
    step: '04',
    icon: ClipboardCheck,
    title: 'Timed Examination & Autosave',
    description: 'Students launch assigned tests under a server-enforced deadline while answers sync continuously.',
  },
  {
    step: '05',
    icon: BarChart2,
    title: 'Evaluation & Result Release',
    description: 'Once faculty publish results, students inspect detailed scorecards, marks, and question-level solutions.',
  },
];

export default function HowItWorksPage() {
  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-10 sm:space-y-12">
      <div className="text-center max-w-2xl mx-auto space-y-3.5">
        <div className="quizora-eyebrow-badge">
          <GitBranch className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Workflow</span>
        </div>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          How {APP_CONFIG.appName} Works
        </h1>
        <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
          From candidate onboarding to verified result publication, every step follows a clear institutional audit trail.
        </p>
      </div>

      <div className="space-y-4">
        {STEPS.map((item) => {
          const Icon = item.icon;
          return (
            <div
              key={item.step}
              className="bg-white rounded-2xl border border-slate-200/90 p-5 sm:p-6 shadow-sm hover:shadow-md hover:border-brand-200 transition-all duration-200 flex flex-col sm:flex-row items-start gap-4 sm:gap-5"
            >
              <div className="flex items-center gap-3 shrink-0">
                <span className="text-2xl font-black text-brand-200 tabular-nums">{item.step}</span>
                <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
              </div>
              <div className="space-y-1">
                <h2 className="text-base font-bold text-slate-900">{item.title}</h2>
                <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">{item.description}</p>
              </div>
            </div>
          );
        })}
      </div>

      <div className="flex flex-wrap justify-center gap-3 pt-2">
        <Link to="/register">
          <Button variant="primary" icon={ArrowRight} iconPosition="right">
            Register Now
          </Button>
        </Link>
        <Link to="/faq">
          <Button variant="outline">View FAQs</Button>
        </Link>
      </div>
    </div>
  );
}
