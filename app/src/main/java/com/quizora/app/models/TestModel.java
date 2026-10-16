package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class TestModel {

    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("subject")
    private String subject;

    @SerializedName("duration_minutes")
    private int durationMinutes;

    @SerializedName("question_count")
    private Integer questionCount;

    @SerializedName("total_questions")
    private Integer totalQuestions;

    @SerializedName("total_marks")
    private double totalMarks;

    @SerializedName("negative_mark_per_question")
    private double negativeMarkPerQuestion;

    @SerializedName("start_time")
    private String startTime;

    @SerializedName("end_time")
    private String endTime;

    @SerializedName("has_attempt")
    private boolean hasAttempt;

    @SerializedName("attempt_status")
    private String attemptStatus;

    @SerializedName("attempt_id")
    private Integer attemptId;

    @SerializedName("can_start")
    private boolean canStart;

    @SerializedName("can_resume")
    private boolean canResume;

    @SerializedName("is_upcoming")
    private boolean upcoming;

    @SerializedName("is_expired")
    private boolean expired;

    @SerializedName("result_mode")
    private String resultMode;

    @SerializedName("is_result_published")
    private boolean resultPublished;

    @SerializedName("server_time")
    private String serverTime;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSubject() {
        return subject != null ? subject : "";
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getQuestionCount() {
        if (questionCount != null && questionCount > 0) {
            return questionCount;
        }
        if (totalQuestions != null && totalQuestions > 0) {
            return totalQuestions;
        }
        return questionCount != null ? questionCount : (totalQuestions != null ? totalQuestions : 0);
    }

    public void setQuestionCount(Integer questionCount) {
        this.questionCount = questionCount;
    }

    public double getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(double totalMarks) {
        this.totalMarks = totalMarks;
    }

    public double getNegativeMarkPerQuestion() {
        return negativeMarkPerQuestion;
    }

    public void setNegativeMarkPerQuestion(double negativeMarkPerQuestion) {
        this.negativeMarkPerQuestion = negativeMarkPerQuestion;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public boolean isHasAttempt() {
        return hasAttempt;
    }

    public void setHasAttempt(boolean hasAttempt) {
        this.hasAttempt = hasAttempt;
    }

    public String getAttemptStatus() {
        return attemptStatus;
    }

    public void setAttemptStatus(String attemptStatus) {
        this.attemptStatus = attemptStatus;
    }

    public Integer getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(Integer attemptId) {
        this.attemptId = attemptId;
    }

    public boolean isCanStart() {
        return canStart;
    }

    public void setCanStart(boolean canStart) {
        this.canStart = canStart;
    }

    public boolean isUpcoming() {
        return upcoming;
    }

    public void setUpcoming(boolean upcoming) {
        this.upcoming = upcoming;
    }

    public boolean isExpired() {
        return expired;
    }

    public void setExpired(boolean expired) {
        this.expired = expired;
    }

    public boolean isCanResume() {
        return canResume;
    }

    public void setCanResume(boolean canResume) {
        this.canResume = canResume;
    }

    public String getResultMode() {
        return resultMode != null ? resultMode : "MANUAL";
    }

    public void setResultMode(String resultMode) {
        this.resultMode = resultMode;
    }

    public boolean isResultPublished() {
        return resultPublished;
    }

    public void setResultPublished(boolean resultPublished) {
        this.resultPublished = resultPublished;
    }

    public String getServerTime() {
        return serverTime;
    }

    public void setServerTime(String serverTime) {
        this.serverTime = serverTime;
    }
}
