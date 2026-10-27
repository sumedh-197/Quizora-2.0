import React from 'react';
import Badge from '../../components/common/Badge';
import { Scale, CheckCircle, AlertTriangle, ShieldAlert } from 'lucide-react';

export default function TermsPage() {
  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
      <div className="space-y-3">
        <Badge variant="blue">Institutional Agreement</Badge>
        <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">
          Quizora 2.0 Terms of Service & Academic Code
        </h1>
        <p className="text-xs text-slate-500">Effective Date: October 2026 • Platform Terms 2.0.4</p>
      </div>

      <div className="bg-white rounded-2xl p-8 border border-slate-200/90 shadow-sm space-y-6 text-sm text-slate-700 leading-relaxed">
        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <Scale className="w-4 h-4 text-brand-600" /> 1. Acceptance of Terms
          </h2>
          <p>
            By enrolling in Quizora 2.0, accessing the student portal, taking assessments, or utilizing administrator controls, you agree to comply with institutional policies and these platform rules.
          </p>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <ShieldAlert className="w-4 h-4 text-rose-600" /> 2. Academic Integrity & Single-Device Compliance
          </h2>
          <p>
            Users agree to undertake all examinations independently without unauthorized collaboration, automated bots, script scrapers, or session interception. Single-device sessions are enforced automatically: attempts to clone tokens or share credentials will trigger immediate session termination.
          </p>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-amber-600" /> 3. Test Timer Authority & Submissions
          </h2>
          <p>
            Test countdown durations are governed strictly by the authoritative server clock. When an exam window closes or the duration lapses, answers are automatically marked and locked. Incomplete tests upon timeout will be evaluated based on answers recorded up to the expiration moment.
          </p>
        </section>

        <section className="space-y-2">
          <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
            <CheckCircle className="w-4 h-4 text-emerald-600" /> 4. Institutional Authority
          </h2>
          <p>
            The enrolling academic institution retains final discretion regarding student approvals, class assignments, score publications, manual grade adjustments, and student status.
          </p>
        </section>
      </div>
    </div>
  );
}
