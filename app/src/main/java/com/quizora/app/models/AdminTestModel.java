package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class AdminTestModel {

    @SerializedName("id")
    private int id;

    @SerializedName("title")
    private String title;

    @SerializedName("description")
    private String description;

    @SerializedName("subject")
    private String subject;

    @SerializedName("schedule_mode")
    private String scheduleMode; // "FIXED" or "FLEXIBLE"

    @SerializedName("start_time")
    private String startTime;

    @SerializedName("end_time")
    private String endTime;

    @SerializedName("duration_minutes")
    private int durationMinutes;

    @SerializedName("total_marks")
    private double totalMarks;

    @SerializedName("negative_mark_per_question")
    private double negativeMarkPerQuestion;

    @SerializedName("result_mode")
    private String resultMode; // "INSTANT" or "MANUAL"

    @SerializedName("is_result_published")
    private boolean isResultPublished;

    @SerializedName("status")
    private String status; // "DRAFT", "PUBLISHED", "COMPLETED", "ARCHIVED"

    @SerializedName("created_at")
    private String createdAt;

    @SerializedName("question_count")
    private int questionCount;

    @SerializedName("assigned_student_count")
    private int assignedStudentCount;

    @SerializedName("attempt_count")
    private int attemptCount;

    @SerializedName("completed_count")
    private int completedCount;

    @SerializedName("in_progress_count")
    private int inProgressCount;

    @SerializedName("not_attempted_count")
    private int notAttemptedCount;

    public int getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(int completedCount) {
        this.completedCount = completedCount;
    }

    public int getInProgressCount() {
        return inProgressCount;
    }

    public void setInProgressCount(int inProgressCount) {
        this.inProgressCount = inProgressCount;
    }

    public int getNotAttemptedCount() {
        return notAttemptedCount;
    }

    public void setNotAttemptedCount(int notAttemptedCount) {
        this.notAttemptedCount = notAttemptedCount;
    }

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

    public String getScheduleMode() {
        return scheduleMode != null ? scheduleMode : "FIXED";
    }

    public void setScheduleMode(String scheduleMode) {
        this.scheduleMode = scheduleMode;
    }

    public String getStartTime() {
        return startTime != null ? startTime : "";
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime != null ? endTime : "";
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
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

    public boolean isResultPublished() {
        return isResultPublished;
    }

    public void setResultPublished(boolean resultPublished) {
        isResultPublished = resultPublished;
    }

    public String getResultMode() {
        return resultMode != null ? resultMode : "MANUAL";
    }

    public void setResultMode(String resultMode) {
        this.resultMode = resultMode;
    }

    public String getStatus() {
        return status != null ? status : "DRAFT";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt != null ? createdAt : "";
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public int getAssignedStudentCount() {
        return assignedStudentCount;
    }

    public void setAssignedStudentCount(int assignedStudentCount) {
        this.assignedStudentCount = assignedStudentCount;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(int attemptCount) {
        this.attemptCount = attemptCount;
    }
}
