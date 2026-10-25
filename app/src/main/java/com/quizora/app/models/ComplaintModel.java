package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class ComplaintModel implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("complaint_code")
    private String complaintCode;

    @SerializedName("category")
    private String category;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("status")
    private String status;

    @SerializedName("resolution_notes")
    private String resolutionNotes;

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("updated_at")
    private String updatedAt;

    @SerializedName("resolved_at")
    private String resolvedAt;

    @SerializedName("message_count")
    private int messageCount;

    @SerializedName("test_title")
    private String testTitle;

    @SerializedName("student_first_name")
    private String studentFirstName;

    @SerializedName("student_last_name")
    private String studentLastName;

    @SerializedName("student_email")
    private String studentEmail;

    @SerializedName("class_name")
    private String className;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getComplaintCode() { return complaintCode != null ? complaintCode : "CMP-" + id; }
    public void setComplaintCode(String complaintCode) { this.complaintCode = complaintCode; }

    public String getCategory() { return category != null ? category : "OTHER"; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title != null ? title : ""; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() {
        if (status == null || status.trim().isEmpty() || "0".equals(status.trim())) {
            return "OPEN";
        }
        String s = status.trim().toUpperCase();
        if ("RESOLVED".equals(s)) return "RESOLVED";
        if ("CLOSED".equals(s)) return "CLOSED";
        return "OPEN";
    }
    public void setStatus(String status) { this.status = status; }

    public String getNormalizedStatus() {
        return getStatus();
    }

    public boolean isOpen() {
        return "OPEN".equalsIgnoreCase(getStatus());
    }

    public boolean isReadOnly() {
        return !isOpen();
    }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    public String getCreatedAt() { return createdAt != null ? createdAt : ""; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt != null ? updatedAt : ""; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(String resolvedAt) { this.resolvedAt = resolvedAt; }

    public int getMessageCount() { return messageCount; }
    public void setMessageCount(int messageCount) { this.messageCount = messageCount; }

    public String getTestTitle() { return testTitle; }
    public void setTestTitle(String testTitle) { this.testTitle = testTitle; }

    public String getStudentFullName() {
        return ((studentFirstName != null ? studentFirstName : "") + " " + (studentLastName != null ? studentLastName : "")).trim();
    }

    public String getStudentFirstName() {
        if (studentFirstName != null && !studentFirstName.trim().isEmpty()) {
            return studentFirstName.trim();
        }
        return "";
    }

    public String getStudentLastName() {
        if (studentLastName != null && !studentLastName.trim().isEmpty()) {
            return studentLastName.trim();
        }
        return "";
    }

    public String getStudentEmail() { return studentEmail != null ? studentEmail : ""; }
    public String getClassName() { return className != null ? className : ""; }
}
