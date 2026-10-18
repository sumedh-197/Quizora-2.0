package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class HelpFaqModel implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("question")
    private String question;

    @SerializedName("answer")
    private String answer;

    private boolean isExpanded = false;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getQuestion() { return question != null ? question : ""; }
    public void setQuestion(String question) { this.question = question; }

    public String getAnswer() { return answer != null ? answer : ""; }
    public void setAnswer(String answer) { this.answer = answer; }

    public boolean isExpanded() { return isExpanded; }
    public void setExpanded(boolean expanded) { isExpanded = expanded; }
}
