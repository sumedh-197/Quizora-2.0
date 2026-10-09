package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class AdminAttemptModel {

    @SerializedName("attempt_id")
    private int attemptId;

    @SerializedName("status")
    private String status; // "IN_PROGRESS", "SUBMITTED", "TIMED_OUT"

    @SerializedName("server_start_time")
    private String serverStartTime;

    @SerializedName("submission_time")
    private String submissionTime;

    @SerializedName("time_taken_seconds")
    private Integer timeTakenSeconds;

    @SerializedName("total_questions")
    private Integer totalQuestions;

    @SerializedName("answered_count")
    private Integer answeredCount;

    @SerializedName("correct_count")
    private Integer correctCount;

    @SerializedName("wrong_count")
    private Integer wrongCount;

    @SerializedName("unanswered_count")
    private Integer unansweredCount;

    @SerializedName("total_marks")
    private Double totalMarks;

    @SerializedName("score")
    private Double score;

    @SerializedName("percentage")
    private Double percentage;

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

    @SerializedName("is_result_published")
    private boolean isResultPublished;

    @SerializedName("rank")
    private Integer rank;

    public Integer getRank() {
        return (rank != null && rank > 0) ? rank : null;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public boolean isResultPublished() {
        return isResultPublished;
    }

    public void setResultPublished(boolean resultPublished) {
        this.isResultPublished = resultPublished;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public String getStatus() {
        return status != null ? status : "NOT_ATTEMPTED";
    }

    public String getServerStartTime() {
        return serverStartTime != null ? serverStartTime : "";
    }

    public String getSubmissionTime() {
        return submissionTime != null ? submissionTime : "";
    }

    public Integer getTimeTakenSeconds() {
        return timeTakenSeconds != null ? timeTakenSeconds : 0;
    }

    public Integer getTotalQuestions() {
        return totalQuestions != null ? totalQuestions : 0;
    }

    public Integer getAnsweredCount() {
        return answeredCount != null ? answeredCount : 0;
    }

    public Integer getCorrectCount() {
        return correctCount != null ? correctCount : 0;
    }

    public Integer getWrongCount() {
        return wrongCount != null ? wrongCount : 0;
    }

    public Integer getUnansweredCount() {
        return unansweredCount != null ? unansweredCount : 0;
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

    public int getStudentId() {
        return studentId;
    }

    public String getFirstName() {
        return firstName != null ? firstName : "";
    }

    public String getLastName() {
        return lastName != null ? lastName : "";
    }

    public String getFullName() {
        String full = (getFirstName() + " " + getLastName()).trim();
        return full.isEmpty() ? "Student #" + studentId : full;
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public String getClassName() {
        return className != null ? className : "Unassigned Class";
    }

    public String getFormattedDuration() {
        int sec = getTimeTakenSeconds();
        if (sec <= 0) return "-";
        int mins = sec / 60;
        int remainingSec = sec % 60;
        if (mins > 0) {
            return mins + "m " + remainingSec + "s";
        }
        return remainingSec + "s";
    }

    public boolean isReviewable() {
        String s = getStatus();
        return "SUBMITTED".equalsIgnoreCase(s) || "TIMED_OUT".equalsIgnoreCase(s);
    }

    public void setAttemptId(int attemptId) {
        this.attemptId = attemptId;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public void setSubmissionTime(String submissionTime) {
        this.submissionTime = submissionTime;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public void setTotalMarks(Double totalMarks) {
        this.totalMarks = totalMarks;
    }

    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }
}
