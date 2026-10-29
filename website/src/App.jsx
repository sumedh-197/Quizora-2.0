import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import PublicLayout from './components/layouts/PublicLayout';
import AdminLayout from './components/layouts/AdminLayout';
import AdminRoute from './components/guards/AdminRoute';

// Public Pages
import HomePage from './pages/public/HomePage';
import FeaturesPage from './pages/public/FeaturesPage';
import HowItWorksPage from './pages/public/HowItWorksPage';
import FaqPage from './pages/public/FaqPage';
import AboutPage from './pages/public/AboutPage';
import ContactPage from './pages/public/ContactPage';
import PrivacyPolicyPage from './pages/public/PrivacyPolicyPage';
import TermsPage from './pages/public/TermsPage';
import AppDownloadPage from './pages/public/AppDownloadPage';
import LoginPage from './pages/public/LoginPage';
import AdminLoginPage from './pages/public/AdminLoginPage';
import StudentRegisterPage from './pages/public/StudentRegisterPage';
import ForgotPasswordPage from './pages/public/ForgotPasswordPage';

// Admin Pages
import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import StudentsPage from './pages/admin/StudentsPage';
import StudentApprovalsPage from './pages/admin/StudentApprovalsPage';
import ProfileRequestsPage from './pages/admin/ProfileRequestsPage';
import ClassesPage from './pages/admin/ClassesPage';
import GroupsPage from './pages/admin/GroupsPage';
import PromotionsPage from './pages/admin/PromotionsPage';
import TestsPage from './pages/admin/TestsPage';
import QuestionBankPage from './pages/admin/QuestionBankPage';
import TestAssignmentsPage from './pages/admin/TestAssignmentsPage';
import ResultsPage from './pages/admin/ResultsPage';
import ComplaintsInboxPage from './pages/admin/ComplaintsInboxPage';
import ComplaintDetailPage from './pages/admin/ComplaintDetailPage';
import FeedbackPage from './pages/admin/FeedbackPage';
import AnnouncementsPage from './pages/admin/AnnouncementsPage';
import HelpContentPage from './pages/admin/HelpContentPage';
import AdminSettingsPage from './pages/admin/AdminSettingsPage';

export default function App() {
  return (
    <Routes>
      {/* Public Routes */}
      <Route element={<PublicLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/features" element={<FeaturesPage />} />
        <Route path="/how-it-works" element={<HowItWorksPage />} />
        <Route path="/faq" element={<FaqPage />} />
        <Route path="/about" element={<AboutPage />} />
        <Route path="/contact" element={<ContactPage />} />
        <Route path="/privacy" element={<PrivacyPolicyPage />} />
        <Route path="/terms" element={<TermsPage />} />
        <Route path="/app" element={<AppDownloadPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/login/admin" element={<AdminLoginPage />} />
        <Route path="/login/student" element={<Navigate to="/app" replace />} />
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

      {/* Student route redirect to Android Mobile App download */}
      <Route path="/student/*" element={<Navigate to="/app" replace />} />

      {/* Catch-all redirect */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
