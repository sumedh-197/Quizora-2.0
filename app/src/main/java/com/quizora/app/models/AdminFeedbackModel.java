package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class AdminFeedbackModel implements Serializable {

    @SerializedName("id")
    private long id;

    @SerializedName("student_id")
    private long studentId;

    @SerializedName("first_name")
    private String firstName;

    @SerializedName("last_name")
    private String lastName;

    @SerializedName("email")
    private String email;

    @SerializedName("class_name")
    private String className;

    @SerializedName("category")
    private String category;

    @SerializedName("rating")
    private int rating;

    @SerializedName("message")
    private String message;

    @SerializedName("created_at")
    private String createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getStudentId() {
        return studentId;
    }

    public void setStudentId(long studentId) {
        this.studentId = studentId;
    }

    public String getFirstName() {
        return firstName != null ? firstName : "";
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName != null ? lastName : "";
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFullName() {
        String first = getFirstName().trim();
        String last = getLastName().trim();
        if (first.isEmpty() && last.isEmpty()) {
            return "Student";
        }
        return (first + " " + last).trim();
    }

    public String getInitials() {
        String first = getFirstName().trim();
        String last = getLastName().trim();
        if (!first.isEmpty() && !last.isEmpty()) {
            return (first.substring(0, 1) + last.substring(0, 1)).toUpperCase();
        } else if (!first.isEmpty()) {
            return first.substring(0, Math.min(2, first.length())).toUpperCase();
        } else if (!last.isEmpty()) {
            return last.substring(0, Math.min(2, last.length())).toUpperCase();
        }
        return "ST";
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getClassName() {
        return className != null ? className : "";
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getCategory() {
        return category != null ? category : "GENERAL";
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCategoryDisplay() {
        String cat = getCategory().toUpperCase();
        switch (cat) {
            case "TEST_EXPERIENCE":
                return "Test Experience";
            case "APP_PERFORMANCE":
                return "App Performance";
            case "QUESTION_ERROR":
                return "Question Error";
            case "GENERAL":
            default:
                return "General";
        }
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getMessage() {
        return message != null ? message : "";
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCreatedAt() {
        return createdAt != null ? createdAt : "";
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
