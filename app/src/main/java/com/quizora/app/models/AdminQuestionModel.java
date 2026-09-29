package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class AdminQuestionModel {

    @SerializedName("test_question_id")
    private int testQuestionId;

    @SerializedName("question_id")
    private int questionId;

    @SerializedName("question_order")
    private int questionOrder;

    @SerializedName("marks")
    private double marks;

    @SerializedName("question_type")
    private String questionType; // "SINGLE_MCQ", "MULTI_MCQ", "TRUE_FALSE"

    @SerializedName("question_text")
    private String questionText;

    @SerializedName("subject")
    private String subject;

    @SerializedName("topic")
    private String topic;

    @SerializedName("difficulty")
    private String difficulty;

    @SerializedName("explanation")
    private String explanation;

    @SerializedName("options")
    private List<OptionItem> options;

    public static class OptionItem {
        @SerializedName("option_id")
        private int optionId;

        @SerializedName("option_text")
        private String optionText;

        @SerializedName("option_order")
        private int optionOrder;

        @SerializedName("is_correct")
        private boolean isCorrect;

        public OptionItem() {}

        public OptionItem(String optionText, int optionOrder, boolean isCorrect) {
            this.optionText = optionText;
            this.optionOrder = optionOrder;
            this.isCorrect = isCorrect;
        }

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

        public int getOptionOrder() {
            return optionOrder;
        }

        public void setOptionOrder(int optionOrder) {
            this.optionOrder = optionOrder;
        }

        public boolean isCorrect() {
            return isCorrect;
        }

        public void setCorrect(boolean correct) {
            isCorrect = correct;
        }
    }

    public int getTestQuestionId() {
        return testQuestionId;
    }

    public void setTestQuestionId(int testQuestionId) {
        this.testQuestionId = testQuestionId;
    }

    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public int getQuestionOrder() {
        return questionOrder;
    }

    public void setQuestionOrder(int questionOrder) {
        this.questionOrder = questionOrder;
    }

    public double getMarks() {
        return marks;
    }

    public void setMarks(double marks) {
        this.marks = marks;
    }

    public String getQuestionType() {
        return questionType != null ? questionType : "SINGLE_MCQ";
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

    public String getSubject() {
        return subject != null ? subject : "";
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getTopic() {
        return topic != null ? topic : "";
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getDifficulty() {
        return difficulty != null ? difficulty : "MEDIUM";
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public String getExplanation() {
        return explanation != null ? explanation : "";
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public List<OptionItem> getOptions() {
        return options;
    }

    public void setOptions(List<OptionItem> options) {
        this.options = options;
    }
}
