import React from 'react';
import { FileText } from 'lucide-react';
import { APP_CONFIG } from '../../services/api/config';

export default function TermsPage() {
  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-6">
      <div className="space-y-3">
        <div className="quizora-eyebrow-badge">
          <FileText className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Institutional Terms</span>
        </div>
        <h1 className="text-3xl font-black text-slate-900 tracking-tight">Terms of Service</h1>
        <p className="text-xs text-slate-500">{APP_CONFIG.appName} Institutional Assessment Platform</p>
      </div>
      <div className="bg-white rounded-2xl border border-slate-200 p-6 sm:p-8 space-y-4 text-sm text-slate-600 leading-relaxed shadow-sm">
        <p>
          Access to {APP_CONFIG.appName} is restricted to authorized students and administrators enrolled by participating educational institutions.
        </p>
        <p>
          Candidates must maintain single-device integrity during live assessments. Attempting to share credentials, bypass server deadlines, or inspect protected endpoints violates institutional examination policy.
        </p>
        <p>
          Administrators retain authority over candidate approvals, batch promotions, test scheduling, and release of evaluated scores.
        </p>
      </div>
    </div>
  );
}
