package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class AdminTestAttemptsResponse {

    @SerializedName("test")
    private TestMetadata test;

    @SerializedName("stats")
    private TestStats stats;

    @SerializedName("attempts")
    private List<AdminAttemptModel> attempts;

    public TestMetadata getTest() {
        return test;
    }

    public TestStats getStats() {
        return stats;
    }

    public List<AdminAttemptModel> getAttempts() {
        return attempts != null ? attempts : new ArrayList<>();
    }

    public static class TestStats {
        @SerializedName("assigned_students")
        private int assignedStudents;

        @SerializedName("attempted_students")
        private int attemptedStudents;

        @SerializedName("completed_students")
        private int completedStudents;

        @SerializedName("in_progress_students")
        private int inProgressStudents;

        @SerializedName("not_attempted_students")
        private int notAttemptedStudents;

        @SerializedName("highest_score")
        private double highestScore;

        @SerializedName("lowest_score")
        private double lowestScore;

        @SerializedName("average_score")
        private double averageScore;

        @SerializedName("completion_rate")
        private double completionRate;

        public int getAssignedStudents() {
            return assignedStudents;
        }

        public int getAttemptedStudents() {
            return attemptedStudents;
        }

        public int getCompletedStudents() {
            return completedStudents;
        }

        public int getInProgressStudents() {
            return inProgressStudents;
        }

        public int getNotAttemptedStudents() {
            return notAttemptedStudents;
        }

        public double getHighestScore() {
            return highestScore;
        }

        public double getLowestScore() {
            return lowestScore;
        }

        public double getAverageScore() {
            return averageScore;
        }

        public double getCompletionRate() {
            return completionRate;
        }
    }

    public static class TestMetadata {
        @SerializedName("id")
        private int id;

        @SerializedName("title")
        private String title;

        @SerializedName("subject")
        private String subject;

        @SerializedName("total_marks")
        private double totalMarks;

        @SerializedName("is_result_published")
        private boolean isResultPublished;

        @SerializedName("result_mode")
        private String resultMode;

        @SerializedName("status")
        private String status;

        public int getId() {
            return id;
        }

        public String getTitle() {
            return title != null ? title : "";
        }

        public String getSubject() {
            return subject != null ? subject : "";
        }

        public double getTotalMarks() {
            return totalMarks;
        }

        public boolean isResultPublished() {
            return isResultPublished;
        }

        public void setResultPublished(boolean resultPublished) {
            isResultPublished = resultPublished;
        }

        public String getResultMode() {
            return resultMode != null ? resultMode : "MANUAL";
        }

        public String getStatus() {
            return status != null ? status : "DRAFT";
        }
    }
}
