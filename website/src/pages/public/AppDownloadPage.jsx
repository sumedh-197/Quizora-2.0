import React, { useEffect, useState } from 'react';
import { Smartphone, Download, CheckCircle2, ShieldCheck, Info } from 'lucide-react';
import Button from '../../components/common/Button';
import { publicApi } from '../../services/api/public';

const APK_DOWNLOAD_PATH = '/downloads/Quizora-v2.0.apk';
const APK_FILENAME = 'Quizora-v2.0.apk';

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
    'Quick biometric / 4-6 digit account security PIN login',
    'Multi-image screenshot attachments directly from Android gallery',
    'Instant session integrity verification and single-device compliance',
  ];

  const steps = [
    {
      num: '1',
      title: 'Download APK File',
      desc: 'Click the download button to transfer the file to your Android phone.',
    },
    {
      num: '2',
      title: 'Allow Unknown Sources',
      desc: 'When prompted by Android Package Installer, enable "Install Unknown Apps" for your browser.',
    },
    {
      num: '3',
      title: 'Open & Sign In',
      desc: 'Launch Quizora 2.0, enter your student credentials, and configure your security PIN for seamless future access.',
    },
  ];

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-12 sm:py-16 space-y-10">
      {/* Page Header */}
      <div className="text-center max-w-2xl mx-auto space-y-4">
        <div className="inline-flex items-center px-3.5 py-1 rounded-full bg-brand-50 border border-brand-200 text-brand-700 text-xs font-semibold">
          Native Android Client
        </div>
        <h1 className="text-3xl sm:text-5xl font-black text-slate-900 tracking-tight">
          Download Quizora 2.0 for Android
        </h1>
        <p className="text-sm sm:text-base text-slate-600 leading-relaxed">
          Take assessments on the go, receive instantaneous push announcements, and file support tickets from your physical phone or tablet.
        </p>
      </div>

      {/* Main Download Card */}
      <div className="bg-white rounded-3xl border border-slate-200/90 shadow-sm p-6 sm:p-10">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
          {/* Left Column */}
          <div className="lg:col-span-7 space-y-6">
            <div className="flex items-center gap-4">
              <div className="w-14 h-14 rounded-2xl bg-brand-600 text-white flex items-center justify-center shadow-lg shadow-brand-600/25 shrink-0">
                <Smartphone className="w-7 h-7" />
              </div>
              <div>
                <h2 className="text-2xl font-extrabold text-slate-900">Quizora 2.0 APK</h2>
                <p className="text-sm text-slate-500">
                  Package: <span className="font-mono font-semibold text-brand-600">com.quizora.app</span>
                </p>
              </div>
            </div>

            <ul className="space-y-3">
              {features.map((feat) => (
                <li key={feat} className="flex items-start gap-2.5 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-emerald-500 shrink-0 mt-0.5" />
                  <span>{feat}</span>
                </li>
              ))}
            </ul>

            <div className="rounded-2xl border border-slate-200 bg-slate-50/70 p-4 space-y-2 text-sm">
              <div className="flex items-center justify-between">
                <span className="font-medium text-slate-600">Target Platform:</span>
                <span className="font-bold text-slate-900">Android 8.0+ (API 26+)</span>
              </div>
              <div className="flex items-center justify-between">
                <span className="font-medium text-slate-600">Latest Version:</span>
                <span className="font-bold text-brand-600">{versionInfo?.latest_version || '2.0.0'}</span>
              </div>
            </div>

            <div>
              <a
                href={APK_DOWNLOAD_PATH}
                download={APK_FILENAME}
                className="inline-block"
              >
                <Button variant="primary" size="lg" icon={Download}>
                  Download Official APK (v2.0)
                </Button>
              </a>
            </div>
          </div>

          {/* Right Column: Installation Instructions */}
          <div className="lg:col-span-5 bg-navy-950 text-white rounded-2xl p-6 sm:p-7 space-y-6">
            <div className="flex items-center gap-2.5">
              <ShieldCheck className="w-5 h-5 text-emerald-400 shrink-0" />
              <h3 className="text-lg font-bold">Installation Instructions</h3>
            </div>

            <div className="space-y-5">
              {steps.map((s) => (
                <div key={s.num} className="flex items-start gap-3.5">
                  <span className="w-6 h-6 rounded-full bg-brand-600/30 border border-brand-500/40 text-brand-300 text-xs font-bold flex items-center justify-center shrink-0 mt-0.5">
                    {s.num}
                  </span>
                  <div className="space-y-1">
                    <h4 className="text-sm font-bold text-white">{s.title}</h4>
                    <p className="text-xs text-slate-400 leading-relaxed">{s.desc}</p>
                  </div>
                </div>
              ))}
            </div>

            <div className="rounded-xl border border-slate-800 bg-slate-900/70 p-4 flex items-start gap-2.5 text-xs text-slate-400 leading-relaxed">
              <Info className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
              <p>
                The application connects directly to{' '}
                <span className="font-mono text-indigo-300">https://quizora-api-9ncl.onrender.com/</span>. No third-party servers are involved.
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
