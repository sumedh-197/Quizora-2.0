package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class AdminAssignmentModel {

    @SerializedName("assignment_id")
    private int assignmentId;

    @SerializedName("assigned_at")
    private String assignedAt;

    @SerializedName("student_id")
    private int studentId;

    @SerializedName("first_name")
    private String firstName;

    @SerializedName("middle_name")
    private String middleName;

    @SerializedName("last_name")
    private String lastName;

    @SerializedName("email")
    private String email;

    @SerializedName("class_name")
    private String className;

    @SerializedName("assignment_source")
    private String assignmentSource;

    @SerializedName("source_group_name")
    private String sourceGroupName;

    @SerializedName("attempt_id")
    private Integer attemptId;

    @SerializedName("mobile_number")
    private String mobileNumber;

    @SerializedName("submission_time")
    private String submissionTime;

    @SerializedName("attempt_status")
    private String attemptStatus;

    @SerializedName("score")
    private Double score;

    @SerializedName("percentage")
    private Double percentage;

    public String getMobileNumber() {
        return mobileNumber != null ? mobileNumber : "";
    }

    public String getSubmissionTime() {
        return submissionTime != null ? submissionTime : "";
    }

    public int getAssignmentId() {
        return assignmentId;
    }

    public String getAssignedAt() {
        return assignedAt != null ? assignedAt : "";
    }

    public int getStudentId() {
        return studentId;
    }

    public String getFirstName() {
        return firstName != null ? firstName : "";
    }

    public String getMiddleName() {
        return middleName != null ? middleName : "";
    }

    public String getLastName() {
        return lastName != null ? lastName : "";
    }

    public String getFullName() {
        StringBuilder sb = new StringBuilder();
        if (firstName != null && !firstName.trim().isEmpty()) sb.append(firstName.trim());
        if (middleName != null && !middleName.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(middleName.trim());
        }
        if (lastName != null && !lastName.trim().isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(lastName.trim());
        }
        return sb.toString();
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public String getClassName() {
        return className != null ? className : "Unassigned";
    }

    public String getAssignmentSource() {
        return assignmentSource != null ? assignmentSource : "INDIVIDUAL";
    }

    public String getSourceGroupName() {
        return sourceGroupName != null ? sourceGroupName : "";
    }

    public Integer getAttemptId() {
        return attemptId;
    }

    public String getAttemptStatus() {
        return attemptStatus != null ? attemptStatus : "";
    }

    public Double getScore() {
        return score;
    }

    public Double getPercentage() {
        return percentage;
    }
}
