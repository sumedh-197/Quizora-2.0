package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class RegistrationResponseData {

    @SerializedName("user_id")
    private int userId;

    @SerializedName("email")
    private String email;

    @SerializedName("approval_status")
    private String approvalStatus;

    @SerializedName("requires_otp")
    private boolean requiresOtp;

    @SerializedName("is_email_verified")
    private boolean isEmailVerified;

    public RegistrationResponseData() {}

    public int getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getApprovalStatus() { return approvalStatus; }
    public boolean isRequiresOtp() { return requiresOtp; }
    public boolean isEmailVerified() { return isEmailVerified; }
}
