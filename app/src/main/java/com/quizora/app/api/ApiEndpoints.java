package com.quizora.app.api;

import com.quizora.app.models.AdminAssignmentModel;
import com.quizora.app.models.AdminDashboardModel;
import com.quizora.app.models.AdminQuestionModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.models.AppVersionModel;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.HistoryAttemptModel;
import com.quizora.app.models.LoginResponseData;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.models.ProfileRequestModel;
import com.quizora.app.models.RegistrationRequest;
import com.quizora.app.models.RegistrationResponseData;
import com.quizora.app.models.StudentDashboardModel;
import com.quizora.app.models.TestAttemptPayload;
import com.quizora.app.models.TestDetailsResponse;
import com.quizora.app.models.TestModel;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.models.UserModel;
import java.util.List;
import java.util.Map;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;

/* loaded from: classes3.dex */
public interface ApiEndpoints {
    @POST("api/admin/groups/members.php")
    Call<ApiResponse<Map<String, Object>>> addGroupMembers(@Body Map<String, Object> request);

    @POST("api/admin/tests/questions/add.php")
    Call<ApiResponse<Map<String, Object>>> addQuestion(@Body Map<String, Object> request);

    @POST("api/admin/approve_student.php")
    Call<ApiResponse<Map<String, Object>>> approveStudent(@Body Map<String, Object> request);

    @POST("api/admin/tests/assign.php")
    Call<ApiResponse<Map<String, Object>>> assignTest(@Body Map<String, Object> request);

    @POST("api/admin/notifications/broadcast.php")
    Call<ApiResponse<Map<String, Object>>> broadcastNotification(@Body Map<String, Object> request);

    @GET("api/admin/notifications/broadcast.php")
    Call<ApiResponse<Map<String, Object>>> getBroadcastHistory();

    @GET("api/admin/notifications/broadcast.php")
    Call<ApiResponse<Map<String, Object>>> getAnnouncementDetails(@retrofit2.http.Query("id") int announcementId);

    @GET("api/admin/notifications.php")
    Call<ApiResponse<Map<String, Object>>> getAdminNotifications();

    @POST("api/auth/change_password.php")
    Call<ApiResponse<Map<String, Object>>> changePassword(@Body Map<String, String> request);

    @POST("api/auth/pin_change.php")
    Call<ApiResponse<Map<String, Object>>> changePin(@Body Map<String, String> request);

    @POST("api/admin/groups.php")
    Call<ApiResponse<Map<String, Object>>> createAdminGroup(@Body Map<String, Object> request);

    @POST("api/admin/groups/delete.php")
    Call<ApiResponse<Map<String, Object>>> deleteAdminGroup(@Body Map<String, Object> request);

    @POST("api/admin/classes.php")
    Call<ApiResponse<Map<String, Object>>> createClass(@Body Map<String, Object> request);

    @POST("api/admin/classes/delete.php")
    Call<ApiResponse<Map<String, Object>>> deleteClass(@Body Map<String, Object> request);

    @POST("api/admin/tests/create.php")
    Call<ApiResponse<Map<String, Object>>> createTest(@Body Map<String, Object> request);

    @POST("api/admin/tests/questions/delete.php")
    Call<ApiResponse<Map<String, Object>>> deleteQuestion(@Body Map<String, Object> request);

    @POST("api/admin/tests/delete.php")
    Call<ApiResponse<Map<String, Object>>> deleteTest(@Body Map<String, Object> request);

    @POST("api/auth/forgot_password.php")
    Call<ApiResponse<Map<String, Object>>> forgotPassword(@Body Map<String, String> request);

    @POST("api/auth/pin_forgot.php")
    Call<ApiResponse<Map<String, Object>>> forgotPin(@Body Map<String, String> request);

    @GET("api/admin/classes.php")
    Call<ApiResponse<Map<String, List<ClassModel>>>> getAdminClasses();

