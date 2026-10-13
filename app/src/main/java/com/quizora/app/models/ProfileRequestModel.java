package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.Map;

public class ProfileRequestModel implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("requested_changes")
    private Map<String, Object> requestedChanges;

    @SerializedName("reason")
    private String reason;

    @SerializedName("status")
    private String status;

    @SerializedName("admin_remarks")
    private String adminRemarks;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("reviewed_at")
    private String reviewedAt;

    public ProfileRequestModel() {}

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Map<String, Object> getRequestedChanges() {
        return requestedChanges;
    }

    public void setRequestedChanges(Map<String, Object> requestedChanges) {
        this.requestedChanges = requestedChanges;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status != null ? status : "PENDING";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAdminRemarks() {
        return adminRemarks;
    }

    public void setAdminRemarks(String adminRemarks) {
        this.adminRemarks = adminRemarks;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(String reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String getChangesSummary() {
        if (requestedChanges == null || requestedChanges.isEmpty()) {
            return "No specific fields";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> entry : requestedChanges.entrySet()) {
            String key = entry.getKey();
            String readableKey;
            switch (key) {
                case "first_name":
                    readableKey = "First Name";
                    break;
                case "middle_name":
                    readableKey = "Middle Name";
                    break;
                case "last_name":
                    readableKey = "Last Name";
                    break;
                case "mobile_number":
                    readableKey = "Mobile";
                    break;
                case "location":
                    readableKey = "Location";
                    break;
                case "class_id":
                    readableKey = "Class ID";
                    break;
                default:
                    readableKey = key;
                    break;
            }
            if (sb.length() > 0) {
                sb.append(" • ");
            }
            sb.append(readableKey).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }
}
