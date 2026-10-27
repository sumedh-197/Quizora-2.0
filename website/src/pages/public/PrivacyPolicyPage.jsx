import React from 'react';
import Badge from '../../components/common/Badge';
import { ShieldCheck, Lock, Eye, FileText } from 'lucide-react';

export default function PrivacyPolicyPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
      <div className="space-y-3">
        <Badge variant="blue">Educational Privacy Commitment</Badge>
        <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">
          Quizora 2.0 Institutional Privacy Policy
        </h1>
        <p className="text-xs text-slate-500">Effective Date: October 2026 • Version 2.0.4</p>
      </div>

      <div className="bg-white rounded-2xl p-8 border border-slate-200/90 shadow-sm space-y-6 text-sm text-slate-700 leading-relaxed">
        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <ShieldCheck className="w-4 h-4 text-brand-600" /> 1. Scope & Academic Purpose
          </h2>
          <p>
            Quizora 2.0 provides examination management and testing services exclusively for educational institutions and authorized students. This policy explains how student personal records, test attempt telemetry, security tokens, and uploaded support attachments are processed and protected.
          </p>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <Lock className="w-4 h-4 text-brand-600" /> 2. Data Collected & Storage Security
          </h2>
          <ul className="list-disc pl-5 space-y-1 text-xs">
            <li><strong>Authentication Data:</strong> User email, first name, last name, mobile number, and salted cryptographic hashes (BCrypt 12). Raw plaintext passwords or security PINs are never stored or logged.</li>
            <li><strong>Examination Records:</strong> Time stamps of test starts, option selections, submission times, evaluated scores, and question responses.</li>
            <li><strong>Session Telemetry:</strong> SHA-256 session tokens, device IP, user-agent strings, and single-device activation timestamps for anti-fraud validation.</li>
            <li><strong>Helpdesk Uploads:</strong> Image screenshots submitted with support tickets are stored in isolated file systems and streamed exclusively through authenticated authorization gateways.</li>
          </ul>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <Eye className="w-4 h-4 text-brand-600" /> 3. Zero Commercial Exploitation
          </h2>
          <p>
            Quizora 2.0 strictly forbids the sale, sharing, or commercial advertising profiling of student records. Data is utilized strictly for academic record keeping, test evaluation, and administrative notifications.
          </p>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <FileText className="w-4 h-4 text-brand-600" /> 4. Data Retention & Student Rights
          </h2>
          <p>
            Students retain the right to inspect their submitted profile information, view past examination scores (subject to faculty release settings), and request academic record updates through the Profile Request flow. Account data is retained for the duration established by the enrolling institution.
          </p>
        </section>
      </div>
    </div>
  );
}
