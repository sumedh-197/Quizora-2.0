import React, { memo, useEffect, useRef, useState } from 'react';
import {
  LayoutDashboard,
  Users,
  UserCheck,
  FileEdit,
  BookOpen,
  Layers,
  TrendingUp,
  FileText,
  BarChart3,
  MessageSquareWarning,
  MessageSquareHeart,
  ShieldCheck,
  CheckCircle2,
  ClipboardList,
  ArrowRight,
  GraduationCap,
  Lock,
  Smartphone,
  Laptop,
  Monitor,
  Wifi,
  BatteryFull,
  Settings,
  Sparkles,
} from 'lucide-react';
import Card from '../common/Card';
import Badge from '../common/Badge';
import Button from '../common/Button';
import { FEATURE_LIST } from '../../pages/public/FeaturesPage';

function useIsTabletOrDesktop() {
  const [matches, setMatches] = useState(() =>
    typeof window !== 'undefined' ? window.matchMedia('(min-width: 768px)').matches : true
  );

  useEffect(() => {
    if (typeof window === 'undefined') return undefined;
    const mq = window.matchMedia('(min-width: 768px)');
    const onChange = (e) => setMatches(e.matches);
    setMatches(mq.matches);
    mq.addEventListener('change', onChange);
    return () => mq.removeEventListener('change', onChange);
  }, []);

  return matches;
}

const ScaledViewport = memo(function ScaledViewport({ virtualWidth, children, className = '' }) {
  const containerRef = useRef(null);
  const innerRef = useRef(null);

  useEffect(() => {
    const container = containerRef.current;
    const inner = innerRef.current;
    if (!container || !inner) return undefined;

    inner.inert = true;
    inner.style.width = `${virtualWidth}px`;
    inner.style.transformOrigin = 'top left';

    const updateScale = () => {
      const w = container.clientWidth;
      if (w > 0) {
        const ratio = w / virtualWidth;
        inner.style.transform = `scale(${ratio})`;
      }
    };

    updateScale();
    if (typeof ResizeObserver !== 'undefined') {
      const ro = new ResizeObserver(updateScale);
      ro.observe(container);
      return () => ro.disconnect();
    }
    window.addEventListener('resize', updateScale);
    return () => window.removeEventListener('resize', updateScale);
  }, [virtualWidth]);

  return (
    <div
      ref={containerRef}
      className={`relative w-full aspect-[16/10] overflow-hidden bg-slate-50 select-none pointer-events-none [contain:layout_style_paint] ${className}`}
      aria-hidden="true"
    >
      <div ref={innerRef} className="absolute top-0 left-0">
        {children}
      </div>
    </div>
  );
});

const ADMIN_NAV_GROUPS = [
  {
    label: 'Overview',
    items: [{ label: 'Dashboard', icon: LayoutDashboard, active: true }],
  },
  {
    label: 'Academics',
    items: [
      { label: 'Students Directory', icon: Users },
      { label: 'Approvals Queue', icon: UserCheck },
      { label: 'Classes & Batches', icon: BookOpen },
      { label: 'Student Groups', icon: Layers },
      { label: 'Promotions', icon: TrendingUp },
    ],
  },
  {
    label: 'Assessments',
    items: [
      { label: 'Exams & Tests', icon: FileText },
      { label: 'Evaluation & Results', icon: BarChart3 },
    ],
  },
  {
    label: 'Support',
    items: [
      { label: 'Helpdesk Inbox', icon: MessageSquareWarning },
      { label: 'Profile Requests', icon: FileEdit },
    ],
  },
];

const ADMIN_CARDS = [
  { label: 'Total Students', value: '1,240', icon: Users, color: 'text-brand-600 bg-brand-50' },
  { label: 'Pending Approvals', value: '18', icon: UserCheck, color: 'text-amber-600 bg-amber-50' },
  { label: 'Total Tests', value: '42', icon: FileText, color: 'text-indigo-600 bg-indigo-50' },
  { label: 'Published Tests', value: '16', icon: CheckCircle2, color: 'text-emerald-600 bg-emerald-50' },
  { label: 'Total Attempts', value: '3,840', icon: ClipboardList, color: 'text-sky-600 bg-sky-50' },
  { label: 'Open Feedback', value: '4', icon: MessageSquareHeart, color: 'text-rose-600 bg-rose-50' },
];