    @GET("api/admin/dashboard.php")
    Call<ApiResponse<AdminDashboardModel>> getAdminDashboard();

    @GET("api/admin/feedback.php")
    Call<ApiResponse<Map<String, Object>>> getAdminFeedback(@Query("status") String status);

    @GET("api/admin/groups.php")
    Call<ApiResponse<Map<String, Object>>> getAdminGroups();

    @GET("api/admin/profile.php")
    Call<ApiResponse<Map<String, Object>>> getAdminProfile();

    @GET("api/admin/profile_requests.php")
    Call<ApiResponse<Map<String, Object>>> getAdminProfileRequests(@Query("status") String status);

    @GET("api/admin/students.php")
    Call<ApiResponse<Map<String, List<UserModel>>>> getAdminStudents(@Query("approval_status") String status, @Query("class_id") Integer classId);

    @GET("api/admin/tests.php")
    Call<ApiResponse<Map<String, List<AdminTestModel>>>> getAdminTests();

    @GET("api/admin/groups/members.php")
    Call<ApiResponse<Map<String, Object>>> getGroupMembers(@Query("group_id") int groupId);

    @GET("api/student/notifications.php")
    Call<ApiResponse<Map<String, List<NotificationModel>>>> getNotifications();

    @GET("api/student/profile_request.php")
    Call<ApiResponse<Map<String, Object>>> getProfileRequests();

    @GET("api/admin/requests.php")
    Call<ApiResponse<Map<String, Object>>> getAdminRequests(@Query("status") String status, @Query("type") String type);

    @GET("api/admin/students/promotion_history.php")
    Call<ApiResponse<Map<String, Object>>> getPromotionHistory();

    @GET("api/admin/students/promotion_history.php")
    Call<ApiResponse<Map<String, Object>>> getPromotionDetails(@Query("id") int promotionId);

    @GET("api/classes.php")
    Call<ApiResponse<Map<String, List<ClassModel>>>> getPublicClasses();

    @GET("api/db_check.php")
    Call<ApiResponse<Map<String, Object>>> checkDatabaseHealth();

    @GET("api/student/dashboard.php")
    Call<ApiResponse<StudentDashboardModel>> getStudentDashboard();

    @GET("api/student/history.php")
    Call<ApiResponse<Map<String, List<HistoryAttemptModel>>>> getStudentHistory();

    @GET("api/student/profile.php")
    Call<ApiResponse<Map<String, UserModel>>> getStudentProfile();

    @GET("api/student/test_details.php")
    Call<ApiResponse<TestDetailsResponse>> getStudentTestDetails(@Query("id") int testId);

    @GET("api/student/tests.php")
    Call<ApiResponse<Map<String, List<TestModel>>>> getStudentTests();

    @GET("api/admin/tests/assignments.php")
    Call<ApiResponse<Map<String, List<AdminAssignmentModel>>>> getTestAssignments(@Query("test_id") int testId);

    @GET("api/admin/tests/attempts.php")
    Call<ApiResponse<AdminTestAttemptsResponse>> getTestAttempts(@Query("test_id") int testId);

    @GET("api/admin/tests/questions.php")
    Call<ApiResponse<Map<String, List<AdminQuestionModel>>>> getTestQuestions(@Query("test_id") int testId);

    @GET("api/app/version.php")
    Call<ApiResponse<Map<String, AppVersionModel>>> getVersion(@Query("platform") String platform);

    @POST("api/auth/login.php")
    Call<ApiResponse<LoginResponseData>> login(@Body Map<String, String> request);

    @POST("api/auth/logout.php")
    Call<ApiResponse<Map<String, Object>>> logout();

    @POST("api/student/notifications/read.php")
    Call<ApiResponse<Void>> markNotificationRead(@Body Map<String, Object> request);

    @POST("api/admin/students/promote.php")
    Call<ApiResponse<Map<String, Object>>> promoteStudents(@Body Map<String, Object> request);

