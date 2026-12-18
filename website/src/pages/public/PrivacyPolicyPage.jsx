import React from 'react';

export default function PrivacyPolicyPage() {
  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 py-16 space-y-6">
      <h1 className="text-3xl font-black text-slate-900">Privacy Policy</h1>
      <p className="text-xs text-slate-500">Quizora 2.0 Institutional Assessment Platform</p>
      <div className="bg-white rounded-2xl border border-slate-200 p-6 sm:p-8 space-y-4 text-sm text-slate-600 leading-relaxed">
        <p>
          Quizora collects only the candidate and faculty information required for academic administration, identity verification, and examination delivery, including name, email address, phone number, class assignment, and test attempt records.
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
