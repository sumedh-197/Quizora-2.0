import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import PublicLayout from './components/layouts/PublicLayout';
import AdminLayout from './components/layouts/AdminLayout';
import AdminRoute from './components/guards/AdminRoute';
import StudentLayout from './components/layouts/StudentLayout';
import StudentRoute from './components/guards/StudentRoute';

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
import StudentLoginPage from './pages/public/StudentLoginPage';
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

// Student Pages
import StudentDashboardPage from './pages/student/StudentDashboardPage';
import AssignedTestsPage from './pages/student/AssignedTestsPage';
import StudentTakeTestPage from './pages/student/StudentTakeTestPage';
import StudentResultsPage from './pages/student/StudentResultsPage';
import StudentComplaintsPage from './pages/student/StudentComplaintsPage';
import StudentComplaintDetailPage from './pages/student/StudentComplaintDetailPage';
import StudentFeedbackPage from './pages/student/StudentFeedbackPage';
import StudentAnnouncementsPage from './pages/student/StudentAnnouncementsPage';
import StudentProfilePage from './pages/student/StudentProfilePage';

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
        <Route path="/login/student" element={<StudentLoginPage />} />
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

      {/* Student Portal (Guarded) */}
      <Route
        path="/student"
        element={
          <StudentRoute>
            <StudentLayout />
          </StudentRoute>
        }
      >
        <Route index element={<StudentDashboardPage />} />
        <Route path="dashboard" element={<StudentDashboardPage />} />
        <Route path="tests" element={<AssignedTestsPage />} />
        <Route path="tests/:testId/take" element={<StudentTakeTestPage />} />
        <Route path="tests/:testId/attempt" element={<StudentTakeTestPage />} />
        <Route path="take-test/:testId" element={<StudentTakeTestPage />} />
        <Route path="results" element={<StudentResultsPage />} />
        <Route path="complaints" element={<StudentComplaintsPage />} />
        <Route path="complaints/:id" element={<StudentComplaintDetailPage />} />
        <Route path="feedback" element={<StudentFeedbackPage />} />
        <Route path="announcements" element={<StudentAnnouncementsPage />} />
        <Route path="profile" element={<StudentProfilePage />} />
      </Route>

      {/* Catch-all redirect */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
