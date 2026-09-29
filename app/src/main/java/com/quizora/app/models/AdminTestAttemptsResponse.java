package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class AdminTestAttemptsResponse {

    @SerializedName("test")
    private TestMetadata test;

    @SerializedName("attempts")
    private List<AdminAttemptModel> attempts;

    public TestMetadata getTest() {
        return test;
    }

    public List<AdminAttemptModel> getAttempts() {
        return attempts != null ? attempts : new ArrayList<>();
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
