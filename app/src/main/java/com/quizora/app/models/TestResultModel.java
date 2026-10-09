package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class TestResultModel {

    @SerializedName("attempt_id")
    private int attemptId;

    @SerializedName("test_id")
    private int testId;

    @SerializedName("title")
    private String title;

    @SerializedName("subject")
    private String subject;

    @SerializedName("student_name")
    private String studentName;

    @SerializedName("student_email")
    private String studentEmail;

    @SerializedName("student_class")
    private String studentClass;

    @SerializedName("class_name")
    private String className;

    @SerializedName("server_start_time")
    private String serverStartTime;

    @SerializedName("status")
    private String status;

    @SerializedName("submission_time")
    private String submissionTime;

    @SerializedName("is_published")
    private boolean published;

    @SerializedName("score")
    private Double score;

    @SerializedName("total_marks")
    private Double totalMarks;

    @SerializedName("percentage")
    private Double percentage;

    @SerializedName("correct_count")
    private Integer correctCount;

    @SerializedName("wrong_count")
    private Integer wrongCount;

    @SerializedName("unanswered_count")
    private Integer unansweredCount;

    @SerializedName("time_taken_seconds")
    private Integer timeTakenSeconds;

    @SerializedName("questions_review")
    private List<ReviewQuestion> questionsReview;

    @SerializedName("message")
    private String message;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(int attemptId) {
        this.attemptId = attemptId;
    }

    public int getTestId() {
        return testId;
    }

    public void setTestId(int testId) {
        this.testId = testId;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubject() {
        return subject != null ? subject : "";
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getStudentName() {
        return studentName != null ? studentName : "";
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail != null ? studentEmail : "";
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getStudentClass() {
        if (studentClass != null && !studentClass.isEmpty()) return studentClass;
        if (className != null && !className.isEmpty()) return className;
        return "General";
    }

    public void setStudentClass(String studentClass) {
        this.studentClass = studentClass;
    }

    public String getClassName() {
        return getStudentClass();
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getServerStartTime() {
        return serverStartTime != null ? serverStartTime : "";
    }

    public void setServerStartTime(String serverStartTime) {
        this.serverStartTime = serverStartTime;
    }

    public String getStatus() {
        return status != null ? status : "SUBMITTED";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSubmissionTime() {
        return submissionTime;
    }

    public void setSubmissionTime(String submissionTime) {
        this.submissionTime = submissionTime;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public Double getTotalMarks() {
        return totalMarks;
    }

    public void setTotalMarks(Double totalMarks) {
        this.totalMarks = totalMarks;
    }

    public Double getPercentage() {
        return percentage;
    }

    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount) {
        this.correctCount = correctCount;
    }

    public Integer getWrongCount() {
        return wrongCount;
    }

    public void setWrongCount(Integer wrongCount) {
        this.wrongCount = wrongCount;
    }

    public Integer getUnansweredCount() {
        return unansweredCount;
    }

    public void setUnansweredCount(Integer unansweredCount) {
        this.unansweredCount = unansweredCount;
    }

    public Integer getTimeTakenSeconds() {
        return timeTakenSeconds;
    }

    public void setTimeTakenSeconds(Integer timeTakenSeconds) {
        this.timeTakenSeconds = timeTakenSeconds;
    }

    public List<ReviewQuestion> getQuestionsReview() {
        return questionsReview;
    }

    public void setQuestionsReview(List<ReviewQuestion> questionsReview) {
        this.questionsReview = questionsReview;
    }

    public static class ReviewQuestion {
        @SerializedName("question_id")
        private int questionId;

        @SerializedName("question_type")
        private String questionType;

        @SerializedName("question_text")
        private String questionText;

        @SerializedName("is_answered")
        private boolean answered;

        @SerializedName("is_correct")
        private boolean correct;

        @SerializedName("marks_awarded")
        private double marksAwarded;

        @SerializedName("marks")
        private double marks;

        @SerializedName("negative_marks")
        private double negativeMarks;

        @SerializedName("explanation")
        private String explanation;

        @SerializedName("selected_option_ids")
        private List<Integer> selectedOptionIds;

        @SerializedName("options")
        private List<ReviewOption> options;

        public int getQuestionId() {
            return questionId;
        }

        public void setQuestionId(int questionId) {
            this.questionId = questionId;
        }

        public String getQuestionType() {
            return questionType != null ? questionType : "MCQ";
        }

        public void setQuestionType(String questionType) {
            this.questionType = questionType;
        }

        public String getQuestionText() {
            return questionText != null ? questionText : "";
        }

        public void setQuestionText(String questionText) {
            this.questionText = questionText;
        }

        public boolean isAnswered() {
            return answered;
        }

        public void setAnswered(boolean answered) {
            this.answered = answered;
        }

        public boolean isCorrect() {
            return correct;
        }

        public void setCorrect(boolean correct) {
            this.correct = correct;
        }

        public double getMarksAwarded() {
            return marksAwarded;
        }

        public void setMarksAwarded(double marksAwarded) {
            this.marksAwarded = marksAwarded;
        }

        public String getExplanation() {
            return explanation;
        }

        public void setExplanation(String explanation) {
            this.explanation = explanation;
        }

        public double getMarks() {
            return marks > 0 ? marks : 1.0;
        }

        public void setMarks(double marks) {
            this.marks = marks;
        }

        public double getNegativeMarks() {
            return negativeMarks;
        }

        public void setNegativeMarks(double negativeMarks) {
            this.negativeMarks = negativeMarks;
        }

        public List<Integer> getSelectedOptionIds() {
            return selectedOptionIds;
        }

        public void setSelectedOptionIds(List<Integer> selectedOptionIds) {
            this.selectedOptionIds = selectedOptionIds;
        }

        public List<ReviewOption> getOptions() {
            return options;
        }

        public void setOptions(List<ReviewOption> options) {
            this.options = options;
        }
    }

    public static class ReviewOption {
        @SerializedName("option_id")
        private int optionId;

        @SerializedName("option_text")
        private String optionText;

        @SerializedName("is_correct")
        private boolean correct;

        public int getOptionId() {
            return optionId;
        }

        public void setOptionId(int optionId) {
            this.optionId = optionId;
        }

        public String getOptionText() {
            return optionText != null ? optionText : "";
        }

        public void setOptionText(String optionText) {
            this.optionText = optionText;
        }

        public boolean isCorrect() {
            return correct;
        }

        public void setCorrect(boolean correct) {
            this.correct = correct;
        }
    }
}
