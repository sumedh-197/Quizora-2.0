import React, { Suspense, lazy } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import PublicLayout from './components/layouts/PublicLayout';
import AdminRoute from './components/guards/AdminRoute';
import HomePage from './pages/public/HomePage';
import FeaturesPage from './pages/public/FeaturesPage';

// Lazy-loaded Public Pages
const HowItWorksPage = lazy(() => import('./pages/public/HowItWorksPage'));
const FaqPage = lazy(() => import('./pages/public/FaqPage'));
const AboutPage = lazy(() => import('./pages/public/AboutPage'));
const AboutDatabasePage = lazy(() => import('./pages/public/AboutDatabasePage'));
const ContactPage = lazy(() => import('./pages/public/ContactPage'));
const PrivacyPolicyPage = lazy(() => import('./pages/public/PrivacyPolicyPage'));
const TermsPage = lazy(() => import('./pages/public/TermsPage'));
const AppDownloadPage = lazy(() => import('./pages/public/AppDownloadPage'));
const LoginPage = lazy(() => import('./pages/public/LoginPage'));
const AdminLoginPage = lazy(() => import('./pages/public/AdminLoginPage'));
const StudentRegisterPage = lazy(() => import('./pages/public/StudentRegisterPage'));
const ForgotPasswordPage = lazy(() => import('./pages/public/ForgotPasswordPage'));

// Lazy-loaded Admin Layout & Pages
const AdminLayout = lazy(() => import('./components/layouts/AdminLayout'));
const AdminDashboardPage = lazy(() => import('./pages/admin/AdminDashboardPage'));
const StudentsPage = lazy(() => import('./pages/admin/StudentsPage'));
const StudentApprovalsPage = lazy(() => import('./pages/admin/StudentApprovalsPage'));
const ProfileRequestsPage = lazy(() => import('./pages/admin/ProfileRequestsPage'));
const ClassesPage = lazy(() => import('./pages/admin/ClassesPage'));
const GroupsPage = lazy(() => import('./pages/admin/GroupsPage'));
const PromotionsPage = lazy(() => import('./pages/admin/PromotionsPage'));
const TestsPage = lazy(() => import('./pages/admin/TestsPage'));
const QuestionBankPage = lazy(() => import('./pages/admin/QuestionBankPage'));
const TestAssignmentsPage = lazy(() => import('./pages/admin/TestAssignmentsPage'));
const ResultsPage = lazy(() => import('./pages/admin/ResultsPage'));
const ComplaintsInboxPage = lazy(() => import('./pages/admin/ComplaintsInboxPage'));
const ComplaintDetailPage = lazy(() => import('./pages/admin/ComplaintDetailPage'));
const FeedbackPage = lazy(() => import('./pages/admin/FeedbackPage'));
const AnnouncementsPage = lazy(() => import('./pages/admin/AnnouncementsPage'));
const HelpContentPage = lazy(() => import('./pages/admin/HelpContentPage'));
const AdminSettingsPage = lazy(() => import('./pages/admin/AdminSettingsPage'));

function RouteLoader() {
  return (
    <div className="min-h-[50vh] flex items-center justify-center">
      <div className="w-7 h-7 border-[3px] border-brand-600 border-t-transparent rounded-full animate-spin" />
    </div>
  );
}

export default function App() {
  return (
    <Suspense fallback={<RouteLoader />}>
      <Routes>
        {/* Public Routes */}
        <Route element={<PublicLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/features" element={<FeaturesPage />} />
          <Route path="/how-it-works" element={<HowItWorksPage />} />
          <Route path="/faq" element={<FaqPage />} />
          <Route path="/about" element={<AboutPage />} />
          <Route path="/about-database" element={<AboutDatabasePage />} />
          <Route path="/contact" element={<ContactPage />} />
          <Route path="/privacy" element={<PrivacyPolicyPage />} />
          <Route path="/terms" element={<TermsPage />} />
          <Route path="/app" element={<AppDownloadPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/login/admin" element={<AdminLoginPage />} />
          <Route path="/register" element={<StudentRegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        </Route>

        {/* Admin Portal (Guarded) */}
        <Route
          path="/admin"
          element={
            <AdminRoute>
              <AdminLayout />
            </AdminRoute>
          }
        >
          <Route index element={<AdminDashboardPage />} />
          <Route path="dashboard" element={<AdminDashboardPage />} />
          <Route path="students" element={<StudentsPage />} />
          <Route path="approvals" element={<StudentApprovalsPage />} />
          <Route path="profile-requests" element={<ProfileRequestsPage />} />
          <Route path="classes" element={<ClassesPage />} />
          <Route path="groups" element={<GroupsPage />} />
          <Route path="promotions" element={<PromotionsPage />} />
          <Route path="tests" element={<TestsPage />} />
          <Route path="tests/:testId/questions" element={<QuestionBankPage />} />
          <Route path="tests/:testId/assign" element={<TestAssignmentsPage />} />
          <Route path="tests/:testId/results" element={<ResultsPage />} />
          <Route path="results" element={<ResultsPage />} />
          <Route path="complaints" element={<ComplaintsInboxPage />} />
          <Route path="complaints/:id" element={<ComplaintDetailPage />} />
          <Route path="feedback" element={<FeedbackPage />} />
          <Route path="announcements" element={<AnnouncementsPage />} />
          <Route path="help" element={<HelpContentPage />} />
          <Route path="settings" element={<AdminSettingsPage />} />
        </Route>

        {/* Catch-all redirect */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}
