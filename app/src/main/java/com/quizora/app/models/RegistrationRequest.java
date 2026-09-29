package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class RegistrationRequest {

    @SerializedName("first_name")
    private String firstName;

    @SerializedName("middle_name")
    private String middleName;

    @SerializedName("last_name")
    private String lastName;

    @SerializedName("email")
    private String email;

    @SerializedName("mobile_number")
    private String mobileNumber;

    @SerializedName("location")
    private String location;

    @SerializedName("class_id")
    private int classId;

    @SerializedName("password")
    private String password;

    @SerializedName("confirm_password")
    private String confirmPassword;

    public RegistrationRequest(String firstName, String middleName, String lastName,
                               String email, String mobileNumber, String location,
                               int classId, String password, String confirmPassword) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.email = email;
        this.mobileNumber = mobileNumber;
        this.location = location;
        this.classId = classId;
        this.password = password;
        this.confirmPassword = confirmPassword;
    }

    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getMobileNumber() { return mobileNumber; }
    public String getLocation() { return location; }
    public int getClassId() { return classId; }
    public String getPassword() { return password; }
    public String getConfirmPassword() { return confirmPassword; }
}
