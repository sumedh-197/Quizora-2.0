package com.quizora.app;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.models.AdminAttemptModel;
import com.quizora.app.models.AdminAssignmentModel;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.models.HistoryAttemptModel;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.models.ProfileRequestModel;
import com.quizora.app.models.TestAttemptPayload;
import com.quizora.app.models.UserModel;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

/**
 * Validates JSON parsing and API contract guarantees for Quizora core flows:
 * - Completed Test Results (authoritative score, total marks, percentage, review)
 * - Class Promotion history & student attributes
 * - Session & Login history records
 */
public class ApiContractsVerificationTest {

    private Gson gson;

    @Before
    public void setUp() throws Exception {
        Field boolField = ApiClient.class.getDeclaredField("BOOLEAN_ADAPTER");
        boolField.setAccessible(true);
        com.google.gson.TypeAdapter<Boolean> boolAdapter = (com.google.gson.TypeAdapter<Boolean>) boolField.get(null);

        Field intField = ApiClient.class.getDeclaredField("INTEGER_ADAPTER");
        intField.setAccessible(true);
        com.google.gson.TypeAdapter<Integer> intAdapter = (com.google.gson.TypeAdapter<Integer>) intField.get(null);

        gson = new GsonBuilder()
                .registerTypeAdapter(Boolean.TYPE, boolAdapter)
                .registerTypeAdapter(Boolean.class, boolAdapter)
                .registerTypeAdapter(Integer.TYPE, intAdapter)
                .registerTypeAdapter(Integer.class, intAdapter)
                .setDateFormat("yyyy-MM-dd HH:mm:ss")
                .setLenient()
                .create();
    }

