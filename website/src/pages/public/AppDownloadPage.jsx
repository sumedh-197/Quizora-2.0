import React, { useEffect, useState } from 'react';
import { 
  Smartphone, 
  Download, 
  CheckCircle2, 
  AlertCircle, 
  ShieldCheck, 
  Sparkles, 
  Bell, 
  Lock,
  Loader2
} from 'lucide-react';
import Button from '../../components/common/Button';
import Badge from '../../components/common/Badge';
import { publicApi } from '../../services/api/public';

export default function AppDownloadPage() {
  const [versionInfo, setVersionInfo] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    publicApi.getAppVersion('android')
      .then((data) => {
        setVersionInfo(data?.version || data);
      })
      .catch(() => {
        setVersionInfo({
          latest_version: '2.0.0',
          min_version: '2.0.0',
          apk_url: 'https://infinity-test.gt.tc/Quizora/backend/downloads/quizora-v2.0.apk',
          release_notes: 'Initial production release with Java/Retrofit synchronization, FCM push notifications, and PIN security.',
        });
      })
      .finally(() => setLoading(false));
  }, []);

  const features = [
    'Native Android Java performance optimized for mobile viewports',
    'Offline-tolerant submission caching with reconnection replay',
    'Real-time push notifications via Firebase Cloud Messaging',
    'Quick biometric / 4-6 digit account security PIN login',
    'Multi-image screenshot attachments directly from Android gallery',
    'Instant session integrity verification and single-device compliance',
  ];

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-12">
      {/* Header */}
      <div className="text-center space-y-3 max-w-2xl mx-auto">
        <Badge variant="blue">Native Android Client</Badge>
        <h1 className="text-4xl font-extrabold text-slate-900 tracking-tight">
          Download Quizora 2.0 for Android
        </h1>
        <p className="text-slate-600 text-sm leading-relaxed">
          Take assessments on the go, receive instantaneous push announcements, and file support tickets from your physical phone or tablet.
        </p>
      </div>

      {/* Main Download Card */}
      <div className="bg-white rounded-3xl p-8 sm:p-12 border border-slate-200/90 shadow-xl grid grid-cols-1 md:grid-cols-2 gap-10 items-center">
        {/* Left specs */}
        <div className="space-y-6">
          <div className="flex items-center gap-3">
            <div className="w-14 h-14 rounded-2xl bg-gradient-to-tr from-brand-600 to-indigo-600 text-white flex items-center justify-center shadow-lg shadow-brand-500/25">
              <Smartphone className="w-8 h-8" />
            </div>
            <div>
              <h2 className="text-xl font-bold text-slate-900">Quizora 2.0 APK</h2>
              <p className="text-xs text-slate-500">Package: <code className="text-brand-600 font-semibold">com.quizora.app</code></p>
            </div>
          </div>

          <div className="space-y-3 text-xs text-slate-600">
            {features.map((feat, i) => (
              <div key={i} className="flex items-start gap-2.5">
                <CheckCircle2 className="w-4 h-4 text-emerald-500 shrink-0 mt-0.5" />
                <span>{feat}</span>
              </div>
            ))}
          </div>

          {/* Release info pill */}
          <div className="p-4 bg-slate-50 rounded-xl border border-slate-200 text-xs space-y-1.5">
            <div className="flex items-center justify-between text-slate-700 font-semibold">
              <span>Target Platform:</span>
              <span className="text-slate-900">Android 8.0+ (API 26+)</span>
            </div>
            <div className="flex items-center justify-between text-slate-700 font-semibold">
              <span>Latest Version:</span>
              <span className="text-brand-600 font-bold">{versionInfo?.latest_version || '2.0.0'}</span>
            </div>
            {versionInfo?.release_notes && (
              <div className="pt-2 border-t border-slate-200 text-slate-500">
                <span className="font-semibold text-slate-700">Release Notes:</span> {versionInfo.release_notes}
              </div>
            )}
          </div>

          <div className="pt-2">
            <a
              href={versionInfo?.apk_url || 'https://infinity-test.gt.tc/Quizora/backend/downloads/quizora-v2.0.apk'}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-block w-full sm:w-auto"
            >
              <Button
                size="lg"
                variant="primary"
                icon={Download}
                className="w-full sm:w-auto shadow-lg shadow-brand-500/25"
              >
                Download Official APK ({versionInfo?.latest_version || 'v2.0'})
              </Button>
            </a>
          </div>
        </div>

        {/* Right Installation Guide */}
        <div className="bg-slate-900 text-white rounded-2xl p-6 sm:p-8 space-y-6 border border-slate-800">
          <div className="flex items-center gap-2">
            <ShieldCheck className="w-5 h-5 text-emerald-400" />
            <h3 className="font-bold text-base text-white">Installation Instructions</h3>
          </div>

          <div className="space-y-4 text-xs text-slate-300">
            <div className="flex gap-3">
              <span className="w-5 h-5 rounded-full bg-slate-800 text-brand-300 font-bold flex items-center justify-center shrink-0">1</span>
              <div>
                <p className="font-semibold text-white">Download APK File</p>
                <p className="text-slate-400 mt-0.5">Click the download button to transfer the file to your Android phone.</p>
              </div>
            </div>

            <div className="flex gap-3">
              <span className="w-5 h-5 rounded-full bg-slate-800 text-brand-300 font-bold flex items-center justify-center shrink-0">2</span>
              <div>
                <p className="font-semibold text-white">Allow Unknown Sources</p>
                <p className="text-slate-400 mt-0.5">When prompted by Android Package Installer, enable "Install Unknown Apps" for your browser.</p>
              </div>
            </div>

            <div className="flex gap-3">
              <span className="w-5 h-5 rounded-full bg-slate-800 text-brand-300 font-bold flex items-center justify-center shrink-0">3</span>
              <div>
                <p className="font-semibold text-white">Open & Sign In</p>
                <p className="text-slate-400 mt-0.5">Launch Quizora 2.0, enter your student credentials, and configure your security PIN for seamless future access.</p>
              </div>
            </div>
          </div>

          <div className="p-3 bg-slate-800/80 rounded-xl border border-slate-700/80 flex items-start gap-2.5 text-[11px] text-slate-400">
            <AlertCircle className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
            <span>
              The application connects directly to <code className="text-indigo-300">https://infinity-test.gt.tc/Quizora/backend/</code>. No third-party servers are involved.
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}