    @POST("api/admin/tests/publish_results.php")
    Call<ApiResponse<Map<String, Object>>> publishResults(@Body Map<String, Object> request);

    @POST("api/admin/tests/publish.php")
    Call<ApiResponse<Map<String, Object>>> publishTest(@Body Map<String, Object> request);

    @POST("api/auth/register.php")
    Call<ApiResponse<RegistrationResponseData>> register(@Body RegistrationRequest request);

    @POST("api/admin/reject_student.php")
    Call<ApiResponse<Map<String, Object>>> rejectStudent(@Body Map<String, Object> request);

    @POST("api/auth/resend_otp.php")
    Call<ApiResponse<Map<String, Object>>> resendOtp(@Body Map<String, String> request);

    @POST("api/auth/reset_password.php")
    Call<ApiResponse<Map<String, Object>>> resetPassword(@Body Map<String, String> request);

    @POST("api/auth/pin_reset.php")
    Call<ApiResponse<Map<String, Object>>> resetPin(@Body Map<String, String> request);

    @POST("api/admin/feedback/resolve.php")
    Call<ApiResponse<Map<String, Object>>> resolveFeedback(@Body Map<String, Object> request);

    @POST("api/admin/profile_requests/review.php")
    Call<ApiResponse<Map<String, Object>>> reviewProfileRequest(@Body Map<String, Object> request);

    @POST("api/admin/requests/review.php")
    Call<ApiResponse<Map<String, Object>>> reviewAdminRequest(@Body Map<String, Object> request);

    @POST("api/attempts/save_answer.php")
    Call<ApiResponse<Void>> saveAnswer(@Body Map<String, Object> request);

    @POST("api/auth/pin_set.php")
    Call<ApiResponse<Map<String, Object>>> setPin(@Body Map<String, String> request);

    @POST("api/admin/student_status.php")
    Call<ApiResponse<Map<String, Object>>> setStudentStatus(@Body Map<String, Object> request);

    @POST("api/attempts/start.php")
    Call<ApiResponse<TestAttemptPayload>> startAttempt(@Body Map<String, Object> request);

    @POST("api/attempts/submit.php")
    Call<ApiResponse<Map<String, Object>>> submitAttempt(@Body Map<String, Object> request);

    @POST("api/student/feedback.php")
    Call<ApiResponse<Map<String, Object>>> submitFeedback(@Body Map<String, Object> request);

    @POST("api/student/profile_request.php")
    Call<ApiResponse<Map<String, Object>>> submitProfileRequest(@Body Map<String, Object> request);

    @GET("api/student/profile_request.php")
    Call<ApiResponse<Map<String, List<ProfileRequestModel>>>> getStudentProfileRequests();

    @POST("api/student/change_email.php")
    Call<ApiResponse<Map<String, Object>>> changeEmail(@Body Map<String, Object> request);

    @POST("api/student/change_mobile.php")
    Call<ApiResponse<Map<String, Object>>> changeMobile(@Body Map<String, Object> request);

    @POST("api/admin/profile.php")
    Call<ApiResponse<Map<String, Object>>> updateAdminProfile(@Body Map<String, Object> request);

    @POST("api/admin/tests/questions/update.php")
    Call<ApiResponse<Map<String, Object>>> updateQuestion(@Body Map<String, Object> request);

    @POST("api/student/profile.php")
    Call<ApiResponse<Void>> updateStudentProfile(@Body Map<String, String> request);

    @POST("api/admin/tests/update.php")
    Call<ApiResponse<Map<String, Object>>> updateTest(@Body Map<String, Object> request);

    @POST("api/auth/verify_otp.php")
    Call<ApiResponse<Map<String, Object>>> verifyOtp(@Body Map<String, String> request);

    @POST("api/auth/pin_verify.php")
    Call<ApiResponse<Map<String, Object>>> verifyPin(@Body Map<String, String> request);

