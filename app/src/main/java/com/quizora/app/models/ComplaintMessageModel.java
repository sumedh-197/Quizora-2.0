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

    @SerializedName("attachment_urls")
    private java.util.List<String> attachmentUrlsList;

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

    public java.util.List<String> getAttachmentUrls() {
        java.util.List<String> list = new java.util.ArrayList<>();
        if (attachmentUrlsList != null && !attachmentUrlsList.isEmpty()) {
            for (String u : attachmentUrlsList) {
                if (u != null && !u.trim().isEmpty() && !"null".equalsIgnoreCase(u.trim())) {
                    list.add(u.trim());
                }
            }
            if (!list.isEmpty()) {
                return list;
            }
        }
        if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
            String trimmed = attachmentUrl.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                try {
                    org.json.JSONArray arr = new org.json.JSONArray(trimmed);
                    for (int i = 0; i < arr.length(); i++) {
                        String u = arr.optString(i);
                        if (u != null && !u.trim().isEmpty() && !"null".equalsIgnoreCase(u.trim())) {
                            list.add(u.trim());
                        }
                    }
                } catch (Exception ignored) {}
            }
            if (list.isEmpty()) {
                String[] parts = trimmed.split(",");
                for (String p : parts) {
                    String pt = p != null ? p.trim() : "";
                    if (!pt.isEmpty() && !"null".equalsIgnoreCase(pt)) {
                        list.add(pt);
                    }
                }
            }
        }
        return list;
    }

    public String getCreatedAt() { return createdAt != null ? createdAt : ""; }

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(senderRole);
    }

    public String getSenderFirstName() {
        return senderFirstName != null ? senderFirstName.trim() : "";
    }

    public void setSenderFirstName(String senderFirstName) {
        this.senderFirstName = senderFirstName;
    }

    public String getSenderLastName() {
        return senderLastName != null ? senderLastName.trim() : "";
    }

    public void setSenderLastName(String senderLastName) {
        this.senderLastName = senderLastName;
    }

    public void setId(int id) { this.id = id; }
    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }
    public void setMessage(String message) { this.message = message; }
    public void setAttachmentUrl(String attachmentUrl) { this.attachmentUrl = attachmentUrl; }
    public void setAttachmentUrlsList(java.util.List<String> attachmentUrlsList) { this.attachmentUrlsList = attachmentUrlsList; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getSenderName() {
        if (isAdmin()) {
            return "Support Team";
        }
        return ((senderFirstName != null ? senderFirstName : "") + " " + (senderLastName != null ? senderLastName : "")).trim();
    }
}
