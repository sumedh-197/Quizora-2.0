package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.Map;

public class AdminFeedbackSummaryModel implements Serializable {

    @SerializedName("total_count")
    private int totalCount;

    @SerializedName("average_rating")
    private double averageRating;

    @SerializedName("stars_5")
    private int stars5;

    @SerializedName("stars_4")
    private int stars4;

    @SerializedName("stars_3")
    private int stars3;

    @SerializedName("stars_2")
    private int stars2;

    @SerializedName("stars_1")
    private int stars1;

    @SerializedName("categories")
    private Map<String, Integer> categories;

    public int getTotalCount() {
        return totalCount;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getStars5() {
        return stars5;
    }

    public int getStars4() {
        return stars4;
    }

    public int getStars3() {
        return stars3;
    }

    public int getStars2() {
        return stars2;
    }

    public int getStars1() {
        return stars1;
    }

    public Map<String, Integer> getCategories() {
        return categories;
    }
}
