package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class TestDetailsResponse {

    @SerializedName("test")
    private TestModel test;

    public TestModel getTest() {
        return test;
    }

    public void setTest(TestModel test) {
        this.test = test;
    }
}