    @Test
    public void testResultModelParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Results retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"is_published\": true,\n" +
                "    \"attempt_id\": 42,\n" +
                "    \"test_id\": 7,\n" +
                "    \"title\": \"Midterm Physics\",\n" +
                "    \"subject\": \"Physics\",\n" +
                "    \"student_id\": 15,\n" +
                "    \"student_name\": \"Amit Patel\",\n" +
                "    \"student_email\": \"amit@example.com\",\n" +
                "    \"class_name\": \"Class 12-A\",\n" +
                "    \"status\": \"SUBMITTED\",\n" +
                "    \"submission_time\": \"2026-10-01 10:45:00\",\n" +
                "    \"time_taken_seconds\": 2100,\n" +
                "    \"total_questions\": 20,\n" +
                "    \"answered_count\": 18,\n" +
                "    \"correct_count\": 15,\n" +
                "    \"wrong_count\": 3,\n" +
                "    \"unanswered_count\": 2,\n" +
                "    \"total_marks\": 100.0,\n" +
                "    \"score\": 72.5,\n" +
                "    \"percentage\": 72.5,\n" +
                "    \"questions_review\": [\n" +
                "      {\n" +
                "        \"question_id\": 101,\n" +
                "        \"question_order\": 1,\n" +
                "        \"question_type\": \"MCQ\",\n" +
                "        \"question_text\": \"What is the SI unit of force?\",\n" +
                "        \"marks\": 5.0,\n" +
                "        \"negative_marks\": 1.0,\n" +
                "        \"is_answered\": true,\n" +
                "        \"is_correct\": true,\n" +
                "        \"marks_awarded\": 5.0,\n" +
                "        \"explanation\": \"Newton is the SI unit.\",\n" +
                "        \"options\": [\n" +
                "          {\"option_id\": 1, \"option_text\": \"Newton\", \"option_order\": 1, \"is_correct\": true},\n" +
                "          {\"option_id\": 2, \"option_text\": \"Joule\", \"option_order\": 2, \"is_correct\": false}\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<TestResultModel>>() {}.getType();
        ApiResponse<TestResultModel> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        TestResultModel model = response.getData();
        Assert.assertNotNull(model);
        Assert.assertEquals("Midterm Physics", model.getTitle());
        Assert.assertEquals("Amit Patel", model.getStudentName());
        Assert.assertEquals("Class 12-A", model.getClassName());
        Assert.assertEquals(Double.valueOf(72.5), model.getScore());
        Assert.assertEquals(Double.valueOf(100.0), model.getTotalMarks());
        Assert.assertEquals(Double.valueOf(72.5), model.getPercentage());
        Assert.assertEquals(Integer.valueOf(15), model.getCorrectCount());
        Assert.assertEquals(Integer.valueOf(3), model.getWrongCount());
        Assert.assertEquals(Integer.valueOf(2), model.getUnansweredCount());
        Assert.assertEquals(1, model.getQuestionsReview().size());
        Assert.assertEquals(Double.valueOf(5.0), Double.valueOf(model.getQuestionsReview().get(0).getMarksAwarded()));
    }

    @Test
    public void testPromotionHistoryParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Promotion history retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"promotions\": [\n" +
                "      {\n" +
                "        \"id\": 1,\n" +
                "        \"student_id\": 12,\n" +
                "        \"student_name\": \"Rohan Mehta\",\n" +
                "        \"student_email\": \"rohan@example.com\",\n" +
                "        \"old_class\": \"Class 11-A\",\n" +
                "        \"old_academic_year\": \"2025-2026\",\n" +
                "        \"new_class\": \"Class 12-A\",\n" +
                "        \"new_academic_year\": \"2026-2027\",\n" +
                "        \"promoted_by\": \"Admin Staff\",\n" +
                "        \"remarks\": \"Annual Promotion\",\n" +
                "        \"promoted_at\": \"2026-10-01 11:30:00\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        List<Map<String, Object>> list = (List<Map<String, Object>>) response.getData().get("promotions");
        Assert.assertNotNull(list);
        Assert.assertEquals(1, list.size());
        Map<String, Object> promo = list.get(0);
        Assert.assertEquals("Rohan Mehta", promo.get("student_name"));
        Assert.assertEquals("Class 11-A", promo.get("old_class"));
        Assert.assertEquals("Class 12-A", promo.get("new_class"));
        Assert.assertEquals("2026-10-01 11:30:00", promo.get("promoted_at"));
    }

    @Test
    public void testSessionsHistoryParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Session details loaded successfully.\",\n" +
                "  \"data\": {\n" +
                "    \"current_session\": {\n" +
                "      \"id\": 99,\n" +
                "      \"device_info\": \"Pixel 7 Pro (Android 14)\",\n" +
                "      \"ip_address\": \"192.168.1.5\",\n" +
                "      \"is_active\": true,\n" +
                "      \"is_current\": true,\n" +
                "      \"created_at\": \"2026-10-01 12:00:00\",\n" +
                "      \"last_activity_at\": \"2026-10-01 12:15:00\"\n" +
                "    },\n" +
                "    \"last_login_at\": \"2026-09-30 18:20:00\",\n" +
                "    \"history\": [\n" +
                "      {\n" +
                "        \"id\": 99,\n" +
                "        \"device_info\": \"Pixel 7 Pro (Android 14)\",\n" +
                "        \"ip_address\": \"192.168.1.5\",\n" +
                "        \"is_active\": true,\n" +
                "        \"is_current\": true,\n" +
                "        \"created_at\": \"2026-10-01 12:00:00\",\n" +
                "        \"last_activity_at\": \"2026-10-01 12:15:00\"\n" +
                "      },\n" +
                "      {\n" +
                "        \"id\": 98,\n" +
                "        \"device_info\": \"Chrome Desktop (Linux)\",\n" +
                "        \"ip_address\": \"192.168.1.2\",\n" +
                "        \"is_active\": false,\n" +
                "        \"is_current\": false,\n" +
                "        \"revoked_at\": \"2026-10-01 12:00:00\",\n" +
                "        \"created_at\": \"2026-09-30 18:20:00\",\n" +
                "        \"last_activity_at\": \"2026-09-30 19:00:00\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Map<String, Object> data = response.getData();
        Assert.assertNotNull(data);

        Map<String, Object> cur = (Map<String, Object>) data.get("current_session");
        Assert.assertEquals("Pixel 7 Pro (Android 14)", cur.get("device_info"));
        Assert.assertEquals("2026-09-30 18:20:00", data.get("last_login_at"));

        List<Map<String, Object>> history = (List<Map<String, Object>>) data.get("history");
        Assert.assertEquals(2, history.size());
        Assert.assertEquals(true, history.get(0).get("is_current"));
        Assert.assertEquals(false, history.get(1).get("is_active"));
    }

    @Test
    public void testAdminAttemptsAndTiedRankingParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Test attempts retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"test\": {\n" +
                "      \"id\": 10,\n" +
                "      \"title\": \"Advanced Mathematics Midterm\",\n" +
                "      \"subject\": \"Mathematics\",\n" +
                "      \"total_marks\": 100.0,\n" +
                "      \"result_mode\": \"MANUAL\",\n" +
                "      \"status\": \"COMPLETED\",\n" +
                "      \"is_result_published\": true\n" +
                "    },\n" +
                "    \"stats\": {\n" +
                "      \"assigned_students\": 3,\n" +
                "      \"attempted_students\": 2,\n" +
                "      \"completed_students\": 2,\n" +
                "      \"not_attempted_students\": 1\n" +
                "    },\n" +
                "    \"attempts\": [\n" +
                "      {\n" +
                "        \"attempt_id\": 101,\n" +
                "        \"student_id\": 5,\n" +
                "        \"first_name\": \"Aarav\",\n" +
                "        \"last_name\": \"Sharma\",\n" +
                "        \"full_name\": \"Aarav Sharma\",\n" +
                "        \"email\": \"aarav@quizora.com\",\n" +
                "        \"class_name\": \"Grade 12-A\",\n" +
                "        \"status\": \"SUBMITTED\",\n" +
                "        \"total_marks\": 100.0,\n" +
                "        \"score\": 95.0,\n" +
                "        \"percentage\": 95.0,\n" +
                "        \"rank\": 1,\n" +
                "        \"is_result_published\": true\n" +
                "      },\n" +
                "      {\n" +
                "        \"attempt_id\": 102,\n" +
                "        \"student_id\": 6,\n" +
                "        \"first_name\": \"Diya\",\n" +
                "        \"last_name\": \"Patel\",\n" +
                "        \"full_name\": \"Diya Patel\",\n" +
                "        \"email\": \"diya@quizora.com\",\n" +
                "        \"class_name\": \"Grade 12-A\",\n" +
                "        \"status\": \"SUBMITTED\",\n" +
                "        \"total_marks\": 100.0,\n" +
                "        \"score\": 95.0,\n" +
                "        \"percentage\": 95.0,\n" +
                "        \"rank\": 1,\n" +
                "        \"is_result_published\": true\n" +
                "      },\n" +
                "      {\n" +
                "        \"attempt_id\": 0,\n" +
                "        \"student_id\": 7,\n" +
                "        \"first_name\": \"Karan\",\n" +
                "        \"last_name\": \"Verma\",\n" +
                "        \"full_name\": \"Karan Verma\",\n" +
                "        \"email\": \"karan@quizora.com\",\n" +
                "        \"class_name\": \"Grade 12-A\",\n" +
                "        \"status\": \"NOT_ATTEMPTED\",\n" +
                "        \"total_marks\": 100.0,\n" +
                "        \"score\": null,\n" +
                "        \"percentage\": null,\n" +
                "        \"rank\": null,\n" +
                "        \"is_result_published\": true\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<AdminTestAttemptsResponse>>() {}.getType();
        ApiResponse<AdminTestAttemptsResponse> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        AdminTestAttemptsResponse data = response.getData();
        Assert.assertNotNull(data);
        Assert.assertEquals("MANUAL", data.getTest().getResultMode());
        Assert.assertEquals(3, data.getAttempts().size());

        AdminAttemptModel aarav = data.getAttempts().get(0);
        AdminAttemptModel diya = data.getAttempts().get(1);
        AdminAttemptModel karan = data.getAttempts().get(2);

        // Tied competition ranking: both Aarav and Diya score 95.0 -> Rank 1
        Assert.assertEquals(Integer.valueOf(1), aarav.getRank());
        Assert.assertEquals(Integer.valueOf(1), diya.getRank());
        Assert.assertTrue(aarav.isReviewable());
        Assert.assertTrue(diya.isReviewable());

        // Unattempted student: null rank, not reviewable
        Assert.assertNull(karan.getRank());
        Assert.assertFalse(karan.isReviewable());
        Assert.assertEquals("NOT_ATTEMPTED", karan.getStatus());
    }

    @Test
    public void testAdminAssignmentsParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Test assignments retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"assignments\": [\n" +
                "      {\n" +
                "        \"assignment_id\": 45,\n" +
                "        \"student_id\": 12,\n" +
                "        \"first_name\": \"Pooja\",\n" +
                "        \"last_name\": \"Iyer\",\n" +
                "        \"email\": \"pooja@quizora.com\",\n" +
                "        \"mobile_number\": \"9876543210\",\n" +
                "        \"class_name\": \"Class 10-B\",\n" +
                "        \"assignment_source\": \"INDIVIDUAL\",\n" +
                "        \"attempt_status\": \"NOT_ATTEMPTED\",\n" +
                "        \"score\": null,\n" +
                "        \"percentage\": null,\n" +
                "        \"assigned_at\": \"2026-10-01 10:00:00\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, List<AdminAssignmentModel>>>>() {}.getType();
        ApiResponse<Map<String, List<AdminAssignmentModel>>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        List<AdminAssignmentModel> list = response.getData().get("assignments");
        Assert.assertNotNull(list);
        Assert.assertEquals(1, list.size());

        AdminAssignmentModel item = list.get(0);
        Assert.assertEquals(12, item.getStudentId());
        Assert.assertEquals("Pooja Iyer", item.getFullName());
        Assert.assertEquals("Class 10-B", item.getClassName());
        Assert.assertEquals("NOT_ATTEMPTED", item.getAttemptStatus());
        Assert.assertEquals("INDIVIDUAL", item.getAssignmentSource());
    }

    @Test
    public void testAnnouncementsHistoryParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Announcement history retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"announcements\": [\n" +
                "      {\n" +
                "        \"id\": 14,\n" +
                "        \"title\": \"Semester Final Exam Schedule\",\n" +
                "        \"message\": \"Exams commence on Monday 9 AM sharp.\",\n" +
                "        \"category\": \"ANNOUNCEMENT\",\n" +
                "        \"target_role\": \"STUDENT\",\n" +
                "        \"recipients_count\": 50,\n" +
                "        \"read_count\": 38,\n" +
                "        \"created_at\": \"2026-10-02 08:00:00\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        List<?> list = (List<?>) response.getData().get("announcements");
        Assert.assertNotNull(list);
        Assert.assertEquals(1, list.size());

        Map<?, ?> item = (Map<?, ?>) list.get(0);
        Assert.assertEquals("Semester Final Exam Schedule", item.get("title"));
        Assert.assertEquals("Exams commence on Monday 9 AM sharp.", item.get("message"));
    }

    @Test
    public void testClassDeleteSuccessResponseParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Class 'Class 12-C' deleted successfully.\",\n" +
                "  \"data\": {\n" +
                "    \"deleted_class_id\": 5\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertEquals("Class 'Class 12-C' deleted successfully.", response.getMessage());
        Assert.assertNotNull(response.getData());
        Assert.assertEquals(5, ((Number) response.getData().get("deleted_class_id")).intValue());
    }

    @Test
    public void testAdminTestAttemptsResponseParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Attempts retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"test\": {\n" +
                "      \"id\": 10,\n" +
                "      \"title\": \"Physics Mechanics Midterm\",\n" +
                "      \"subject\": \"Physics\",\n" +
                "      \"total_marks\": 100.0,\n" +
                "      \"is_result_published\": true,\n" +
                "      \"result_mode\": \"MANUAL\",\n" +
                "      \"status\": \"PUBLISHED\"\n" +
                "    },\n" +
                "    \"attempts\": [\n" +
                "      {\n" +
                "        \"attempt_id\": 42,\n" +
                "        \"status\": \"SUBMITTED\",\n" +
                "        \"score\": 88.5,\n" +
                "        \"percentage\": 88.5,\n" +
                "        \"total_marks\": 100.0,\n" +
                "        \"correct_count\": 18,\n" +
                "        \"wrong_count\": 2,\n" +
                "        \"first_name\": \"Amit\",\n" +
                "        \"last_name\": \"Sharma\",\n" +
                "        \"email\": \"amit@quizora.com\",\n" +
                "        \"class_name\": \"Class 12-A\",\n" +
                "        \"rank\": 1\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<AdminTestAttemptsResponse>>() {}.getType();
        ApiResponse<AdminTestAttemptsResponse> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        AdminTestAttemptsResponse data = response.getData();
        Assert.assertNotNull(data);
        Assert.assertNotNull(data.getTest());
        Assert.assertEquals(10, data.getTest().getId());
        Assert.assertEquals("Physics Mechanics Midterm", data.getTest().getTitle());
        Assert.assertTrue(data.getTest().isResultPublished());

        List<AdminAttemptModel> attempts = data.getAttempts();
        Assert.assertEquals(1, attempts.size());
        AdminAttemptModel att = attempts.get(0);
        Assert.assertEquals(42, att.getAttemptId());
        Assert.assertEquals("SUBMITTED", att.getStatus());
        Assert.assertEquals(Double.valueOf(88.5), att.getScore());
        Assert.assertEquals("Amit Sharma", att.getFullName());
        Assert.assertEquals(Integer.valueOf(1), att.getRank());
    }

    @Test
    public void testStudentHistoryParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Attempt history retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"history\": [\n" +
                "      {\n" +
                "        \"attempt_id\": 88,\n" +
                "        \"test_id\": 14,\n" +
                "        \"title\": \"Calculus Final Exam\",\n" +
                "        \"subject\": \"Mathematics\",\n" +
                "        \"status\": \"SUBMITTED\",\n" +
                "        \"submission_time\": \"2026-10-10 14:00:00\",\n" +
                "        \"time_taken_seconds\": 3600,\n" +
                "        \"is_result_published\": true,\n" +
                "        \"total_questions\": 30,\n" +
                "        \"total_marks\": 100.0,\n" +
                "        \"score\": 92.0,\n" +
                "        \"percentage\": 92.0,\n" +
                "        \"correct_count\": 28,\n" +
                "        \"wrong_count\": 2,\n" +
                "        \"unanswered_count\": 0\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, List<HistoryAttemptModel>>>>() {}.getType();
        ApiResponse<Map<String, List<HistoryAttemptModel>>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        Assert.assertTrue(response.getData().containsKey("history"));
        List<HistoryAttemptModel> list = response.getData().get("history");
        Assert.assertEquals(1, list.size());
        HistoryAttemptModel item = list.get(0);
        Assert.assertEquals(88, item.getAttemptId());
        Assert.assertEquals(14, item.getTestId());
        Assert.assertEquals("Calculus Final Exam", item.getTitle());
        Assert.assertEquals("Mathematics", item.getSubject());
        Assert.assertTrue(item.isResultPublished());
        Assert.assertEquals(Double.valueOf(92.0), item.getScore());
        Assert.assertEquals(Integer.valueOf(28), item.getCorrectCount());
        Assert.assertEquals(Integer.valueOf(2), item.getWrongCount());
    }

    @Test
    public void testStudentNotificationsParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Notifications retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"notifications\": [\n" +
                "      {\n" +
                "        \"user_notification_id\": 101,\n" +
                "        \"is_read\": 0,\n" +
                "        \"read_at\": null,\n" +
                "        \"notification_id\": 5,\n" +
                "        \"title\": \"Upcoming Physics Exam\",\n" +
                "        \"message\": \"The midterm examination will commence tomorrow at 10:00 AM.\",\n" +
                "        \"category\": \"TEST\",\n" +
                "        \"created_at\": \"2026-10-12 09:00:00\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, List<NotificationModel>>>>() {}.getType();
        ApiResponse<Map<String, List<NotificationModel>>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        Assert.assertTrue(response.getData().containsKey("notifications"));
        List<NotificationModel> list = response.getData().get("notifications");
        Assert.assertEquals(1, list.size());
        NotificationModel item = list.get(0);
        Assert.assertEquals(101, item.getUserNotificationId());
        Assert.assertFalse(item.isRead());
        Assert.assertEquals("Upcoming Physics Exam", item.getTitle());
        Assert.assertEquals("TEST", item.getCategory());
    }

    @Test
    public void testStudentTestAttemptPayloadParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Assessment attempt started\",\n" +
                "  \"data\": {\n" +
                "    \"attempt_id\": 77,\n" +
                "    \"test_id\": 23,\n" +
                "    \"title\": \"Chemistry Equilibrium Test\",\n" +
                "    \"server_deadline\": \"2026-10-15 12:30:00\",\n" +
                "    \"remaining_seconds\": 1800,\n" +
                "    \"duration_minutes\": 30,\n" +
                "    \"negative_mark_per_question\": 0.25,\n" +
                "    \"questions\": [\n" +
                "      {\n" +
                "        \"question_id\": 501,\n" +
                "        \"question_order\": 1,\n" +
                "        \"question_type\": \"SINGLE_MCQ\",\n" +
                "        \"question_text\": \"What is Le Chatelier's principle related to?\",\n" +
                "        \"marks\": 2.0,\n" +
                "        \"is_marked_for_review\": false,\n" +
                "        \"options\": [\n" +
                "          {\"option_id\": 1, \"option_text\": \"Equilibrium shift\", \"option_order\": 1},\n" +
                "          {\"option_id\": 2, \"option_text\": \"Nuclear fission\", \"option_order\": 2}\n" +
                "        ]\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<TestAttemptPayload>>() {}.getType();
        ApiResponse<TestAttemptPayload> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        TestAttemptPayload payload = response.getData();
        Assert.assertNotNull(payload);
        Assert.assertEquals(77, payload.getAttemptId());
        Assert.assertEquals(23, payload.getTestId());
        Assert.assertEquals("Chemistry Equilibrium Test", payload.getTitle());
        Assert.assertEquals(1800, payload.getRemainingSeconds());
        Assert.assertEquals(30, payload.getDurationMinutes());
        Assert.assertEquals(1, payload.getQuestions().size());
        TestAttemptPayload.AttemptQuestion q = payload.getQuestions().get(0);
        Assert.assertEquals(501, q.getQuestionId());
        Assert.assertEquals("SINGLE_MCQ", q.getQuestionType());
        Assert.assertEquals(2, q.getOptions().size());
    }

    @Test
    public void testStudentProfileParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Profile retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"profile\": {\n" +
                "      \"id\": 42,\n" +
                "      \"first_name\": \"Amit\",\n" +
                "      \"middle_name\": \"Kumar\",\n" +
                "      \"last_name\": \"Patel\",\n" +
                "      \"email\": \"amit.patel@example.com\",\n" +
                "      \"mobile_number\": \"+919876543210\",\n" +
                "      \"location\": \"Pune, Maharashtra\",\n" +
                "      \"created_at\": \"2026-08-15 09:30:00\",\n" +
                "      \"class_name\": \"Class 12 - Advanced Computer Science & Mathematics\",\n" +
                "      \"academic_year\": \"2026-2027\",\n" +
                "      \"department\": \"Science & Technology\"\n" +
                "    }\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, UserModel>>>() {}.getType();
        ApiResponse<Map<String, UserModel>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        UserModel user = response.getData().get("profile");
        Assert.assertNotNull(user);
        Assert.assertEquals(42, user.getId());
        Assert.assertEquals("Amit", user.getFirstName());
        Assert.assertEquals("Kumar", user.getMiddleName());
        Assert.assertEquals("Patel", user.getLastName());
        Assert.assertEquals("Amit Kumar Patel", user.getFullName());
        Assert.assertEquals("amit.patel@example.com", user.getEmail());
        Assert.assertEquals("+919876543210", user.getMobileNumber());
        Assert.assertEquals("Pune, Maharashtra", user.getLocation());
        Assert.assertEquals("Class 12 - Advanced Computer Science & Mathematics", user.getClassName());
    }

    @Test
    public void testStudentProfileRequestsHistoryParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Profile change requests retrieved\",\n" +
                "  \"data\": {\n" +
                "    \"requests\": [\n" +
                "      {\n" +
                "        \"id\": 108,\n" +
                "        \"requested_changes\": {\n" +
                "          \"first_name\": \"Amitesh\",\n" +
                "          \"location\": \"Mumbai\",\n" +
                "          \"class_id\": 5\n" +
                "        },\n" +
                "        \"reason\": \"Legal spelling correction and relocation to Mumbai\",\n" +
                "        \"status\": \"APPROVED\",\n" +
                "        \"admin_remarks\": \"Verified against admission registry records.\",\n" +
                "        \"created_at\": \"2026-10-10 11:20:00\",\n" +
                "        \"reviewed_at\": \"2026-10-11 15:00:00\"\n" +
                "      },\n" +
                "      {\n" +
                "        \"id\": 109,\n" +
                "        \"requested_changes\": {\n" +
                "          \"mobile_number\": \"+919988776655\"\n" +
                "        },\n" +
                "        \"reason\": \"Lost previous SIM card\",\n" +
                "        \"status\": \"PENDING\",\n" +
                "        \"admin_remarks\": null,\n" +
                "        \"created_at\": \"2026-10-13 08:45:00\",\n" +
                "        \"reviewed_at\": null\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, List<ProfileRequestModel>>>>() {}.getType();
        ApiResponse<Map<String, List<ProfileRequestModel>>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        List<ProfileRequestModel> requests = response.getData().get("requests");
        Assert.assertNotNull(requests);
        Assert.assertEquals(2, requests.size());

        ProfileRequestModel req1 = requests.get(0);
        Assert.assertEquals(108, req1.getId());
        Assert.assertEquals("APPROVED", req1.getStatus());
        Assert.assertEquals("Verified against admission registry records.", req1.getAdminRemarks());
        Assert.assertTrue(req1.getChangesSummary().contains("First Name: Amitesh"));
        Assert.assertTrue(req1.getChangesSummary().contains("Location: Mumbai"));

        ProfileRequestModel req2 = requests.get(1);
        Assert.assertEquals(109, req2.getId());
        Assert.assertEquals("PENDING", req2.getStatus());
        Assert.assertNull(req2.getAdminRemarks());
        Assert.assertTrue(req2.getChangesSummary().contains("Mobile: +919988776655"));
    }

    @Test
    public void testEmailChangeOtpResponseParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Verification code sent to student.new@example.com. Please check your inbox.\",\n" +
                "  \"data\": {\n" +
                "    \"email\": \"student.new@example.com\",\n" +
                "    \"resend_cooldown_seconds\": 60\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Map<String, Object> data = response.getData();
        Assert.assertNotNull(data);
        Assert.assertEquals("student.new@example.com", data.get("email"));
        Assert.assertEquals(Double.valueOf(60.0), data.get("resend_cooldown_seconds"));
    }

    @Test
    public void testFeedbackSubmissionContract() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Thank you! Your feedback has been submitted successfully.\",\n" +
                "  \"data\": {\n" +
                "    \"feedback_id\": 256\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, Object>>>() {}.getType();
        ApiResponse<Map<String, Object>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        Assert.assertEquals(Double.valueOf(256.0), response.getData().get("feedback_id"));
    }

    @Test
    public void testVerifySessionRejectedStudentWithReasonParsing() {
        String json = "{\n" +
                "  \"success\": true,\n" +
                "  \"message\": \"Session is valid\",\n" +
                "  \"data\": {\n" +
                "    \"user\": {\n" +
                "      \"id\": 99,\n" +
                "      \"first_name\": \"Rahul\",\n" +
                "      \"last_name\": \"Sharma\",\n" +
                "      \"email\": \"rahul@example.com\",\n" +
                "      \"role\": \"STUDENT\",\n" +
                "      \"approval_status\": \"REJECTED\",\n" +
                "      \"rejection_reason\": \"Incomplete institutional admission documentation.\",\n" +
                "      \"status\": \"ACTIVE\"\n" +
                "    }\n" +
                "  }\n" +
                "}";

        Type type = new TypeToken<ApiResponse<Map<String, UserModel>>>() {}.getType();
        ApiResponse<Map<String, UserModel>> response = gson.fromJson(json, type);

        Assert.assertNotNull(response);
        Assert.assertTrue(response.isSuccess());
        Assert.assertNotNull(response.getData());
        UserModel user = response.getData().get("user");
        Assert.assertNotNull(user);
        Assert.assertEquals("REJECTED", user.getApprovalStatus());
        Assert.assertEquals("Incomplete institutional admission documentation.", user.getRejectionReason());
        Assert.assertEquals("rahul@example.com", user.getEmail());
    }
}
