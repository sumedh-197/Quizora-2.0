package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class AdminDashboardModel {

    @SerializedName("stats")
    private DashboardStats stats;

    @SerializedName("recent_students")
    private List<RecentStudent> recentStudents;

    @SerializedName("recent_attempts")
    private List<RecentAttempt> recentAttempts;

    public AdminDashboardModel() {}

    public DashboardStats getStats() {
        return stats;
    }

    public List<RecentStudent> getRecentStudents() {
        return recentStudents;
    }

    public List<RecentAttempt> getRecentAttempts() {
        return recentAttempts;
    }

    public static class DashboardStats {
        @SerializedName("total_students")
        private int totalStudents;

        @SerializedName("pending_approvals")
        private int pendingApprovals;

        @SerializedName("total_tests")
        private int totalTests;

        @SerializedName("published_tests")
        private int publishedTests;

        @SerializedName("total_attempts")
        private int totalAttempts;

        @SerializedName("unresolved_feedback")
        private int unresolvedFeedback;

        public int getTotalStudents() { return totalStudents; }
        public int getPendingApprovals() { return pendingApprovals; }
        public int getTotalTests() { return totalTests; }
        public int getPublishedTests() { return publishedTests; }
        public int getTotalAttempts() { return totalAttempts; }
        public int getUnresolvedFeedback() { return unresolvedFeedback; }
    }

    public static class RecentStudent {
        @SerializedName("id")
        private int id;

        @SerializedName("first_name")
        private String firstName;

        @SerializedName("last_name")
        private String lastName;

        @SerializedName("email")
        private String email;

        @SerializedName("approval_status")
        private String approvalStatus;

        @SerializedName("created_at")
        private String createdAt;

        @SerializedName("class_name")
        private String className;

        public int getId() { return id; }
        public String getFirstName() { return firstName != null ? firstName : ""; }
        public String getLastName() { return lastName != null ? lastName : ""; }
        public String getFullName() { return getFirstName() + " " + getLastName(); }
        public String getEmail() { return email != null ? email : ""; }
        public String getApprovalStatus() { return approvalStatus != null ? approvalStatus : "PENDING"; }
        public String getCreatedAt() { return createdAt != null ? createdAt : ""; }
        public String getClassName() { return className != null ? className : ""; }
    }

    public static class RecentAttempt {
        @SerializedName("id")
        private int id;

        @SerializedName("test_id")
        private int testId;

        @SerializedName("submission_time")
        private String submissionTime;

        @SerializedName("score")
        private Double score;

        @SerializedName("percentage")
        private Double percentage;

        @SerializedName("total_marks")
        private Double totalMarks;

        @SerializedName("title")
        private String title;

        @SerializedName("first_name")
        private String firstName;

        @SerializedName("last_name")
        private String lastName;

        public int getId() { return id; }
        public int getTestId() { return testId; }
        public String getSubmissionTime() { return submissionTime != null ? submissionTime : ""; }
        public Double getScore() { return score; }
        public Double getPercentage() { return percentage; }
        public Double getTotalMarks() { return totalMarks; }
        public String getTitle() { return title != null ? title : ""; }
        public String getStudentName() {
            return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
        }
    }
}
