package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponseData {

    @SerializedName("token")
    private String token;

    @SerializedName("user")
    private UserModel user;

    public LoginResponseData() {}

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserModel getUser() {
        return user;
    }

    public void setUser(UserModel user) {
        this.user = user;
    }
}
