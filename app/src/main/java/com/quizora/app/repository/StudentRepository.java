package com.quizora.app.repository;

import android.content.Context;

import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.HistoryAttemptModel;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.models.ProfileRequestModel;
import com.quizora.app.models.StudentDashboardModel;
import com.quizora.app.models.TestAttemptPayload;
import com.quizora.app.models.TestDetailsResponse;
import com.quizora.app.models.TestModel;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.models.UserModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StudentRepository {

    public interface ApiCallback<T> {
        void onSuccess(T data, String message);
        void onError(String errorCode, String message);
    }

    private final ApiEndpoints mApi;

    public StudentRepository(Context context) {
        this.mApi = ApiClient.getEndpoints(context);
    }

    // --- 1. Dashboard ---

    public void getDashboard(ApiCallback<StudentDashboardModel> callback) {
        mApi.getStudentDashboard().enqueue(new Callback<ApiResponse<StudentDashboardModel>>() {
            @Override
            public void onResponse(Call<ApiResponse<StudentDashboardModel>> call,
                                   Response<ApiResponse<StudentDashboardModel>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<StudentDashboardModel> body = response.body();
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
            public void onFailure(Call<ApiResponse<StudentDashboardModel>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 2. Tests List ---

    public void getTests(ApiCallback<Map<String, List<TestModel>>> callback) {
        mApi.getStudentTests().enqueue(new Callback<ApiResponse<Map<String, List<TestModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<TestModel>>>> call,
                                   Response<ApiResponse<Map<String, List<TestModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<TestModel>>> body = response.body();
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
            public void onFailure(Call<ApiResponse<Map<String, List<TestModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 3. Test Details / Instructions ---

    public void getTestDetails(int testId, ApiCallback<TestDetailsResponse> callback) {
        mApi.getStudentTestDetails(testId).enqueue(new Callback<ApiResponse<TestDetailsResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<TestDetailsResponse>> call,
                                   Response<ApiResponse<TestDetailsResponse>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<TestDetailsResponse> body = response.body();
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
            public void onFailure(Call<ApiResponse<TestDetailsResponse>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 4. Attempt Engine: Start ---

    public void startAttempt(int testId, ApiCallback<TestAttemptPayload> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("test_id", testId);

        mApi.startAttempt(req).enqueue(new Callback<ApiResponse<TestAttemptPayload>>() {
            @Override
            public void onResponse(Call<ApiResponse<TestAttemptPayload>> call,
                                   Response<ApiResponse<TestAttemptPayload>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<TestAttemptPayload> body = response.body();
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
            public void onFailure(Call<ApiResponse<TestAttemptPayload>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 5. Attempt Engine: Save Answer ---

    public void saveAnswer(int attemptId, int questionId, List<Integer> selectedOptionIds, boolean isMarkedForReview, ApiCallback<Void> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("attempt_id", attemptId);
        req.put("question_id", questionId);
        req.put("selected_option_ids", selectedOptionIds);
        req.put("is_marked_for_review", isMarkedForReview ? 1 : 0);

        mApi.saveAnswer(req).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Void> body = response.body();
                    if (body.isSuccess()) {
                        callback.onSuccess(null, body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 6. Attempt Engine: Submit ---

    public void submitAttempt(int attemptId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("attempt_id", attemptId);

        mApi.submitAttempt(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call,
                                   Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> body = response.body();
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
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 7. Result View ---

    public void viewResult(int attemptId, ApiCallback<TestResultModel> callback) {
        viewResult(attemptId, 0, callback);
    }

    public void viewResult(int attemptId, int testId, ApiCallback<TestResultModel> callback) {
        Call<ApiResponse<TestResultModel>> call = (attemptId > 0)
                ? mApi.viewResult(attemptId)
                : mApi.viewResultByTest(testId);

        call.enqueue(new Callback<ApiResponse<TestResultModel>>() {
            @Override
            public void onResponse(Call<ApiResponse<TestResultModel>> call,
                                   Response<ApiResponse<TestResultModel>> response) {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 8. History ---

    public void getHistory(ApiCallback<List<HistoryAttemptModel>> callback) {
        mApi.getStudentHistory().enqueue(new Callback<ApiResponse<Map<String, List<HistoryAttemptModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<HistoryAttemptModel>>>> call,
                                   Response<ApiResponse<Map<String, List<HistoryAttemptModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<HistoryAttemptModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("history")) {
                        callback.onSuccess(body.getData().get("history"), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<HistoryAttemptModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 9. Notifications ---

    public void getNotifications(ApiCallback<List<NotificationModel>> callback) {
        mApi.getNotifications().enqueue(new Callback<ApiResponse<Map<String, List<NotificationModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<NotificationModel>>>> call,
                                   Response<ApiResponse<Map<String, List<NotificationModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<NotificationModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("notifications")) {
                        callback.onSuccess(body.getData().get("notifications"), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<NotificationModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void markNotificationRead(Integer notificationId, ApiCallback<Void> callback) {
        Map<String, Object> req = new HashMap<>();
        if (notificationId != null && notificationId > 0) {
            req.put("notification_id", notificationId);
        }

        mApi.markNotificationRead(req).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Void> body = response.body();
                    if (body.isSuccess()) {
                        callback.onSuccess(null, body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 10. Feedback ---

    public void submitFeedback(String category, int rating, String message, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("category", category);
        req.put("rating", rating);
        req.put("message", message);

        mApi.submitFeedback(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call,
                                   Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> body = response.body();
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
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- 11. Profile ---

    public void getProfile(ApiCallback<UserModel> callback) {
        mApi.getStudentProfile().enqueue(new Callback<ApiResponse<Map<String, UserModel>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, UserModel>>> call,
                                   Response<ApiResponse<Map<String, UserModel>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, UserModel>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("profile")) {
                        callback.onSuccess(body.getData().get("profile"), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, UserModel>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void submitProfileRequest(String mobileNumber, String location, String reason, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        Map<String, Object> changes = new HashMap<>();
        if (mobileNumber != null && !mobileNumber.trim().isEmpty()) {
            changes.put("mobile_number", mobileNumber.trim());
        }
        if (location != null && !location.trim().isEmpty()) {
            changes.put("location", location.trim());
        }
        req.put("requested_changes", changes);
        if (reason != null && !reason.trim().isEmpty()) {
            req.put("reason", reason.trim());
        }

        mApi.submitProfileRequest(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void submitFullProfileRequest(Map<String, Object> changes, String reason, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("requested_changes", changes != null ? changes : new HashMap<>());
        if (reason != null && !reason.trim().isEmpty()) {
            req.put("reason", reason.trim());
        }

        mApi.submitProfileRequest(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void getProfileRequests(ApiCallback<List<ProfileRequestModel>> callback) {
        mApi.getStudentProfileRequests().enqueue(new Callback<ApiResponse<Map<String, List<ProfileRequestModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<ProfileRequestModel>>>> call,
                                   Response<ApiResponse<Map<String, List<ProfileRequestModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<ProfileRequestModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("requests")) {
                        callback.onSuccess(body.getData().get("requests"), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<ProfileRequestModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void requestEmailChangeOtp(String newEmail, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("action", "REQUEST_OTP");
        req.put("new_email", newEmail);

        mApi.changeEmail(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void verifyAndChangeEmail(String newEmail, String otp, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("action", "VERIFY_AND_CHANGE");
        req.put("new_email", newEmail);
        req.put("otp", otp);

        mApi.changeEmail(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    public void requestMobileChange(String newMobile, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> req = new HashMap<>();
        req.put("new_mobile", newMobile);

        mApi.changeMobile(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network failure."));
            }
        });
    }

    // --- Error Parser Helper ---

    private String sanitizeNetworkError(Throwable t, String defaultFallback) {
        if (t != null && t.getMessage() != null) {
            android.util.Log.e("StudentRepository", "Network failure: " + t.getMessage(), t);
        }
        return "Unable to connect. Please verify that the server is online and your connection is active, then try again.";
    }

    private <T> void parseError(Response<?> response, ApiCallback<T> callback) {
        String errorMsg = "Server error occurred (HTTP " + response.code() + ")";
        String errorCode = "SERVER_ERROR";
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(errorJson).getAsJsonObject();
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
