import React from 'react';
import { Link } from 'react-router-dom';
import { 
  UserPlus, 
  CheckCircle2, 
  FileEdit, 
  Send, 
  Clock, 
  Award, 
  ShieldCheck, 
  ArrowRight 
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';

export default function HowItWorksPage() {
  const studentSteps = [
    {
      step: '01',
      title: 'Registration & Class Selection',
      desc: 'Create your account by selecting your enrolled academic class, verifying your email with a 6-digit OTP, and optionally setting a 4-6 digit quick security PIN.',
      icon: UserPlus,
    },
    {
      step: '02',
      title: 'Admin Verification',
      desc: 'Institutional administrators review and approve your registration to ensure only enrolled students access assigned examination materials.',
      icon: CheckCircle2,
    },
    {
      step: '03',
      title: 'Take Synchronized Exams',
      desc: 'Launch assigned tests via web browser or native Android app. The countdown timer runs automatically, and question answers are saved dynamically.',
      icon: Clock,
    },
    {
      step: '04',
      title: 'Review Results & Feedback',
      desc: 'Access your score breakdown, view question explanations (once released), and file support tickets or share feedback if questions arise.',
      icon: Award,
    },
  ];

  const adminSteps = [
    {
      step: '01',
      title: 'Manage Hierarchy & Cohorts',
      desc: 'Create Classes, academic departments, and targeted student groups. Bulk promote student rosters at the end of each academic cycle.',
      icon: UserPlus,
    },
    {
      step: '02',
      title: 'Build Tests & Question Banks',
      desc: 'Author comprehensive assessments with customized time limits, total marks, instructions, and multiple-choice or true/false questions.',
      icon: FileEdit,
    },
    {
      step: '03',
      title: 'Targeted Assignment & Locking',
      desc: 'Assign tests to specific classes or groups. Quizora locks assignment parameters once tests are active or attempted to preserve exam fairness.',
      icon: Send,
    },
    {
      step: '04',
      title: 'Grade Release & Support',
      desc: 'Toggle manual result release, review individual student attempts, and resolve support complaints with attached screenshots.',
      icon: ShieldCheck,
    },
  ];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-20">
      {/* Hero */}
      <div className="text-center space-y-4 max-w-3xl mx-auto">
        <Badge variant="blue">End-to-End Workflow</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          How Quizora 2.0 Works
        </h1>
        <p className="text-slate-600 text-base leading-relaxed">
          A seamless, dual-perspective workflow designed for both students taking examinations and faculty administering them.
        </p>
      </div>

      {/* Student Journey */}
      <div className="space-y-8">
        <div className="flex items-center gap-3 border-b border-slate-200 pb-4">
          <Badge variant="teal">Student Experience</Badge>
          <h2 className="text-2xl font-bold text-slate-900">Student Lifecycle & Exam Execution</h2>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          {studentSteps.map((item) => {
            const Icon = item.icon;
            return (
              <div key={item.step} className="bg-white p-6 rounded-xl border border-slate-200/80 shadow-sm relative">
                <span className="text-3xl font-black text-slate-200 absolute top-4 right-4">
                  {item.step}
                </span>
                <div className="w-10 h-10 rounded-lg bg-indigo-50 text-brand-600 flex items-center justify-center mb-4">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900 mb-2">{item.title}</h3>
                <p className="text-xs text-slate-600 leading-relaxed">{item.desc}</p>
              </div>
            );
          })}
        </div>
      </div>

      {/* Admin Journey */}
      <div className="space-y-8">
        <div className="flex items-center gap-3 border-b border-slate-200 pb-4">
          <Badge variant="purple">Faculty Experience</Badge>
          <h2 className="text-2xl font-bold text-slate-900">Administrative Governance & Delivery</h2>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          {adminSteps.map((item) => {
            const Icon = item.icon;
            return (
              <div key={item.step} className="bg-white p-6 rounded-xl border border-slate-200/80 shadow-sm relative">
                <span className="text-3xl font-black text-slate-200 absolute top-4 right-4">
                  {item.step}
                </span>
                <div className="w-10 h-10 rounded-lg bg-purple-50 text-purple-600 flex items-center justify-center mb-4">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="text-base font-bold text-slate-900 mb-2">{item.title}</h3>
                <p className="text-xs text-slate-600 leading-relaxed">{item.desc}</p>
              </div>
            );
          })}
        </div>
      </div>

      {/* Call to action */}
      <div className="bg-gradient-to-r from-brand-600 to-indigo-600 rounded-2xl p-8 sm:p-10 text-white flex flex-col sm:flex-row items-center justify-between gap-6">
        <div>
          <h3 className="text-2xl font-bold">Get Started With Quizora 2.0</h3>
          <p className="text-sm text-brand-100 mt-1">Begin testing today with our enterprise-grade assessment stack.</p>
        </div>
        <div className="flex gap-3">
          <Link to="/register">
            <Button size="md" variant="dark" className="bg-white text-brand-700 hover:bg-slate-100">
              Student Registration
            </Button>
          </Link>
          <Link to="/login">
            <Button size="md" variant="outline" className="border-white text-white hover:bg-white/10">
              Access Portal
            </Button>
          </Link>
        </div>
      </div>
    </div>
  );
}
