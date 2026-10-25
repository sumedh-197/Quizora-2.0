package com.quizora.app.repository;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.models.HelpFaqModel;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SupportRepository {

    public interface ApiCallback<T> {
        void onSuccess(T data, String message);
        void onError(String errorCode, String message);
    }

    public static class ParsedError {
        public final String code;
        public final String message;

        public ParsedError(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    public static ParsedError parseResponseError(Response<?> response, String defaultCode, String defaultMsg) {
        if (response == null) {
            return new ParsedError(defaultCode != null ? defaultCode : "UNKNOWN_ERROR", defaultMsg != null ? defaultMsg : "An error occurred");
        }
        int httpCode = response.code();
        String extractedCode = "HTTP_" + httpCode;
        String extractedMsg = null;

        try {
            if (response.errorBody() != null) {
                String errorStr = response.errorBody().string();
                if (errorStr != null && !errorStr.trim().isEmpty()) {
                    try {
                        org.json.JSONObject obj = new org.json.JSONObject(errorStr);
                        if (obj.has("error_code") && !obj.isNull("error_code")) {
                            extractedCode = obj.optString("error_code");
                        }
                        if (obj.has("message") && !obj.isNull("message")) {
                            extractedMsg = obj.optString("message");
                        }
                    } catch (org.json.JSONException ignored) {
                        if (errorStr.contains("<title>")) {
                            int start = errorStr.indexOf("<title>") + 7;
                            int end = errorStr.indexOf("</title>", start);
                            if (end > start) {
                                extractedMsg = "Server error: " + errorStr.substring(start, end).trim();
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        if (extractedMsg == null || extractedMsg.trim().isEmpty()) {
            if (httpCode == 401 || httpCode == 403) {
                extractedMsg = "Session expired or access denied (" + httpCode + ").";
            } else if (httpCode == 413) {
                extractedMsg = "Image exceeds server upload size limit (HTTP 413).";
            } else if (httpCode == 422) {
                extractedMsg = "Validation failed on server (HTTP 422).";
            } else if (httpCode >= 500) {
                extractedMsg = "Server error (HTTP " + httpCode + "). Please try again later.";
            } else {
                extractedMsg = defaultMsg != null ? defaultMsg : ("Request failed (HTTP " + httpCode + ")");
            }
        }

        return new ParsedError(extractedCode, extractedMsg);
    }

    private final ApiEndpoints endpoints;
    private final Gson gson = new Gson();

    public SupportRepository(Context context) {
        this.endpoints = ApiClient.getEndpoints(context);
    }

    public void getHelpFaqs(String lang, ApiCallback<List<HelpFaqModel>> callback) {
        this.endpoints.getHelpFaqs(lang).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Map<String, Object> data = response.body().getData();
                    List<HelpFaqModel> faqs = new ArrayList<>();
                    if (data != null && data.containsKey("faqs")) {
                        Type listType = new TypeToken<List<HelpFaqModel>>() {}.getType();
                        faqs = gson.fromJson(gson.toJson(data.get("faqs")), listType);
                    }
                    callback.onSuccess(faqs, response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to load FAQs";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void sendChatMessage(Map<String, Object> request, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.sendChatMessage(request).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to process chat message";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void createComplaint(Map<String, Object> request, ApiCallback<ComplaintModel> callback) {
        this.endpoints.createComplaint(request).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    ComplaintModel complaint = gson.fromJson(gson.toJson(response.body().getData()), ComplaintModel.class);
                    callback.onSuccess(complaint, response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "CREATE_FAILED", "Failed to submit complaint");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getComplaints(String status, String search, ApiCallback<List<ComplaintModel>> callback) {
        this.endpoints.getComplaints(status, search).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Map<String, Object> data = response.body().getData();
                    List<ComplaintModel> list = new ArrayList<>();
                    if (data != null && data.containsKey("complaints")) {
                        Type listType = new TypeToken<List<ComplaintModel>>() {}.getType();
                        list = gson.fromJson(gson.toJson(data.get("complaints")), listType);
                    }
                    callback.onSuccess(list, response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "LOAD_FAILED", "Failed to load complaints");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getComplaintDetails(int complaintId, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.getComplaintDetails(complaintId).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "DETAILS_FAILED", "Failed to load complaint details");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void replyToComplaint(int complaintId, String message, ApiCallback<Map<String, Object>> callback) {
        replyToComplaint(complaintId, message, (List<String>) null, callback);
    }

    public void replyToComplaint(int complaintId, String message, String attachmentUrl, ApiCallback<Map<String, Object>> callback) {
        List<String> list = null;
        if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
            list = new ArrayList<>();
            list.add(attachmentUrl.trim());
        }
        replyToComplaint(complaintId, message, list, callback);
    }

    public void replyToComplaint(int complaintId, String message, List<String> attachmentUrls, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("complaint_id", complaintId);
        body.put("message", message);
        if (attachmentUrls != null && !attachmentUrls.isEmpty()) {
            body.put("attachment_urls", attachmentUrls);
            body.put("attachment_url", attachmentUrls.get(0));
        }
        this.endpoints.replyToComplaint(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "REPLY_FAILED", "Failed to send reply");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void uploadComplaintImage(byte[] imageBytes, String filename, String mimeType, ApiCallback<Map<String, Object>> callback) {
        uploadComplaintImage(0, imageBytes, filename, mimeType, callback);
    }

    public void uploadComplaintImage(int complaintId, byte[] imageBytes, String filename, String mimeType, ApiCallback<Map<String, Object>> callback) {
        RequestBody cidBody = RequestBody.create(MediaType.parse("text/plain"), String.valueOf(complaintId));
        RequestBody fileBody = RequestBody.create(MediaType.parse(mimeType != null ? mimeType : "image/jpeg"), imageBytes);
        MultipartBody.Part part = MultipartBody.Part.createFormData("image", filename != null ? filename : "attachment.jpg", fileBody);
        this.endpoints.uploadComplaintImage(cidBody, part).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "UPLOAD_ERROR", "Failed to upload image");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getAdminComplaints(String status, String category, String search, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.getAdminComplaints(status, category, search).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "ADMIN_LOAD_FAILED", "Failed to load admin complaints");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void adminReplyToComplaint(int complaintId, String message, ApiCallback<Map<String, Object>> callback) {
        adminReplyToComplaint(complaintId, message, (List<String>) null, callback);
    }

    public void adminReplyToComplaint(int complaintId, String message, String attachmentUrl, ApiCallback<Map<String, Object>> callback) {
        List<String> list = null;
        if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
            list = new ArrayList<>();
            list.add(attachmentUrl.trim());
        }
        adminReplyToComplaint(complaintId, message, list, callback);
    }

    public void adminReplyToComplaint(int complaintId, String message, List<String> attachmentUrls, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("complaint_id", complaintId);
        body.put("message", message);
        if (attachmentUrls != null && !attachmentUrls.isEmpty()) {
            body.put("attachment_urls", attachmentUrls);
            body.put("attachment_url", attachmentUrls.get(0));
        }
        this.endpoints.adminReplyToComplaint(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "ADMIN_REPLY_FAILED", "Failed to post admin reply");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void updateAdminComplaintStatus(int complaintId, String status, String notes, ApiCallback<Map<String, Object>> callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("complaint_id", complaintId);
        body.put("status", status);
        if (notes != null) {
            body.put("resolution_notes", notes);
        }
        this.endpoints.updateAdminComplaintStatus(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    ParsedError pe = parseResponseError(response, "STATUS_UPDATE_FAILED", "Failed to update complaint status");
                    callback.onError(pe.code, pe.message);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getAdminHelpArticles(ApiCallback<Map<String, Object>> callback) {
        this.endpoints.getAdminHelpArticles().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to load help articles";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void updateAdminHelpArticle(Map<String, Object> req, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.updateAdminHelpArticle(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to save help article";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getAdminFaqs(ApiCallback<Map<String, Object>> callback) {
        this.endpoints.getAdminFaqs().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to load FAQs";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void saveAdminFaq(Map<String, Object> req, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.saveAdminFaq(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to save FAQ";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void deleteAdminFaq(int faqId, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.deleteAdminFaq(faqId).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to delete FAQ";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void getAdminCategories(ApiCallback<Map<String, Object>> callback) {
        this.endpoints.getAdminCategories().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to load categories";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }

    public void saveAdminCategory(Map<String, Object> req, ApiCallback<Map<String, Object>> callback) {
        this.endpoints.saveAdminCategory(req).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    callback.onSuccess(response.body().getData(), response.body().getMessage());
                } else {
                    String errCode = response.body() != null ? response.body().getErrorCode() : "ERROR_" + response.code();
                    String msg = response.body() != null ? response.body().getMessage() : "Failed to save category";
                    callback.onError(errCode, msg);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {
                callback.onError("NETWORK_ERROR", t.getMessage() != null ? t.getMessage() : "Network connection failed");
            }
        });
    }
}
