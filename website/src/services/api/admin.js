import { apiRequest } from './client';

export const adminApi = {
  // Dashboard & Metrics
  getDashboard() {
    return apiRequest('api/admin/dashboard.php');
  },

  // Admin Profile
  getProfile() {
    return apiRequest('api/admin/profile.php');
  },
  updateProfile(profileData) {
    return apiRequest('api/admin/profile.php', {
      method: 'POST',
      body: profileData,
    });
  },

  // Student Directory & Status
  getStudents(params = {}) {
    return apiRequest('api/admin/students.php', { params });
  },
  approveStudent(userId) {
    return apiRequest('api/admin/approve_student.php', {
      method: 'POST',
      body: { user_id: userId },
    });
  },
  rejectStudent(userId, rejectionReason) {
    return apiRequest('api/admin/reject_student.php', {
      method: 'POST',
      body: { user_id: userId, rejection_reason: rejectionReason },
    });
  },
  setStudentStatus(userId, status) {
    return apiRequest('api/admin/student_status.php', {
      method: 'POST',
      body: { user_id: userId, status },
    });
  },
  promoteStudents({ studentIds, targetClassId, remarks = '' }) {
    return apiRequest('api/admin/students/promote.php', {
      method: 'POST',
      body: {
        student_ids: studentIds,
        target_class_id: targetClassId,
        remarks,
        academic_year_note: remarks,
      },
    });
  },
  getPromotionHistory() {
    return apiRequest('api/admin/students/promotion_history.php');
  },

  // Classes
  getClasses() {
    return apiRequest('api/classes.php', { requiresAuth: false });
  },
  createClass(classData) {
    return apiRequest('api/admin/classes.php', {
      method: 'POST',
      body: classData,
    });
  },

  // Groups
  getGroups() {
    return apiRequest('api/admin/groups.php');
  },
  createGroup(groupData) {
    return apiRequest('api/admin/groups.php', {
      method: 'POST',
      body: groupData,
    });
  },
  deleteGroup(groupId) {
    return apiRequest('api/admin/groups/delete.php', {
      method: 'POST',
      body: { group_id: groupId },
    });
  },
  getGroupMembers(groupId) {
    return apiRequest('api/admin/groups/members.php', {
      params: { group_id: groupId },
    });
  },
  updateGroupMembers({ groupId, studentIds, action }) {
    return apiRequest('api/admin/groups/members.php', {
      method: 'POST',
      body: {
        group_id: groupId,
        student_ids: studentIds,
        action, // 'ADD' or 'REMOVE'
      },
    });
  },

  // Profile Requests
  getProfileRequests(status = '') {
    return apiRequest('api/admin/profile_requests.php', {
      params: status ? { status } : {},
    });
  },
  reviewProfileRequest({ requestId, action, remarks = '' }) {
    return apiRequest('api/admin/profile_requests/review.php', {
      method: 'POST',
      body: {
        request_id: requestId,
        action, // 'APPROVE' or 'REJECT'
        remarks,
        rejection_reason: remarks,
      },
    });
  },

  // Tests
  getTests() {
    return apiRequest('api/admin/tests.php');
  },
  createTest(testData) {
    return apiRequest('api/admin/tests/create.php', {
      method: 'POST',
      body: testData,
    });
  },
  updateTest(testData) {
    return apiRequest('api/admin/tests/update.php', {
      method: 'POST',
      body: testData,
    });
  },
  deleteTest(testId) {
    return apiRequest('api/admin/tests/delete.php', {
      method: 'POST',
      body: { test_id: testId },
    });
  },
  publishTest(testId, publish) {
    return apiRequest('api/admin/tests/publish.php', {
      method: 'POST',
      body: { test_id: testId, publish: !!publish },
    });
  },

  // Questions
  getTestQuestions(testId) {
    return apiRequest('api/admin/tests/questions.php', {
      params: { test_id: testId },
    });
  },
  addQuestion(questionData) {
    return apiRequest('api/admin/tests/questions/add.php', {
      method: 'POST',
      body: questionData,
    });
  },
  updateQuestion(questionData) {
    return apiRequest('api/admin/tests/questions/update.php', {
      method: 'POST',
      body: questionData,
    });
  },
  deleteQuestion(questionId) {
    return apiRequest('api/admin/tests/questions/delete.php', {
      method: 'POST',
      body: { question_id: questionId },
    });
  },

  // Assignments
  getTestAssignments(testId) {
    return apiRequest('api/admin/tests/assignments.php', {
      params: { test_id: testId },
    });
  },
  assignTest({ testId, assignedClasses = [], assignedGroups = [], studentIds = [], classId = 0, groupId = 0 }) {
    const finalClassId = classId || (assignedClasses.length > 0 ? assignedClasses[0] : 0);
    const finalGroupId = groupId || (assignedGroups.length > 0 ? assignedGroups[0] : 0);
    return apiRequest('api/admin/tests/assign.php', {
      method: 'POST',
      body: {
        test_id: testId,
        assigned_classes: assignedClasses,
        assigned_groups: assignedGroups,
        class_id: finalClassId,
        group_id: finalGroupId,
        student_ids: studentIds,
      },
    });
  },

  // Attempts & Results
  getTestAttempts(testId) {
    return apiRequest('api/admin/tests/attempts.php', {
      params: { test_id: testId },
    });
  },
  publishResults(testId, publish) {
    return apiRequest('api/admin/tests/publish_results.php', {
      method: 'POST',
      body: { test_id: testId, publish: !!publish },
    });
  },

  // Complaints / Helpdesk
  getComplaints(params = {}) {
    return apiRequest('api/admin/complaints.php', { params });
  },
  getComplaintDetails(id) {
    return apiRequest('api/complaints/details.php', {
      params: { id },
    });
  },
  replyComplaint({ complaintId, message, attachments = [] }) {
    return apiRequest('api/admin/complaints/reply.php', {
      method: 'POST',
      body: {
        complaint_id: complaintId,
        message,
        attachments: Array.isArray(attachments) ? attachments.join(',') : attachments,
      },
    });
  },
  updateComplaintStatus({ complaintId, status }) {
    return apiRequest('api/admin/complaints/status.php', {
      method: 'POST',
      body: {
        complaint_id: complaintId,
        status, // 'OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'
      },
    });
  },

  // Feedback
  getFeedback(status = '') {
    return apiRequest('api/admin/feedback.php', {
      params: status ? { status } : {},
    });
  },
  resolveFeedback({ feedbackId, adminReply, status = 'RESOLVED' }) {
    return apiRequest('api/admin/feedback/resolve.php', {
      method: 'POST',
      body: {
        feedback_id: feedbackId,
        admin_reply: adminReply,
        status,
      },
    });
  },

  // Notifications & Announcements
  broadcastNotification(notificationData) {
    return apiRequest('api/admin/notifications/broadcast.php', {
      method: 'POST',
      body: notificationData,
    });
  },

  // Help Management
  getHelpFaqs() {
    return apiRequest('api/admin/help/faqs.php');
  },
  getHelpCategories() {
    return apiRequest('api/admin/help/categories.php');
  },
  getHelpArticles() {
    return apiRequest('api/admin/help/articles.php');
  },
};
