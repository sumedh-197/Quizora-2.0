import React from 'react';
import { ShieldCheck } from 'lucide-react';
import { APP_CONFIG } from '../../services/api/config';

export default function PrivacyPolicyPage() {
  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-6">
      <div className="space-y-3">
        <div className="quizora-eyebrow-badge">
          <ShieldCheck className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Data Protection</span>
        </div>
        <h1 className="text-3xl font-black text-slate-900 tracking-tight">Privacy Policy</h1>
        <p className="text-xs text-slate-500">{APP_CONFIG.appName} Institutional Assessment Platform</p>
      </div>
      <div className="bg-white rounded-2xl border border-slate-200 p-6 sm:p-8 space-y-4 text-sm text-slate-600 leading-relaxed shadow-sm">
        <p>
          {APP_CONFIG.appName} collects only the candidate and faculty information required for academic administration, identity verification, and examination delivery, including name, email address, phone number, class assignment, and test attempt records.
        </p>
        <p>
          Passwords and security PINs are stored exclusively as salted cryptographic hashes. Active session tokens are tied to a single device to prevent unauthorized concurrent access.
        </p>
        <p>
          Exam responses, evaluation scores, and support ticket attachments are accessible strictly to the candidate and authorized administrators of the institution.
        </p>
      </div>
    </div>
  );
}
