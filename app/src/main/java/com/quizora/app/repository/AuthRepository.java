package com.quizora.app.repository;

import android.content.Context;

import com.google.gson.Gson;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.LoginResponseData;
import com.quizora.app.models.RegistrationRequest;
import com.quizora.app.models.RegistrationResponseData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Authentication Repository handling register, login, OTP, and session.
 * Exposes clean callbacks returning parsed ApiResponse with exact error_code.
 */
public class AuthRepository {

    public interface ApiCallback<T> {
        void onSuccess(T data, String message);
        void onError(String errorCode, String message);
    }

    private final ApiEndpoints mApi;
    private final Gson mGson;
    private final Context mContext;

    public AuthRepository(Context context) {
        mContext = context != null ? context.getApplicationContext() : null;
        mApi = ApiClient.getEndpoints(context);
        mGson = new Gson();
    }

    public void login(String email, String password, ApiCallback<LoginResponseData> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("device_info", getDeviceModelString());

        mApi.login(body).enqueue(new Callback<ApiResponse<LoginResponseData>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponseData>> call, Response<ApiResponse<LoginResponseData>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<LoginResponseData> body = response.body();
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
            public void onFailure(Call<ApiResponse<LoginResponseData>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
            }
        });
    }

    public void register(RegistrationRequest req, ApiCallback<RegistrationResponseData> callback) {
        mApi.register(req).enqueue(new Callback<ApiResponse<RegistrationResponseData>>() {
            @Override
            public void onResponse(Call<ApiResponse<RegistrationResponseData>> call, Response<ApiResponse<RegistrationResponseData>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<RegistrationResponseData> body = response.body();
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
            public void onFailure(Call<ApiResponse<RegistrationResponseData>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
            }
        });
    }

    public void verifyOtp(String email, String otp, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("otp", otp);

        mApi.verifyOtp(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
            }
        });
    }

    public void resendOtp(String email, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);

        mApi.resendOtp(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
            }
        });
    }

    public void getActiveClasses(ApiCallback<List<ClassModel>> callback) {
        mApi.getPublicClasses().enqueue(new Callback<ApiResponse<Map<String, List<ClassModel>>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, List<ClassModel>>>> call,
                                   Response<ApiResponse<Map<String, List<ClassModel>>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, List<ClassModel>>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("classes")) {
                        callback.onSuccess(body.getData().get("classes"), body.getMessage());
                    } else {
                        callback.onError(body.getErrorCode(), body.getMessage());
                    }
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, List<ClassModel>>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Failed to load classes from server."));
            }
        });
    }

    public void logout(ApiCallback<Map<String, Object>> callback) {
        Runnable executeServerLogout = () -> {
            mApi.logout().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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
                    callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
                }
            });
        };

        if (mContext != null) {
            com.quizora.app.notifications.NotificationTokenManager.deactivateTokenOnLogout(mContext, executeServerLogout);
        } else {
            executeServerLogout.run();
        }
    }

    public void forgotPassword(String email, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);

        mApi.forgotPassword(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void resetPassword(String email, String token, String newPassword, ApiCallback<Map<String, Object>> callback) {
        resetPassword(email, token, newPassword, newPassword, callback);
    }

    public void resetPassword(String email, String token, String newPassword, String confirmPassword, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("token", token);
        body.put("otp", token);
        body.put("new_password", newPassword);
        body.put("confirm_password", confirmPassword != null ? confirmPassword : newPassword);

        mApi.resetPassword(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void changePassword(String oldPassword, String newPassword, ApiCallback<Map<String, Object>> callback) {
        changePassword(oldPassword, newPassword, newPassword, callback);
    }

    public void changePassword(String oldPassword, String newPassword, String confirmPassword, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("old_password", oldPassword);
        body.put("current_password", oldPassword);
        body.put("new_password", newPassword);
        body.put("confirm_password", confirmPassword != null ? confirmPassword : newPassword);

        mApi.changePassword(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void setPin(String pin, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("pin", pin);
        body.put("confirm_pin", pin);

        mApi.setPin(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void changePin(String oldPin, String newPin, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("old_pin", oldPin);
        body.put("current_pin", oldPin);
        body.put("new_pin", newPin);
        body.put("confirm_pin", newPin);

        mApi.changePin(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void forgotPin(String email, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);

        mApi.forgotPin(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    public void resetPin(String email, String otp, String newPin, ApiCallback<Map<String, Object>> callback) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("otp", otp);
        body.put("new_pin", newPin);
        body.put("confirm_pin", newPin);

        mApi.resetPin(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> res = response.body();
                    if (res.isSuccess()) {
                        callback.onSuccess(res.getData(), res.getMessage());
                    } else {
                        callback.onError(res.getErrorCode(), res.getMessage());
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

    /**
     * Kept for backwards-compatible call signature if referenced, delegating to active classes call.
     */
    public void getInitialRegistrationClasses(ApiCallback<List<ClassModel>> callback) {
        getActiveClasses(callback);
    }

    public void getSessions(ApiCallback<Map<String, Object>> callback) {
        mApi.getSessions().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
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

    public void revokeOtherSessions(ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("action", "revoke_other_sessions");
        mApi.manageSessions(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> resBody = response.body();
                    if (resBody.isSuccess()) {
                        callback.onSuccess(resBody.getData(), resBody.getMessage());
                    } else {
                        callback.onError(resBody.getErrorCode(), resBody.getMessage());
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

    public void revokeSession(int sessionId, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("action", "revoke_session");
        body.put("session_id", sessionId);
        mApi.manageSessions(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> resBody = response.body();
                    if (resBody.isSuccess()) {
                        callback.onSuccess(resBody.getData(), resBody.getMessage());
                    } else {
                        callback.onError(resBody.getErrorCode(), resBody.getMessage());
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

    public void verifySession(ApiCallback<com.quizora.app.models.UserModel> callback) {
        mApi.verifySession().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<Map<String, Object>> body = response.body();
                    if (body.isSuccess() && body.getData() != null && body.getData().containsKey("user")) {
                        try {
                            String userJson = mGson.toJson(body.getData().get("user"));
                            com.quizora.app.models.UserModel user = mGson.fromJson(userJson, com.quizora.app.models.UserModel.class);
                            callback.onSuccess(user, body.getMessage());
                            return;
                        } catch (Exception e) {
                            callback.onError("PARSING_ERROR", "Failed to parse user session.");
                            return;
                        }
                    }
                    callback.onError(body.getErrorCode() != null ? body.getErrorCode() : "INVALID_RESPONSE", body.getMessage());
                } else {
                    parseError(response, callback);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", sanitizeNetworkError(t, "Network connection failed."));
            }
        });
    }

    private String sanitizeNetworkError(Throwable t, String defaultFallback) {
        if (t != null) {
            String exType = t.getClass().getSimpleName();
            String exMsg = t.getMessage() != null ? t.getMessage() : "Unknown";
            Throwable cause = t.getCause();
            String causeStr = cause != null ? (" -> " + cause.getClass().getSimpleName() + ": " + cause.getMessage()) : "";
            android.util.Log.e("QuizoraNet", "Network Transport Failure [" + exType + "]: " + exMsg + causeStr, t);

            if (t instanceof java.net.UnknownHostException) {
                return "Unable to resolve server address. Please verify your internet connection.";
            } else if (t instanceof java.net.SocketTimeoutException) {
                return "Server connection timed out. Please check your network speed and try again.";
            } else if (t instanceof javax.net.ssl.SSLException) {
                return "Secure connection failed (SSL/TLS). Please verify your date/time settings and network.";
            } else if (t instanceof com.google.gson.JsonSyntaxException) {
                return "Server returned unexpected format. Please tap Retry to reload.";
            } else if (t instanceof java.io.IOException) {
                String msg = t.getMessage();
                if (msg != null && (msg.contains("non-JSON") || msg.contains("HTML") || msg.contains("challenge"))) {
                    return "Security verification in progress. Please tap Retry to complete.";
                }
            }
        }
        return "Unable to connect. Please verify that the server is online and your connection is active, then try again.";
    }

    private <T> void parseError(Response<?> response, ApiCallback<T> callback) {
        int code = response.code();
        android.util.Log.e("QuizoraNet", "API HTTP Error Response: HTTP " + code);
        try {
            if (response.errorBody() != null) {
                String errorJson = response.errorBody().string();
                android.util.Log.e("QuizoraNet", "<-- HTTP " + code + " Error Body: " + errorJson);
                ApiResponse<?> errResp = mGson.fromJson(errorJson, ApiResponse.class);
                if (errResp != null && errResp.getMessage() != null && !errResp.getMessage().isEmpty()) {
                    callback.onError(errResp.getErrorCode() != null ? errResp.getErrorCode() : ("HTTP_" + code), errResp.getMessage());
                    return;
                }
            }
        } catch (Exception e) {
            android.util.Log.e("QuizoraNet", "Error parsing error body: " + e.getMessage());
        }

        String userFriendlyMessage;
        switch (code) {
            case 400:
                userFriendlyMessage = "Request was rejected by server (HTTP 400). Please retry.";
                break;
            case 401:
                userFriendlyMessage = "Unauthorized request. Please log in again.";
                break;
            case 403:
                userFriendlyMessage = "Access forbidden by server. Please try again later.";
                break;
            case 404:
                userFriendlyMessage = "Service endpoint not found on server.";
                break;
            case 500:
            case 502:
            case 503:
            case 504:
                userFriendlyMessage = "Server encountered an internal error. Please try again shortly.";
                break;
            default:
                userFriendlyMessage = "Server returned error (HTTP " + code + "). Please try again.";
                break;
        }
        callback.onError("HTTP_" + code, userFriendlyMessage);
    }

    public static String getDeviceModelString() {
        String manufacturer = android.os.Build.MANUFACTURER;
        String model = android.os.Build.MODEL;
        if (model == null || model.trim().isEmpty()) model = "Android Device";
        if (manufacturer == null || manufacturer.trim().isEmpty() || "unknown".equalsIgnoreCase(manufacturer.trim())) {
            return model;
        }
        String cleanMan = manufacturer.trim();
        String cleanModel = model.trim();
        if (cleanModel.toLowerCase(java.util.Locale.ROOT).startsWith(cleanMan.toLowerCase(java.util.Locale.ROOT))) {
            return Character.toUpperCase(cleanModel.charAt(0)) + cleanModel.substring(1);
        }
        return Character.toUpperCase(cleanMan.charAt(0)) + cleanMan.substring(1) + " " + cleanModel;
    }
}