    @GET("api/auth/verify_session.php")
    Call<ApiResponse<Map<String, Object>>> verifySession();

    @GET("api/results/view.php")
    Call<ApiResponse<TestResultModel>> viewResult(@Query("attempt_id") int attemptId);

    @GET("api/results/view.php")
    Call<ApiResponse<TestResultModel>> viewResultByTest(@Query("test_id") int testId);

    @GET("api/auth/sessions.php")
    Call<ApiResponse<Map<String, Object>>> getSessions();

    @POST("api/auth/sessions.php")
    Call<ApiResponse<Map<String, Object>>> manageSessions(@Body Map<String, Object> request);

    // --- QUIZORA 2.0 SUPPORT & CHATBOT ECOSYSTEM ---
    @GET("api/help/faqs.php")
    Call<ApiResponse<Map<String, Object>>> getHelpFaqs(@Query("lang") String lang);

    @GET("api/help/categories.php")
    Call<ApiResponse<Map<String, Object>>> getHelpCategories(@Query("lang") String lang);

    @POST("api/chatbot/message.php")
    Call<ApiResponse<Map<String, Object>>> sendChatMessage(@Body Map<String, Object> request);

    @POST("api/complaints/create.php")
    Call<ApiResponse<Map<String, Object>>> createComplaint(@Body Map<String, Object> request);

    @GET("api/complaints/list.php")
    Call<ApiResponse<Map<String, Object>>> getComplaints(@Query("status") String status, @Query("search") String search);

    @GET("api/complaints/details.php")
    Call<ApiResponse<Map<String, Object>>> getComplaintDetails(@Query("id") int complaintId);

    @POST("api/complaints/reply.php")
    Call<ApiResponse<Map<String, Object>>> replyToComplaint(@Body Map<String, Object> request);

    @Multipart
    @POST("api/complaints/upload.php")
    Call<ApiResponse<Map<String, Object>>> uploadComplaintImage(
            @Part("complaint_id") RequestBody complaintId,
            @Part MultipartBody.Part image
    );

    @GET("api/admin/complaints.php")
    Call<ApiResponse<Map<String, Object>>> getAdminComplaints(@Query("status") String status, @Query("category") String category, @Query("search") String search);

    @POST("api/admin/complaints/reply.php")
    Call<ApiResponse<Map<String, Object>>> adminReplyToComplaint(@Body Map<String, Object> request);

    @POST("api/admin/complaints/status.php")
    Call<ApiResponse<Map<String, Object>>> updateAdminComplaintStatus(@Body Map<String, Object> request);

    @GET("api/admin/help/articles.php")
    Call<ApiResponse<Map<String, Object>>> getAdminHelpArticles();

    @POST("api/admin/help/articles.php")
    Call<ApiResponse<Map<String, Object>>> updateAdminHelpArticle(@Body Map<String, Object> request);

    @GET("api/admin/help/faqs.php")
    Call<ApiResponse<Map<String, Object>>> getAdminFaqs();

    @POST("api/admin/help/faqs.php")
    Call<ApiResponse<Map<String, Object>>> saveAdminFaq(@Body Map<String, Object> request);

    @DELETE("api/admin/help/faqs.php")
    Call<ApiResponse<Map<String, Object>>> deleteAdminFaq(@Query("id") int faqId);

    @GET("api/admin/help/categories.php")
    Call<ApiResponse<Map<String, Object>>> getAdminCategories();

    @POST("api/admin/help/categories.php")
    Call<ApiResponse<Map<String, Object>>> saveAdminCategory(@Body Map<String, Object> request);

    // --- DEVICE TOKEN / FCM ENDPOINTS ---
    @POST("api/device/token.php")
    Call<ApiResponse<Map<String, Object>>> registerDeviceToken(@Body Map<String, Object> request);

    @POST("api/device/deactivate.php")
    Call<ApiResponse<Map<String, Object>>> deactivateDeviceToken(@Body Map<String, Object> request);
}
