import React, { useEffect, useState } from 'react';
import { Smartphone, Download, CheckCircle2, ShieldCheck } from 'lucide-react';
import Button from '../../components/common/Button';
import { publicApi } from '../../services/api/public';
import { APP_CONFIG } from '../../services/api/config';

const APK_DOWNLOAD_PATH = APP_CONFIG.apkDownloadPath;
const APK_FILENAME = APP_CONFIG.apkFilename;

export default function AppDownloadPage() {
  const [versionInfo, setVersionInfo] = useState(null);

  useEffect(() => {
    publicApi
      .getAppVersion('android')
      .then((res) => {
        if (res?.version) setVersionInfo(res.version);
      })
      .catch(() => {});
  }, []);

  const features = [
    'Native Android Java performance optimized for mobile viewports',
    'Offline-tolerant submission caching with reconnection replay',
    'Real-time push notifications via Firebase Cloud Messaging',
    'Quick biometric and 4–6 digit account security PIN login',
    'Multi-image screenshot attachments directly from Android gallery',
    'Instant session integrity verification and single-device compliance',
  ];

  const steps = [
    {
      num: '1',
      title: 'Download APK File',
      desc: 'Click the download button to transfer the official Quizora package directly to your Android phone.',
    },
    {
      num: '2',
      title: 'Allow Unknown Sources',
      desc: 'When prompted by Android Package Installer, enable "Install Unknown Apps" for your browser.',
    },
    {
      num: '3',
      title: 'Open & Sign In',
      desc: 'Launch Quizora, sign in with your registered student credentials, and set up your security PIN for quick access.',
    },
  ];

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10 lg:py-12 space-y-6 sm:space-y-8">
      {/* Compact Page Header */}
      <div className="text-center max-w-2xl mx-auto space-y-2.5">
        <div className="quizora-eyebrow-badge">
          <Smartphone className="w-3.5 h-3.5 text-brand-600 shrink-0" />
          <span>Native Android Client</span>
        </div>
        <h1 className="text-2xl sm:text-4xl font-black text-slate-900 tracking-tight text-balance">
          Download Quizora for Android
        </h1>
        <p className="text-sm text-slate-600 leading-relaxed">
          Attempt scheduled assessments, receive real-time push announcements, and track your published results from your phone or tablet.
        </p>
      </div>

      {/* Main Download Card */}
      <div className="bg-white rounded-3xl border border-slate-200/90 shadow-sm p-5 sm:p-8">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-8 items-stretch">
          {/* Left Column: APK Info + Download Action */}
          <div className="lg:col-span-7 flex flex-col justify-between gap-5">
            <div className="space-y-4">
              <div className="flex items-center gap-3.5">
                <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-brand-700 to-brand-500 text-white flex items-center justify-center shadow-md shadow-brand-600/20 shrink-0">
                  <Smartphone className="w-6 h-6" />
                </div>
                <div className="min-w-0">
                  <h2 className="text-xl sm:text-2xl font-extrabold text-slate-900 tracking-tight">
                    Quizora APK
                  </h2>
                  <p className="text-xs sm:text-sm text-slate-500 truncate">
                    Package: <span className="font-mono font-semibold text-brand-600">{APP_CONFIG.androidPackageName}</span>
                  </p>
                </div>
              </div>

              <ul className="space-y-2.5">
                {features.map((feat) => (
                  <li key={feat} className="flex items-start gap-2.5 text-xs sm:text-sm text-slate-600 leading-relaxed">
                    <CheckCircle2 className="w-4 h-4 text-emerald-500 shrink-0 mt-0.5" />
                    <span>{feat}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="space-y-4 pt-1">
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 rounded-2xl border border-slate-200 bg-slate-50/90 px-4 py-3.5 text-xs sm:text-sm">
                <div className="flex items-center justify-between sm:flex-col sm:items-start gap-1">
                  <span className="font-medium text-slate-500">Android Compatibility:</span>
                  <span className="font-bold text-slate-900 tabular-nums">{APP_CONFIG.androidCompatibility}</span>
                </div>
                <div className="flex items-center justify-between sm:flex-col sm:items-start gap-1 sm:border-l sm:border-slate-200 sm:pl-4 border-t border-slate-200/70 pt-2 sm:border-t-0 sm:pt-0">
                  <span className="font-medium text-slate-500">Latest Version:</span>
                  <span className="font-bold text-brand-600 tabular-nums">
                    {versionInfo?.latest_version || APP_CONFIG.version}
                  </span>
                </div>
              </div>

              <div>
                <a
                  href={APK_DOWNLOAD_PATH}
                  download={APK_FILENAME}
                  className="inline-flex w-full sm:w-auto"
                >
                  <Button
                    variant="primary"
                    size="lg"
                    icon={Download}
                    className="w-full sm:w-auto shadow-md shadow-brand-600/20"
                  >
                    Download Official APK
                  </Button>
                </a>
              </div>
            </div>
          </div>

          {/* Right Column: Balanced Installation Instructions */}
          <div className="lg:col-span-5 bg-navy-950 text-white rounded-2xl p-5 sm:p-7 flex flex-col justify-between">
            <div className="space-y-5">
              <div className="flex items-center gap-2.5 pb-3.5 border-b border-slate-800/90">
                <ShieldCheck className="w-5 h-5 text-emerald-400 shrink-0" />
                <h3 className="text-base sm:text-lg font-bold tracking-tight">Installation Instructions</h3>
              </div>

              <div className="space-y-5">
                {steps.map((s) => (
                  <div key={s.num} className="flex items-start gap-3">
                    <span className="w-7 h-7 rounded-full bg-brand-600/30 border border-brand-500/40 text-brand-300 text-xs font-bold flex items-center justify-center shrink-0 mt-0.5 tabular-nums">
                      {s.num}
                    </span>
                    <div className="space-y-1">
                      <h4 className="text-sm font-bold text-white">{s.title}</h4>
                      <p className="text-xs sm:text-[13px] text-slate-300/90 leading-relaxed">{s.desc}</p>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="mt-6 pt-4 border-t border-slate-800/90 text-[11px] text-slate-400 leading-relaxed">
              Verified official distribution for registered institutional candidates using the {APP_CONFIG.appName} mobile client.
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
