import { apiRequest } from './client';

export const studentApi = {
  // Dashboard & Metrics
  getDashboard() {
    return apiRequest('api/student/dashboard.php');
  },

  // Assigned Tests
  getTests() {
    return apiRequest('api/student/tests.php');
  },
  getTestDetails(testId) {
    return apiRequest('api/student/test_details.php', {
      params: { id: testId },
    });
  },

  // Test Attempting Flow
  startAttempt(testId) {
    return apiRequest('api/attempts/start.php', {
      method: 'POST',
      body: { test_id: testId },
    });
  },
  saveAnswer({ attemptId, questionId, selectedOptionId, selectedOptionIds }) {
    const optionIds = Array.isArray(selectedOptionIds)
      ? selectedOptionIds
      : (selectedOptionId !== undefined && selectedOptionId !== null ? [selectedOptionId] : []);
    return apiRequest('api/attempts/save_answer.php', {
      method: 'POST',
      body: {
        attempt_id: attemptId,
        question_id: questionId,
        selected_option_ids: optionIds,
        selected_option_id: selectedOptionId ?? (optionIds[0] ?? null),
      },
    });
  },
  submitAttempt({ attemptId, answers = {} }) {
    return apiRequest('api/attempts/submit.php', {
      method: 'POST',
      body: {
        attempt_id: attemptId,
        answers,
      },
    });
  },

  // History & Results
  getHistory() {
    return apiRequest('api/student/history.php');
  },
  getResultView(attemptId) {
    return apiRequest('api/results/view.php', {
      params: { attempt_id: attemptId },
    });
  },

  // Profile Management
  getProfile() {
    return apiRequest('api/student/profile.php');
  },
  updateProfile(profileData) {
    return apiRequest('api/student/profile.php', {
      method: 'POST',
      body: profileData,
    });
  },
  getProfileRequests() {
    return apiRequest('api/student/profile_request.php');
  },
  submitProfileRequest({ targetClassId, requestedChanges, reason }) {
    const changes = requestedChanges || (targetClassId ? { class_id: targetClassId } : {});
    return apiRequest('api/student/profile_request.php', {
      method: 'POST',
      body: {
        target_class_id: targetClassId,
        requested_changes: changes,
        reason,
      },
    });
  },

  // Notifications
  getNotifications() {
    return apiRequest('api/student/notifications.php');
  },
  markNotificationRead(notificationId) {
    return apiRequest('api/student/notifications/read.php', {
      method: 'POST',
      body: { notification_id: notificationId },
    });
  },

  // Student Feedback
  submitFeedback({ category, rating, message }) {
    return apiRequest('api/student/feedback.php', {
      method: 'POST',
      body: { category, rating, message },
    });
  },

  // Complaints / Support Tickets
  getComplaints() {
    return apiRequest('api/complaints/list.php');
  },
  getComplaintDetails(id) {
    return apiRequest('api/complaints/details.php', {
      params: { id },
    });
  },
  createComplaint({ title, subject, description, category, priority = 'NORMAL', attachment_url = '', attachment_urls = [] }) {
    const finalTitle = title || subject || 'Support Request';
    const categoryMap = {
      'EXAMINATION': 'ASSESSMENT',
      'EXAM': 'ASSESSMENT',
      'TEST': 'ASSESSMENT',
      'ACCOUNT': 'ACCOUNT_PROFILE',
      'PROFILE': 'ACCOUNT_PROFILE',
      'TECHNICAL': 'TECHNICAL',
      'RESULTS': 'RESULTS',
      'LOGIN_OTP': 'LOGIN_OTP',
      'OTHER': 'OTHER'
    };
    const mappedCategory = categoryMap[category] || category || 'OTHER';
    const finalAttachmentUrls = Array.isArray(attachment_urls) && attachment_urls.length > 0
      ? attachment_urls
      : (attachment_url ? [attachment_url] : []);

    return apiRequest('api/complaints/create.php', {
      method: 'POST',
      body: {
        title: finalTitle,
        subject: finalTitle,
        description,
        category: mappedCategory,
        priority,
        attachment_url: finalAttachmentUrls.join(','),
        attachment_urls: finalAttachmentUrls,
      },
    });
  },
  replyComplaint({ complaintId, message, attachment_url = '' }) {
    return apiRequest('api/complaints/reply.php', {
      method: 'POST',
      body: {
        complaint_id: complaintId,
        message,
        attachment_url,
      },
    });
  },
  uploadAttachment(file) {
    const formData = new FormData();
    formData.append('file', file);
    return apiRequest('api/complaints/upload.php', {
      method: 'POST',
      body: formData,
      isFormData: true,
    });
  },
};
