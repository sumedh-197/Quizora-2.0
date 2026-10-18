package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class ComplaintMessageModel implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("complaint_id")
    private int complaintId;

    @SerializedName("sender_id")
    private int senderId;

    @SerializedName("sender_role")
    private String senderRole;

    @SerializedName("message")
    private String message;

    @SerializedName("attachment_url")
    private String attachmentUrl;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("sender_first_name")
    private String senderFirstName;

    @SerializedName("sender_last_name")
    private String senderLastName;

    public int getId() { return id; }
    public int getComplaintId() { return complaintId; }
    public int getSenderId() { return senderId; }
    public String getSenderRole() { return senderRole != null ? senderRole : "STUDENT"; }
    public String getMessage() { return message != null ? message : ""; }
    public String getAttachmentUrl() { return attachmentUrl; }
    public String getCreatedAt() { return createdAt != null ? createdAt : ""; }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(senderRole);
    }

    public String getSenderName() {
        if (isAdmin()) {
            return "Administrator";
        }
        return ((senderFirstName != null ? senderFirstName : "") + " " + (senderLastName != null ? senderLastName : "")).trim();
    }
}
