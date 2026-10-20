package com.quizora.app.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ChatMessageModel implements Serializable {

    public enum Sender {
        USER,
        BOT
    }

    public enum Type {
        TEXT,
        WELCOME,
        CATEGORIES,
        PROBLEM_LIST,
        TROUBLESHOOT_STEPS,
        AMBIGUOUS_CHOICE,
        RESOLVED,
        ESCALATION,
        NO_MATCH
    }

    private Sender sender;
    private Type type;
    private String content;
    private String title;
    private String summary;
    private String problemKey;
    private String categoryKey;
    private List<Map<String, String>> categories = new ArrayList<>();
    private List<Map<String, String>> problems = new ArrayList<>();
    private List<String> steps = new ArrayList<>();
    private List<Map<String, String>> candidates = new ArrayList<>();
    private List<Map<String, String>> options = new ArrayList<>();
    private String solvePrompt;
    private String screenshotPath;
    private String screenshotUrl;
    private String screenshotCaption;
    private String screenshotAlt;
    private long timestamp;

    public ChatMessageModel(Sender sender, Type type, String content) {
        this.sender = sender;
        this.type = type;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }

    public Sender getSender() { return sender; }
    public Type getType() { return type; }
    public String getContent() { return content != null ? content : ""; }
    public void setContent(String content) { this.content = content; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getProblemKey() { return problemKey; }
    public void setProblemKey(String problemKey) { this.problemKey = problemKey; }

    public String getCategoryKey() { return categoryKey; }
    public void setCategoryKey(String categoryKey) { this.categoryKey = categoryKey; }

    public List<Map<String, String>> getCategories() { return categories; }
    public void setCategories(List<Map<String, String>> categories) { this.categories = categories; }

    public List<Map<String, String>> getProblems() { return problems; }
    public void setProblems(List<Map<String, String>> problems) { this.problems = problems; }

    public List<String> getSteps() { return steps; }
    public void setSteps(List<String> steps) { this.steps = steps; }

    public List<Map<String, String>> getCandidates() { return candidates; }
    public void setCandidates(List<Map<String, String>> candidates) { this.candidates = candidates; }

    public List<Map<String, String>> getOptions() { return options; }
    public void setOptions(List<Map<String, String>> options) { this.options = options; }

    public String getSolvePrompt() { return solvePrompt; }
    public void setSolvePrompt(String solvePrompt) { this.solvePrompt = solvePrompt; }

    public String getScreenshotPath() { return screenshotPath; }
    public void setScreenshotPath(String screenshotPath) { this.screenshotPath = screenshotPath; }

    public String getScreenshotUrl() { return screenshotUrl; }
    public void setScreenshotUrl(String screenshotUrl) { this.screenshotUrl = screenshotUrl; }

    public String getScreenshotCaption() { return screenshotCaption; }
    public void setScreenshotCaption(String screenshotCaption) { this.screenshotCaption = screenshotCaption; }

    public String getScreenshotAlt() { return screenshotAlt; }
    public void setScreenshotAlt(String screenshotAlt) { this.screenshotAlt = screenshotAlt; }

    public long getTimestamp() { return timestamp; }
}
