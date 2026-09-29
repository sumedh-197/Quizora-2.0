package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class ClassModel {

    @SerializedName("id")
    private int id;

    @SerializedName("class_name")
    private String className;

    @SerializedName("academic_year")
    private String academicYear;

    @SerializedName("department")
    private String department;

    @SerializedName("is_active")
    private boolean isActive;

    @SerializedName("student_count")
    private Integer studentCount;

    public ClassModel() {}

    public ClassModel(int id, String className, String academicYear, String department) {
        this.id = id;
        this.className = className;
        this.academicYear = academicYear;
        this.department = department;
        this.isActive = true;
    }

    public int getId() { return id; }
    public String getClassName() { return className != null ? className : ""; }
    public String getName() { return getClassName(); }
    public String getAcademicYear() { return academicYear != null ? academicYear : ""; }
    public String getDepartment() { return department != null ? department : ""; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { this.isActive = active; }
    public Integer getStudentCount() { return studentCount != null ? studentCount : 0; }

    @Override
    public String toString() {
        return className;
    }
}