const SAMPLE_REGISTRATIONS = [
  { name: 'Candidate Cohort A', detail: 'B.Sc. Computer Science · OTP Verified', status: 'APPROVED', variant: 'success' },
  { name: 'Candidate Cohort B', detail: 'BCA First Year · Awaiting Review', status: 'PENDING', variant: 'warning' },
  { name: 'Candidate Cohort C', detail: 'B.Tech Data Science · OTP Verified', status: 'APPROVED', variant: 'success' },
];

const SAMPLE_ATTEMPTS = [
  { cohort: 'Batch A · Candidate #104', test: 'Computer Networks Mid-Term', score: '88 pts' },
  { cohort: 'Batch B · Candidate #219', test: 'Engineering Physics Quiz', score: '92 pts' },
  { cohort: 'Batch A · Candidate #118', test: 'Database Systems Assessment', score: '85 pts' },
];

const ReadOnlyAdminDashboardPreview = memo(function ReadOnlyAdminDashboardPreview() {
  return (
    <div className="flex bg-slate-50 h-[450px] text-left">
      <aside className="w-44 shrink-0 bg-navy-950 text-slate-300 flex flex-col">
        <div className="px-3.5 py-3 border-b border-slate-800/80 flex items-center gap-2">
          <div className="w-7 h-7 rounded-lg bg-gradient-to-tr from-brand-600 to-indigo-500 flex items-center justify-center text-white">
            <ShieldCheck className="w-4 h-4" />
          </div>
          <div>
            <span className="text-xs font-extrabold text-white tracking-tight block leading-none">QUIZORA</span>
            <span className="text-[9px] font-bold uppercase tracking-wider text-indigo-400">Admin Console</span>
          </div>
        </div>

        <nav className="flex-1 px-2 py-2.5 space-y-2.5 overflow-hidden">
          {ADMIN_NAV_GROUPS.map((group) => (
            <div key={group.label}>
              <p className="px-2 mb-1 text-[9px] font-bold uppercase tracking-wider text-slate-500">
                {group.label}
              </p>
              <div className="space-y-0.5">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <div
                      key={item.label}
                      className={`flex items-center gap-2 px-2 py-1 rounded-md text-[11px] font-medium ${
                        item.active ? 'bg-brand-600 text-white' : 'text-slate-400'
                      }`}
                    >
                      <Icon className="w-3.5 h-3.5 shrink-0" />
                      <span className="truncate">{item.label}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="bg-white border-b border-slate-200 px-4 h-10 flex items-center justify-between">
          <div className="flex items-center gap-2 text-xs text-slate-500">
            <span className="w-2 h-2 rounded-full bg-emerald-500" />
            <span className="font-semibold text-slate-700">Institutional Administration</span>
          </div>
          <div className="flex items-center gap-2">
            <span className="px-2.5 py-0.5 rounded-md bg-brand-50 text-brand-700 text-[11px] font-semibold">
              Manage Tests
            </span>
            <span className="p-1 rounded-md text-slate-500 bg-slate-100">
              <Settings className="w-3.5 h-3.5" />
            </span>
          </div>
        </header>

        <div className="p-4 space-y-3">
          <div className="flex items-center justify-between gap-3">
            <div>
              <h3 className="text-base font-black text-slate-900 leading-tight">Administrator Dashboard</h3>
              <p className="text-[11px] text-slate-500">Live institutional assessment overview</p>
            </div>
            <div className="flex items-center gap-1.5">
              <Button variant="outline" size="xs">Approvals</Button>
              <Button variant="primary" size="xs" icon={ArrowRight} iconPosition="right">
                Manage Tests
              </Button>
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2.5">
            {ADMIN_CARDS.map((item) => {
              const Icon = item.icon;
              return (
                <Card key={item.label} bodyClassName="p-3">
                  <div className="flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <p className="text-[10.5px] font-semibold text-slate-500 truncate">{item.label}</p>
                      <p className="text-lg font-black text-slate-900 mt-0.5 tabular-nums leading-none">{item.value}</p>
                    </div>
                    <div className={`w-8 h-8 rounded-lg flex items-center justify-center shrink-0 ${item.color}`}>
                      <Icon className="w-4 h-4" />
                    </div>
                  </div>
                </Card>
              );
            })}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Card
              title="Recent Registrations"
              bodyClassName="px-4 py-1.5"
              action={<span className="text-[11px] font-semibold text-brand-600">View All</span>}
            >
              <div className="divide-y divide-slate-100">
                {SAMPLE_REGISTRATIONS.map((s) => (
                  <div key={s.name} className="py-1.5 flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <p className="text-[11px] font-bold text-slate-900 truncate">{s.name}</p>
                      <p className="text-[10px] text-slate-500 truncate">{s.detail}</p>
                    </div>
                    <Badge variant={s.variant} size="xs">{s.status}</Badge>
                  </div>
                ))}
              </div>
            </Card>

            <Card
              title="Recent Test Attempts"
              bodyClassName="px-4 py-1.5"
              action={<span className="text-[11px] font-semibold text-brand-600">Evaluate</span>}
            >
              <div className="divide-y divide-slate-100">
                {SAMPLE_ATTEMPTS.map((a) => (
                  <div key={a.cohort} className="py-1.5 flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <p className="text-[11px] font-bold text-slate-900 truncate">{a.cohort}</p>
                      <p className="text-[10px] text-slate-500 truncate">{a.test}</p>
                    </div>
                    <Badge variant="primary" size="xs">{a.score}</Badge>
                  </div>
                ))}
              </div>
            </Card>
          </div>
        </div>
      </div>
    </div>
  );
});

const LAPTOP_PREVIEW_FEATURES = FEATURE_LIST.slice(0, 6);

const ReadOnlyFeaturesWebsitePreview = memo(function ReadOnlyFeaturesWebsitePreview() {
  return (
    <div className="bg-slate-50 h-[412px] text-left flex flex-col">
      {/* Authentic Quizora Navbar */}
      <div className="bg-white border-b border-slate-200 px-4 h-11 flex items-center justify-between shrink-0">
        <div className="flex items-center gap-2">
          <div className="w-6 h-6 rounded-md bg-gradient-to-tr from-brand-700 to-indigo-500 flex items-center justify-center text-white">
            <GraduationCap className="w-3.5 h-3.5" />
          </div>
          <span className="text-xs font-black text-slate-900 tracking-tight">QUIZORA</span>
        </div>
        <div className="flex items-center gap-2.5 text-[10.5px] font-medium text-slate-600">
          <span>Home</span>
          <span className="px-2 py-0.5 rounded bg-brand-50 text-brand-700 font-semibold">Features</span>
          <span>How It Works</span>
          <span>FAQ</span>
          <span>Mobile App</span>
        </div>
        <div className="flex items-center gap-2">
          <span className="text-[10px] text-slate-600 inline-flex items-center gap-1">
            <Lock className="w-3 h-3" /> Admin
          </span>
          <span className="px-2 py-1 rounded-md bg-brand-600 text-white text-[10px] font-semibold">
            Register Student
          </span>
        </div>
      </div>

      {/* Real Features Page Content Layout */}
      <div className="p-4 space-y-3 flex-1 overflow-hidden">
        <div className="text-center space-y-1">
          <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-brand-50 border border-brand-200 text-brand-700 text-[9.5px] font-bold uppercase tracking-wider">
            <Sparkles className="w-2.5 h-2.5" /> Capabilities
          </span>
          <h4 className="text-base font-black text-slate-900 tracking-tight">
            Built for Secure Academic Assessments
          </h4>
          <p className="text-[10.5px] text-slate-600">
            Explore security, authoring, and reporting systems powering Quizora across web and Android.
          </p>
        </div>

        <div className="grid grid-cols-3 gap-2.5">
          {LAPTOP_PREVIEW_FEATURES.map((feat) => {
            const Icon = feat.icon;
            return (
              <div
                key={feat.title}
                className="bg-white rounded-xl border border-slate-200/90 p-3 shadow-sm space-y-1.5"
              >
                <div className="w-7 h-7 rounded-lg bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                  <Icon className="w-3.5 h-3.5" />
                </div>
                <p className="text-[11px] font-bold text-slate-900 leading-snug line-clamp-2">
                  {feat.title}
                </p>
                <p className="text-[9.5px] text-slate-600 leading-snug line-clamp-2">
                  {feat.description}
                </p>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
});

const DesktopMonitorMockup = memo(function DesktopMonitorMockup() {
  return (
    <div className="w-full flex flex-col items-center">
      <div className="w-full rounded-[14px] p-[2px] bg-gradient-to-b from-slate-200 via-slate-400/75 to-slate-300 shadow-[0_20px_40px_-14px_rgba(15,23,42,0.22)]">
        <div className="rounded-[12px] bg-[#0a0e17] p-[5px] sm:p-[6px] relative">
          <div className="absolute top-[2px] left-1/2 -translate-x-1/2 w-1.5 h-1.5 rounded-full bg-slate-700/80 z-20" />
          <div className="rounded-[7px] overflow-hidden relative bg-slate-50">
            <ScaledViewport virtualWidth={720}>
              <ReadOnlyAdminDashboardPreview />
            </ScaledViewport>
          </div>
        </div>
      </div>

      {/* Sculpted Anodized Aluminum Studio Stand */}
      <svg viewBox="0 0 220 48" className="w-[34%] h-auto block -mt-[1px]" aria-hidden="true">
        <defs>
          <linearGradient id="monitorNeckGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#64748b" />
            <stop offset="22%" stopColor="#cbd5e1" />
            <stop offset="70%" stopColor="#e2e8f0" />
            <stop offset="100%" stopColor="#94a3b8" />
          </linearGradient>
          <linearGradient id="monitorFootGrad" x1="0" y1="0" x2="1" y2="0">
            <stop offset="0%" stopColor="#cbd5e1" />
            <stop offset="50%" stopColor="#f8fafc" />
            <stop offset="100%" stopColor="#cbd5e1" />
          </linearGradient>
        </defs>
        <ellipse cx="110" cy="45" rx="92" ry="3" fill="#0f172a" opacity="0.14" />
        <path d="M84 0 H136 L142 35 H78 Z" fill="url(#monitorNeckGrad)" />
        <rect x="84" y="0" width="52" height="5" fill="#475569" opacity="0.35" />
        <path d="M36 35 Q110 33 184 35 L194 42 Q110 44 26 42 Z" fill="url(#monitorFootGrad)" />
        <rect x="26" y="41" width="168" height="2.5" rx="1.2" fill="#94a3b8" />
      </svg>
    </div>
  );
});

const LaptopMockup = memo(function LaptopMockup() {
  return (
    <div className="w-full flex flex-col items-center">
      <div className="w-[90%] rounded-t-[11px] p-[2px] pb-0 bg-gradient-to-b from-slate-200 via-slate-300 to-slate-400 shadow-[0_14px_28px_-10px_rgba(15,23,42,0.2)]">
        <div className="rounded-t-[9px] bg-[#0a0e17] p-[4px] pb-[5px] relative">
          <div className="absolute top-[1.5px] left-1/2 -translate-x-1/2 w-1 h-1 rounded-full bg-slate-700 z-20" />
          <div className="rounded-t-[5px] rounded-b-[2px] overflow-hidden relative bg-white">
            <ScaledViewport virtualWidth={660}>
              <ReadOnlyFeaturesWebsitePreview />
            </ScaledViewport>
          </div>
        </div>
      </div>

      {/* Unified Metallic Chassis */}
      <svg viewBox="0 0 600 94" className="w-full h-auto block -mt-[1px]" aria-hidden="true">
        <defs>
          <linearGradient id="laptopDeckGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#cbd5e1" />
            <stop offset="12%" stopColor="#f1f5f9" />
            <stop offset="85%" stopColor="#e2e8f0" />
            <stop offset="100%" stopColor="#cbd5e1" />
          </linearGradient>
          <linearGradient id="laptopLipGrad" x1="0" y1="0" x2="1" y2="0">
            <stop offset="0%" stopColor="#94a3b8" />
            <stop offset="20%" stopColor="#e2e8f0" />
            <stop offset="50%" stopColor="#f8fafc" />
            <stop offset="80%" stopColor="#e2e8f0" />
            <stop offset="100%" stopColor="#94a3b8" />
          </linearGradient>
        </defs>
        <ellipse cx="300" cy="89" rx="288" ry="4.5" fill="#0f172a" opacity="0.16" />
        <path
          d="M33 0 H567 L594 76 Q596 81 588 82 H12 Q4 81 6 76 Z"
          fill="url(#laptopDeckGrad)"
          stroke="#ffffff"
          strokeOpacity="0.65"
          strokeWidth="1"
        />
        <rect x="64" y="0" width="472" height="5" rx="1.5" fill="#0f172a" />
        <path d="M74 9 H526 L538 47 H62 Z" fill="#1e293b" opacity="0.92" />
        <path d="M80 14 H520" stroke="#475569" strokeWidth="3.5" strokeDasharray="18 3" />
        <path d="M76 22 H524" stroke="#334155" strokeWidth="4" strokeDasharray="20 3" />
        <path d="M72 30 H528" stroke="#334155" strokeWidth="4" strokeDasharray="22 3" />
        <path d="M68 38 H532" stroke="#334155" strokeWidth="4" strokeDasharray="20 3" />
        <path d="M210 44 H390" stroke="#475569" strokeWidth="3.5" />
        <path
          d="M222 52 H378 L385 75 H215 Z"
          fill="#cbd5e1"
          fillOpacity="0.45"
          stroke="#94a3b8"
          strokeOpacity="0.55"
          strokeWidth="1"
        />
        <path d="M6 79 Q6 86 16 86 H584 Q594 86 594 79 L590 82 H10 Z" fill="url(#laptopLipGrad)" />
        <path d="M262 79 H338 L334 83 H266 Z" fill="#94a3b8" opacity="0.65" />
      </svg>
    </div>
  );
});

const AndroidPhoneMockup = memo(function AndroidPhoneMockup() {
  return (
    <div className="w-full relative">
      <div aria-hidden="true" className="absolute -right-[2px] top-[54px] w-[2px] h-5 rounded-r bg-slate-500" />
      <div aria-hidden="true" className="absolute -right-[2px] top-[82px] w-[2px] h-8 rounded-r bg-slate-500" />

      <div className="rounded-[24px] p-[1.5px] bg-gradient-to-b from-slate-300 via-slate-500 to-slate-700 shadow-[0_20px_38px_-10px_rgba(15,23,42,0.3)]">
        <div className="rounded-[22.5px] bg-[#080c14] p-[3px]">
          <div className="rounded-[19.5px] overflow-hidden bg-white relative select-none">
            <div className="bg-white px-3 pt-1.5 pb-1 flex items-center justify-between text-[7.5px] font-bold text-slate-900">
              <span>6:17</span>
              <span className="w-7 h-[6px] rounded-full bg-[#080c14]" />
              <div className="flex items-center gap-1 text-slate-800">
                <Wifi className="w-2.5 h-2.5" />
                <BatteryFull className="w-2.5 h-2.5" />
              </div>
            </div>

            <div className="relative bg-slate-50">
              <picture>
                <source srcSet="/assets/quizora-mobile-screen.webp" type="image/webp" />
                <img
                  src="/assets/quizora-mobile-screen.png"
                  alt="Quizora mobile assessment interface"
                  width={554}
                  height={1064}
                  decoding="async"
                  loading="eager"
                  referrerPolicy="no-referrer"
                  className="w-full h-auto block"
                />
              </picture>
            </div>

            <div className="bg-white pt-1 pb-1.5 flex justify-center">
              <span className="w-10 h-[2.5px] rounded-full bg-slate-800/80" />
            </div>
          </div>
        </div>
      </div>
    </div>
  );
});

const DEVICE_TABS = [
  { id: 'desktop', label: 'Admin Dashboard', icon: Monitor },
  { id: 'laptop', label: 'Website Features', icon: Laptop },
  { id: 'mobile', label: 'Mobile App', icon: Smartphone },
];

export default function HeroDeviceShowcase() {
  const isTabletOrDesktop = useIsTabletOrDesktop();
  const [activeDevice, setActiveDevice] = useState('desktop');

  return (
    <div className="relative w-full">
      {/* Zero-Cost CSS Studio Glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -inset-4 bg-[radial-gradient(circle_at_55%_48%,rgba(186,230,253,0.45),rgba(199,210,254,0.2)_58%,transparent_76%)]"
      />

      {!isTabletOrDesktop ? (
        <div className="relative space-y-3.5 animate-hero-enter">
          <div className="flex items-center gap-1 p-1 bg-white/95 border border-slate-200 rounded-xl shadow-sm">
            {DEVICE_TABS.map((tab) => {
              const Icon = tab.icon;
              const isActive = activeDevice === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveDevice(tab.id)}
                  className={`flex-1 flex items-center justify-center gap-1.5 px-2 py-2 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 ${
                    isActive
                      ? 'bg-brand-600 text-white shadow-sm'
                      : 'text-slate-600 hover:text-slate-900'
                  }`}
                >
                  <Icon className="w-3.5 h-3.5 shrink-0" />
                  <span>{tab.label}</span>
                </button>
              );
            })}
          </div>

          <div className="flex justify-center pt-1">
            {activeDevice === 'desktop' && (
              <div className="w-full max-w-[460px]">
                <DesktopMonitorMockup />
              </div>
            )}
            {activeDevice === 'laptop' && (
              <div className="w-full max-w-[430px]">
                <LaptopMockup />
              </div>
            )}
            {activeDevice === 'mobile' && (
              <div className="w-[186px]">
                <AndroidPhoneMockup />
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="relative w-full max-w-[660px] mx-auto pb-3">
          <svg
            aria-hidden="true"
            viewBox="0 0 640 460"
            className="pointer-events-none absolute -inset-4 w-[108%] h-[108%] opacity-70"
          >
            <ellipse
              cx="330"
              cy="235"
              rx="270"
              ry="165"
              fill="none"
              stroke="#ffffff"
              strokeWidth="2.5"
              transform="rotate(-12 330 235)"
            />
            <ellipse
              cx="340"
              cy="245"
              rx="225"
              ry="132"
              fill="none"
              stroke="#bae6fd"
              strokeOpacity="0.6"
              strokeWidth="1.5"
              transform="rotate(8 340 245)"
            />
          </svg>

          {/* Desktop Monitor */}
          <div className="relative z-10 w-[84%] ml-auto mr-3 animate-hero-enter">
            <div className="device-card-lift">
              <DesktopMonitorMockup />
            </div>
          </div>

          {/* Unified Metallic Laptop */}
          <div className="relative z-20 w-[60%] -mt-[100px] lg:-mt-[108px] ml-0 animate-hero-enter-delay-1">
            <div className="device-card-lift">
              <LaptopMockup />
            </div>
          </div>

          {/* Edge-to-Edge Android Smartphone */}
          <div className="absolute right-0 bottom-1 z-30 w-[27%] min-w-[148px] max-w-[172px] animate-hero-enter-delay-2">
            <div className="device-card-lift">
              <AndroidPhoneMockup />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
