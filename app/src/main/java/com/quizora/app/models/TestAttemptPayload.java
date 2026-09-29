package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class TestAttemptPayload {

    @SerializedName("attempt_id")
    private int attemptId;

    @SerializedName("test_id")
    private int testId;

    @SerializedName("title")
    private String title;

    @SerializedName("server_deadline")
    private String serverDeadline;

    @SerializedName("remaining_seconds")
    private long remainingSeconds;

    @SerializedName("duration_minutes")
    private int durationMinutes;

    @SerializedName("negative_mark_per_question")
    private double negativeMarkPerQuestion;

    @SerializedName("questions")
    private List<AttemptQuestion> questions;

    public int getAttemptId() {
        return attemptId;
    }

    public int getTestId() {
        return testId;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public String getServerDeadline() {
        return serverDeadline != null ? serverDeadline : "";
    }

    public long getRemainingSeconds() {
        return remainingSeconds;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public double getNegativeMarkPerQuestion() {
        return negativeMarkPerQuestion;
    }

    public List<AttemptQuestion> getQuestions() {
        return questions;
    }

    public static class AttemptQuestion {
        @SerializedName("question_id")
        private int questionId;

        @SerializedName("question_order")
        private int questionOrder;

        @SerializedName("question_type")
        private String questionType; // "SINGLE_MCQ", "MULTI_MCQ", "TRUE_FALSE"

        @SerializedName("question_text")
        private String questionText;

        @SerializedName("marks")
        private double marks;

        @SerializedName("options")
        private List<QuestionOption> options;

        @SerializedName("selected_option_ids")
        private List<Integer> selectedOptionIds;

        @SerializedName("is_marked_for_review")
        private boolean isMarkedForReview;

        public int getQuestionId() {
            return questionId;
        }

        public int getQuestionOrder() {
            return questionOrder;
        }

        public String getQuestionType() {
            return questionType != null ? questionType : "SINGLE_MCQ";
        }

        public String getQuestionText() {
            return questionText != null ? questionText : "";
        }

        public double getMarks() {
            return marks;
        }

        public List<QuestionOption> getOptions() {
            return options;
        }

        public List<Integer> getSelectedOptionIds() {
            return selectedOptionIds;
        }

        public void setSelectedOptionIds(List<Integer> selectedOptionIds) {
            this.selectedOptionIds = selectedOptionIds;
        }

        public boolean isMarkedForReview() {
            return isMarkedForReview;
        }

        public void setMarkedForReview(boolean markedForReview) {
            isMarkedForReview = markedForReview;
        }
    }

    public static class QuestionOption {
        @SerializedName("option_id")
        private int optionId;

        @SerializedName("option_text")
        private String optionText;

        @SerializedName("option_order")
        private int optionOrder;

        public int getOptionId() {
            return optionId;
        }

        public String getOptionText() {
            return optionText != null ? optionText : "";
        }

        public int getOptionOrder() {
            return optionOrder;
        }
    }
}
