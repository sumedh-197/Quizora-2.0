package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class HistoryAttemptModel {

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

    @SerializedName("duration_minutes")
    private int durationMinutes;

    @SerializedName("time_taken_seconds")
    private int timeTakenSeconds;

    @SerializedName("is_result_published")
    private boolean isResultPublished;

    @SerializedName("total_questions")
    private int totalQuestions;

    @SerializedName("question_count")
    private Integer questionCount;

    @SerializedName("total_marks")
    private Double totalMarks;

    @SerializedName("score")
    private Double score;

    @SerializedName("percentage")
    private Double percentage;

    @SerializedName("correct_count")
    private Integer correctCount;

    @SerializedName("wrong_count")
    private Integer wrongCount;

    @SerializedName("unanswered_count")
    private Integer unansweredCount;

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

    public int getTimeTakenSeconds() {
        return timeTakenSeconds;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isResultPublished() {
        return isResultPublished;
    }

    public int getTotalQuestions() {
        if (totalQuestions > 0) {
            return totalQuestions;
        }
        if (questionCount != null && questionCount > 0) {
            return questionCount;
        }
        return totalQuestions;
    }

    public Double getTotalMarks() {
        return totalMarks;
    }

    public Double getScore() {
        return score;
    }

    public Double getPercentage() {
        return percentage;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public Integer getWrongCount() {
        return wrongCount;
    }

    public Integer getUnansweredCount() {
        return unansweredCount;
    }
}
