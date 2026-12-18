import React from 'react';

export default function TermsPage() {
  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-16 space-y-6">
      <h1 className="text-3xl font-black text-slate-900">Terms of Service</h1>
      <p className="text-xs text-slate-500">Quizora 2.0 Institutional Assessment Platform</p>
      <div className="bg-white rounded-2xl border border-slate-200 p-6 sm:p-8 space-y-4 text-sm text-slate-600 leading-relaxed">
        <p>
          Access to Quizora 2.0 is restricted to authorized students and administrators enrolled by participating educational institutions.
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
