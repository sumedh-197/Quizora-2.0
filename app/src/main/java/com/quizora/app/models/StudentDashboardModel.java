package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class StudentDashboardModel {

    @SerializedName("student")
    private StudentInfo student;

    @SerializedName("stats")
    private DashboardStats stats;

    @SerializedName("active_test")
    private ActiveAttempt activeTest;

    @SerializedName("recent_attempts")
    private List<RecentAttempt> recentAttempts;

    public StudentInfo getStudent() {
        return student;
    }

    public DashboardStats getStats() {
        return stats;
    }

    public ActiveAttempt getActiveTest() {
        return activeTest;
    }

    public List<RecentAttempt> getRecentAttempts() {
        return recentAttempts;
    }

    public static class StudentInfo {
        @SerializedName("name")
        private String name;

        @SerializedName("email")
        private String email;

        @SerializedName("class_name")
        private String className;

        public String getName() {
            return name != null ? name : "";
        }

        public String getEmail() {
            return email != null ? email : "";
        }

        public String getClassName() {
            return className != null ? className : "";
        }
    }

    public static class DashboardStats {
        @SerializedName("available_tests_count")
        private int availableTestsCount;

        @SerializedName("completed_tests_count")
        private int completedTestsCount;

        @SerializedName("unread_notifications")
        private int unreadNotifications;

        public int getAvailableTestsCount() {
            return availableTestsCount;
        }

        public int getCompletedTestsCount() {
            return completedTestsCount;
        }

        public int getUnreadNotifications() {
            return unreadNotifications;
        }
    }

    public static class ActiveAttempt {
        @SerializedName("attempt_id")
        private int attemptId;

        @SerializedName("test_id")
        private int testId;

        @SerializedName("server_deadline")
        private String serverDeadline;

        @SerializedName("title")
        private String title;

        @SerializedName("subject")
        private String subject;

        @SerializedName("duration_minutes")
        private int durationMinutes;

        public int getAttemptId() {
            return attemptId;
        }

        public int getTestId() {
            return testId;
        }

        public String getServerDeadline() {
            return serverDeadline;
        }

        public String getTitle() {
            return title != null ? title : "";
        }

        public String getSubject() {
            return subject != null ? subject : "";
        }

        public int getDurationMinutes() {
            return durationMinutes;
        }
    }

    public static class RecentAttempt {
        @SerializedName("attempt_id")
        private int attemptId;

        @SerializedName("test_id")
        private int testId;

        @SerializedName("title")
        private String title;

        @SerializedName("subject")
        private String subject;

        @SerializedName("status")
        private String status;

        @SerializedName("submission_time")
        private String submissionTime;

        @SerializedName("is_result_published")
        private boolean isResultPublished;

        @SerializedName("score")
        private Double score;

        @SerializedName("percentage")
        private Double percentage;

        @SerializedName("total_marks")
        private Double totalMarks;

        public int getAttemptId() {
            return attemptId;
        }

        public int getTestId() {
            return testId;
        }

        public String getTitle() {
            return title != null ? title : "";
        }

        public String getSubject() {
            return subject != null ? subject : "";
        }

        public String getStatus() {
            return status != null ? status : "";
        }

        public String getSubmissionTime() {
            return submissionTime != null ? submissionTime : "";
        }

        public boolean isResultPublished() {
            return isResultPublished;
        }

        public Double getScore() {
            return score;
        }

        public Double getPercentage() {
            return percentage;
        }

        public Double getTotalMarks() {
            return totalMarks;
        }
    }
}
