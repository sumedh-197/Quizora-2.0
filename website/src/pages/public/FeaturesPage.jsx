import React from 'react';
import { Link } from 'react-router-dom';
import {
  ShieldCheck,
  Clock,
  FileCheck2,
  Users,
  Bell,
  MessageSquareWarning,
  KeyRound,
  Layers,
  BarChart3,
  ArrowRight,
  Sparkles,
} from 'lucide-react';
import Button from '../../components/common/Button';
import { APP_CONFIG } from '../../services/api/config';

export const FEATURE_LIST = [
  {
    icon: ShieldCheck,
    title: 'Single-Device Session Enforcement',
    description: 'Only one active session per user is permitted at a time. New sign-ins automatically revoke older tokens.',
  },
  {
    icon: KeyRound,
    title: 'Dual-Mode Security PIN',
    description: 'Candidates can configure a 4–6 digit PIN for rapid sign-in and sensitive action verification.',
  },
  {
    icon: Clock,
    title: 'Authoritative Exam Countdown',
    description: 'Deadlines are calculated on the server at attempt start with real-time autosave on every selected answer.',
  },
  {
    icon: FileCheck2,
    title: 'Multi-Type Question Bank',
    description: 'Author Single Choice MCQ, Multiple Choice MCQ, and True/False items with configurable negative marking.',
  },
  {
    icon: Users,
    title: 'Admin Student Approval Queue',
    description: 'Students verify their email via OTP and await faculty approval before accessing assigned tests.',
  },
  {
    icon: Layers,
    title: 'Classes, Groups & Promotions',
    description: 'Target assessments to entire academic classes or custom study groups, with full cohort promotion logs.',
  },
  {
    icon: BarChart3,
    title: 'Controlled Result Publishing',
    description: 'Faculty can keep results withheld until grading reviews conclude, then publish scorecards with one click.',
  },
  {
    icon: MessageSquareWarning,
    title: 'Integrated Helpdesk & Feedback',
    description: 'Students can raise support tickets with image attachments and submit ratings directly to administrators.',
  },
  {
    icon: Bell,
    title: 'Targeted Broadcast Announcements',
    description: 'Deliver institution-wide, class-level, or group-specific announcements across web and mobile.',
  },
];

export default function FeaturesPage() {
  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-10 sm:space-y-12">
      <div className="text-center max-w-2xl mx-auto space-y-3.5">
        <div className="quizora-eyebrow-badge">
          <Sparkles className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Capabilities</span>
        </div>
        <h1 className="text-3xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          Built for Secure Academic Assessments
        </h1>
        <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
          Explore the security, authoring, and reporting systems powering {APP_CONFIG.appName} across web and Android.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        {FEATURE_LIST.map((feat) => {
          const Icon = feat.icon;
          return (
            <div
              key={feat.title}
              className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-sm hover:shadow-md hover:border-brand-200 hover:-translate-y-0.5 transition-all duration-200 space-y-3.5"
            >
              <div className="w-11 h-11 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                <Icon className="w-5 h-5" />
              </div>
              <h2 className="text-base font-bold text-slate-900 leading-snug">{feat.title}</h2>
              <p className="text-xs sm:text-sm text-slate-600 leading-relaxed">{feat.description}</p>
            </div>
          );
        })}
      </div>

      <div className="flex flex-wrap items-center justify-center gap-3 pt-2">
        <Link to="/register">
          <Button variant="primary" size="lg" icon={ArrowRight} iconPosition="right">
            Register Student Account
          </Button>
        </Link>
        <Link to="/app">
          <Button variant="outline" size="lg">
            Download Android App
          </Button>
        </Link>
      </div>
    </div>
  );
}
