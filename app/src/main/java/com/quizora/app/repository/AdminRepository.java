package com.quizora.app.repository;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.AdminAssignmentModel;
import com.quizora.app.models.AdminDashboardModel;
import com.quizora.app.models.AdminQuestionModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.models.UserModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminRepository {

    public interface ApiCallback<T> {
        void onSuccess(T data, String message);
        void onError(String errorCode, String message);
    }

    private final ApiEndpoints mApi;

    public AdminRepository(Context context) {
        this.mApi = ApiClient.getEndpoints(context);
    }

    // --- Dashboard ---
    public void getDashboard(ApiCallback<AdminDashboardModel> callback) {
        mApi.getAdminDashboard().enqueue(new Callback<ApiResponse<AdminDashboardModel>>() {
            @Override
            public void onResponse(Call<ApiResponse<AdminDashboardModel>> call, Response<ApiResponse<AdminDashboardModel>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AdminDashboardModel> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        callback.onSuccess(body.getData(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AdminDashboardModel>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    // --- Classes ---
    public void getClasses(ApiCallback<List<ClassModel>> callback) {
        mApi.getAdminClasses().enqueue(new Callback<ApiResponse<Map<String, List<ClassModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<ClassModel>>>> call, Response<ApiResponse<Map<String, List<ClassModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<ClassModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        List<ClassModel> list = body.getData().get("classes");
                        callback.onSuccess(list != null ? list : new ArrayList<>(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<ClassModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void createClass(String name, String academicYear, String department, boolean isActive, ApiCallback<Map<String, Object>> callback) {
        createClass(name, academicYear, department, isActive, null, callback);
    }

    public void createClass(String name, String academicYear, String department, boolean isActive, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("class_name", name);
        req.put("name", name);
        req.put("academic_year", academicYear);
        req.put("department", department != null && !department.trim().isEmpty() ? department.trim() : null);
        req.put("is_active", isActive ? 1 : 0);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.createClass(req).enqueue(new MapCallback(callback));
    }

    public void deleteClass(int classId, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("class_id", classId);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.deleteClass(req).enqueue(new MapCallback(callback));
    }

    // --- Students ---
    public void getStudents(String status, Integer classId, ApiCallback<List<UserModel>> callback) {
        mApi.getAdminStudents(status, classId).enqueue(new Callback<ApiResponse<Map<String, List<UserModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<UserModel>>>> call, Response<ApiResponse<Map<String, List<UserModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<UserModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        List<UserModel> list = body.getData().get("students");
                        callback.onSuccess(list != null ? list : new ArrayList<>(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<UserModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void approveStudent(int studentId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("student_id", studentId);
        mApi.approveStudent(req).enqueue(new MapCallback(callback));
    }

    public void rejectStudent(int studentId, String reason, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("student_id", studentId);
        req.put("reason", reason);
        mApi.rejectStudent(req).enqueue(new MapCallback(callback));
    }

    public void setStudentStatus(int studentId, String status, ApiCallback<Map<String, Object>> callback) {
        setStudentStatus(studentId, status, null, callback);
    }

    public void setStudentStatus(int studentId, String status, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("student_id", studentId);
        req.put("status", status);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.setStudentStatus(req).enqueue(new MapCallback(callback));
    }

    // --- Tests ---
    public void getTests(ApiCallback<List<AdminTestModel>> callback) {
        mApi.getAdminTests().enqueue(new Callback<ApiResponse<Map<String, List<AdminTestModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<AdminTestModel>>>> call, Response<ApiResponse<Map<String, List<AdminTestModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<AdminTestModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        List<AdminTestModel> list = body.getData().get("tests");
                        callback.onSuccess(list != null ? list : new ArrayList<>(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<AdminTestModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void createDraftTest(String title, String description, String subject, String resultMode, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("title", title);
        if (description != null) req.put("description", description);
        req.put("subject", subject);
        req.put("schedule_mode", "FIXED");
        req.put("duration_minutes", 60);
        req.put("negative_mark_per_question", 0.0);
        String rMode = (resultMode != null && "INSTANT".equalsIgnoreCase(resultMode)) ? "INSTANT" : "MANUAL";
        req.put("result_mode", rMode);
        req.put("result_publish_mode", rMode);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
        java.util.Calendar cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata"));
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 10);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        req.put("start_time", sdf.format(cal.getTime()));
        mApi.createTest(req).enqueue(new MapCallback(callback));
    }

    public void createDraftTest(String title, String description, String subject, ApiCallback<Map<String, Object>> callback) {
        createDraftTest(title, description, subject, "MANUAL", callback);
    }

    public void createTest(String title, String description, String subject, String scheduleMode,
                           String startTime, String endTime, int durationMinutes, double negativeMark,
                           String resultMode, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("title", title);
        req.put("description", description);
        req.put("subject", subject);
        req.put("schedule_mode", scheduleMode);
        req.put("start_time", startTime);
        req.put("end_time", endTime);
        req.put("duration_minutes", durationMinutes);
        req.put("negative_mark_per_question", negativeMark);
        req.put("result_mode", resultMode);
        req.put("result_publish_mode", resultMode);
        mApi.createTest(req).enqueue(new MapCallback(callback));
    }

    public void updateTest(int testId, String title, String description, String subject, String scheduleMode,
                           String startTime, String endTime, int durationMinutes, double negativeMark,
                           String resultMode, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("title", title);
        req.put("description", description);
        req.put("subject", subject);
        req.put("schedule_mode", scheduleMode);
        req.put("start_time", startTime);
        req.put("end_time", endTime);
        req.put("duration_minutes", durationMinutes);
        req.put("negative_mark_per_question", negativeMark);
        if (resultMode != null) {
            req.put("result_mode", resultMode);
            req.put("result_publish_mode", resultMode);
        }
        mApi.updateTest(req).enqueue(new MapCallback(callback));
    }

    public void updateTest(int testId, String title, String description, String subject, String scheduleMode,
                           String startTime, String endTime, int durationMinutes, double negativeMark,
                           ApiCallback<Map<String, Object>> callback) {
        updateTest(testId, title, description, subject, scheduleMode, startTime, endTime, durationMinutes, negativeMark, null, callback);
    }

    public void updateTest(int testId, String title, String description, String subject,
                           String startTime, String endTime, int durationMinutes, double negativeMark,
                           ApiCallback<Map<String, Object>> callback) {
        updateTest(testId, title, description, subject, "FIXED", startTime, endTime, durationMinutes, negativeMark, callback);
    }

    public void deleteTest(int testId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        mApi.deleteTest(req).enqueue(new MapCallback(callback));
    }

    public void publishTest(int testId, ApiCallback<Map<String, Object>> callback) {
        publishTest(testId, null, callback);
    }

    public void publishTest(int testId, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.publishTest(req).enqueue(new MapCallback(callback));
    }

    public void publishResults(int testId, boolean publish, ApiCallback<Map<String, Object>> callback) {
        publishResults(testId, publish, null, callback);
    }

    public void publishResults(int testId, boolean publish, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("publish", publish);
        req.put("publish_results", publish ? 1 : 0);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.publishResults(req).enqueue(new MapCallback(callback));
    }

    // --- Questions ---
    public void getTestQuestions(int testId, ApiCallback<List<AdminQuestionModel>> callback) {
        mApi.getTestQuestions(testId).enqueue(new Callback<ApiResponse<Map<String, List<AdminQuestionModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<AdminQuestionModel>>>> call, Response<ApiResponse<Map<String, List<AdminQuestionModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<AdminQuestionModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        List<AdminQuestionModel> list = body.getData().get("questions");
                        callback.onSuccess(list != null ? list : new ArrayList<>(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<AdminQuestionModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void addQuestion(int testId, String questionType, String questionText, double marks,
                            String topic, String difficulty, String explanation,
                            List<HashMap<String, Object>> options, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("question_type", questionType);
        req.put("question_text", questionText);
        req.put("marks", marks);
        req.put("topic", topic);
        req.put("difficulty", difficulty);
        req.put("explanation", explanation);
        req.put("options", options);
        mApi.addQuestion(req).enqueue(new MapCallback(callback));
    }

    public void updateQuestion(int testId, int questionId, String questionText, double marks,
                               String topic, String difficulty, String explanation,
                               List<HashMap<String, Object>> options, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("question_id", questionId);
        req.put("question_text", questionText);
        req.put("marks", marks);
        req.put("topic", topic);
        req.put("difficulty", difficulty);
        req.put("explanation", explanation);
        req.put("options", options);
        mApi.updateQuestion(req).enqueue(new MapCallback(callback));
    }

    public void deleteQuestion(int testId, int questionId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("question_id", questionId);
        mApi.deleteQuestion(req).enqueue(new MapCallback(callback));
    }

    // --- Assignments ---
    public void getTestAssignments(int testId, ApiCallback<List<AdminAssignmentModel>> callback) {
        mApi.getTestAssignments(testId).enqueue(new Callback<ApiResponse<Map<String, List<AdminAssignmentModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<AdminAssignmentModel>>>> call, Response<ApiResponse<Map<String, List<AdminAssignmentModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<AdminAssignmentModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        List<AdminAssignmentModel> list = body.getData().get("assignments");
                        callback.onSuccess(list != null ? list : new ArrayList<>(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<AdminAssignmentModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void assignTest(int testId, Integer studentId, Integer classId, Integer groupId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        if (studentId != null) {
            req.put("student_id", studentId);
            req.put("student_ids", java.util.Collections.singletonList(studentId));
        }
        if (classId != null) req.put("class_id", classId);
        if (groupId != null) req.put("group_id", groupId);
        mApi.assignTest(req).enqueue(new MapCallback(callback));
    }

    public void assignTestStudents(int testId, List<Integer> studentIds, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("student_ids", studentIds);
        mApi.assignTest(req).enqueue(new MapCallback(callback));
    }

    public void unassignStudent(int testId, int studentId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);
        req.put("student_id", studentId);
        req.put("student_ids", java.util.Collections.singletonList(studentId));
        req.put("action", "UNASSIGN");
        mApi.assignTest(req).enqueue(new MapCallback(callback));
    }

    // --- Attempts & Results ---
    public void getTestAttempts(int testId, ApiCallback<AdminTestAttemptsResponse> callback) {
        mApi.getTestAttempts(testId).enqueue(new Callback<ApiResponse<AdminTestAttemptsResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AdminTestAttemptsResponse>> call, Response<ApiResponse<AdminTestAttemptsResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<AdminTestAttemptsResponse> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        callback.onSuccess(body.getData(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AdminTestAttemptsResponse>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    public void viewAttemptResult(int attemptId, ApiCallback<TestResultModel> callback) {
        mApi.viewResult(attemptId).enqueue(new Callback<ApiResponse<TestResultModel>>() {
            @Override
            public void onResponse(Call<ApiResponse<TestResultModel>> call, Response<ApiResponse<TestResultModel>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<TestResultModel> body = response.body();
                    if (body.isSuccess() && body.getData() != null) {
                        callback.onSuccess(body.getData(), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<TestResultModel>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
            }
        });
    }

    // --- Groups ---
    public void getGroups(ApiCallback<Map<String, Object>> callback) {
        mApi.getAdminGroups().enqueue(new MapCallback(callback));
    }

    public void createGroup(String name, String description, ApiCallback<Map<String, Object>> callback) {
        createGroup(name, description, null, callback);
    }

    public void createGroup(String name, String description, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("name", name);
        req.put("group_name", name);
        req.put("description", description);
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.createAdminGroup(req).enqueue(new MapCallback(callback));
    }

    public void updateGroup(int groupId, String name, String description, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("group_id", groupId);
        req.put("name", name);
        req.put("group_name", name);
        req.put("description", description);
        mApi.createAdminGroup(req).enqueue(new MapCallback(callback));
    }

    public void deleteGroup(int groupId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("group_id", groupId);
        req.put("id", groupId);
        req.put("action", "DELETE");
        mApi.deleteAdminGroup(req).enqueue(new MapCallback(callback));
    }

    public void getGroupMembers(int groupId, ApiCallback<Map<String, Object>> callback) {
        mApi.getGroupMembers(groupId).enqueue(new MapCallback(callback));
    }

    public void addGroupMembers(int groupId, List<Integer> studentIds, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("group_id", groupId);
        req.put("student_ids", studentIds);
        mApi.addGroupMembers(req).enqueue(new MapCallback(callback));
    }

    public void setGroupMembers(int groupId, List<Integer> studentIds, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("group_id", groupId);
        req.put("action", "SET");
        req.put("student_ids", studentIds != null ? studentIds : new ArrayList<>());
        mApi.addGroupMembers(req).enqueue(new MapCallback(callback));
    }

    // --- Profile Requests ---
    public void getProfileRequests(String status, ApiCallback<Map<String, Object>> callback) {
        mApi.getAdminProfileRequests(status).enqueue(new MapCallback(callback));
    }

    public void reviewProfileRequest(int requestId, String action, String reason, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("request_id", requestId);
        req.put("action", action);
        if (reason != null) req.put("reason", reason);
        mApi.reviewProfileRequest(req).enqueue(new MapCallback(callback));
    }

    // --- Notifications & Broadcast ---
    public void broadcastNotification(String title, String content, String targetType, Integer targetId, String priority, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("title", title);
        req.put("message", content);
        req.put("content", content);
        req.put("target_role", "STUDENT");
        req.put("target_type", targetType);
        if (targetId != null) {
            req.put("target_id", targetId);
            if ("CLASS".equalsIgnoreCase(targetType)) {
                req.put("class_id", targetId);
            } else if ("GROUP".equalsIgnoreCase(targetType)) {
                req.put("group_id", targetId);
            }
        }
        req.put("priority", priority != null ? priority : "NORMAL");
        mApi.broadcastNotification(req).enqueue(new MapCallback(callback));
    }

    public void getAnnouncementHistory(ApiCallback<Map<String, Object>> callback) {
        mApi.getBroadcastHistory().enqueue(new MapCallback(callback));
    }

    public void getAnnouncementDetails(int announcementId, ApiCallback<Map<String, Object>> callback) {
        mApi.getAnnouncementDetails(announcementId).enqueue(new MapCallback(callback));
    }

    public void getAdminNotifications(ApiCallback<Map<String, Object>> callback) {
        mApi.getAdminNotifications().enqueue(new MapCallback(callback));
    }

    // --- Class Promotion ---
    public void promoteStudents(int sourceClassId, int targetClassId, List<Integer> studentIds, String note, ApiCallback<Map<String, Object>> callback) {
        promoteStudents(sourceClassId, targetClassId, studentIds, note, null, callback);
    }

    public void promoteStudents(int sourceClassId, int targetClassId, List<Integer> studentIds, String note, String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("source_class_id", sourceClassId);
        req.put("target_class_id", targetClassId);
        if (studentIds != null && !studentIds.isEmpty()) {
            req.put("student_ids", studentIds);
        }
        if (note != null) {
            req.put("note", note);
            req.put("remarks", note);
            req.put("academic_year_note", note);
        }
        if (pin != null && !pin.trim().isEmpty()) {
            req.put("pin", pin.trim());
        }
        mApi.promoteStudents(req).enqueue(new MapCallback(callback));
    }

    public void getPromotionHistory(ApiCallback<Map<String, Object>> callback) {
        mApi.getPromotionHistory().enqueue(new MapCallback(callback));
    }

    public void getPromotionDetails(int promotionId, ApiCallback<Map<String, Object>> callback) {
        mApi.getPromotionDetails(promotionId).enqueue(new MapCallback(callback));
    }

    // --- Student Requests ---
    public void getAdminRequests(String status, String type, ApiCallback<Map<String, Object>> callback) {
        mApi.getAdminRequests(status, type).enqueue(new MapCallback(callback));
    }

    public void reviewAdminRequest(int requestId, String requestType, String action, String remarks, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("request_id", requestId);
        req.put("request_type", requestType);
        req.put("action", action);
        if (remarks != null && !remarks.trim().isEmpty()) {
            req.put("remarks", remarks.trim());
            req.put("reason", remarks.trim());
        }
        mApi.reviewAdminRequest(req).enqueue(new MapCallback(callback));
    }

    // --- Feedback ---
    public void getFeedback(String status, ApiCallback<Map<String, Object>> callback) {
        mApi.getAdminFeedback(status).enqueue(new MapCallback(callback));
    }

    public void resolveFeedback(int feedbackId, String resolutionNotes, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("feedback_id", feedbackId);
        req.put("admin_reply", resolutionNotes);
        req.put("resolution_notes", resolutionNotes);
        req.put("status", "RESOLVED");
        mApi.resolveFeedback(req).enqueue(new MapCallback(callback));
    }

    // --- Reusable Callback helper for Map<String, Object> ---
    private class MapCallback implements Callback<ApiResponse<Map<String, Object>>> {
        private final ApiCallback<Map<String, Object>> callback;

        MapCallback(ApiCallback<Map<String, Object>> callback) {
            this.callback = callback;
        }

        @Override
        public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
            if (response.isSuccessful() && response.body() != null) {
                ApiResponse<Map<String, Object>> body = response.body();
                if (body.isSuccess()) {
                    callback.onSuccess(body.getData(), body.getMessage());
                } else {
                    callback.onError(body.getErrorCode(), body.getMessage());
                }
            } else {
                parseError(response, callback);
            }
        }

        @Override
        public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
            callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network error"));
        }
    }

    // --- Helpers ---
    private String sanitizeNetworkError(Throwable t, String defaultFallback) {
        if (t != null && t.getMessage() != null) {
            Log.e("AdminRepository", "Network failure: " + t.getMessage(), t);
        }
        return "Unable to connect to the server. Please check your connection and try again.";
    }

    private <T> void parseError(Response<?> response, ApiCallback<T> callback) {
        String errorMsg = "Server error occurred (HTTP " + response.code() + ")";
        String errorCode = "SERVER_ERROR";
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                JsonObject obj = JsonParser.parseString(errorJson).getAsJsonObject();
                if (obj.has("message") && !obj.get("message").isJsonNull()) {
                    errorMsg = obj.get("message").getAsString();
                }
                if (obj.has("error_code") && !obj.get("error_code").isJsonNull()) {
                    errorCode = obj.get("error_code").getAsString();
                }
            }
        } catch (Exception ignored) {}
        callback.onError(errorCode, errorMsg);
    }
}
