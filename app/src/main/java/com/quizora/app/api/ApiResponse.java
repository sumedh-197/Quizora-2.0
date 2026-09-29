package com.quizora.app.api;

import com.google.gson.annotations.SerializedName;

/* loaded from: classes3.dex */
public class ApiResponse<T> {

    @SerializedName("data")
    private T data;

    @SerializedName("error_code")
    private String errorCode;

    @SerializedName("message")
    private String message;

    @SerializedName("success")
    private boolean success;

    public ApiResponse() {
    }

    public ApiResponse(boolean success, String message, String errorCode, T data) {
        this.success = success;
        this.message = message;
        this.errorCode = errorCode;
        this.data = data;
    }

    public boolean isSuccess() {
        return this.success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return this.message != null ? this.message : "";
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getErrorCode() {
        return this.errorCode != null ? this.errorCode : "";
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public T getData() {
        return this.data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
