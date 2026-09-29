package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class NotificationModel {

    @SerializedName("user_notification_id")
    private int userNotificationId;

    @SerializedName("is_read")
    private int isRead;

    @SerializedName("read_at")
    private String readAt;

    @SerializedName("notification_id")
    private int notificationId;

    @SerializedName("title")
    private String title;

    @SerializedName("message")
    private String message;

    @SerializedName("category")
    private String category; // "SYSTEM", "TEST", "GENERAL"

    @SerializedName("created_at")
    private String createdAt;

    public int getUserNotificationId() {
        return userNotificationId;
    }

    public boolean isRead() {
        return isRead == 1;
    }

    public void setRead(boolean read) {
        this.isRead = read ? 1 : 0;
    }

    public String getReadAt() {
        return readAt;
    }

    public int getNotificationId() {
        return notificationId;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public String getMessage() {
        return message != null ? message : "";
    }

    public String getCategory() {
        return category != null ? category : "GENERAL";
    }

    public String getCreatedAt() {
        return createdAt != null ? createdAt : "";
    }
}
