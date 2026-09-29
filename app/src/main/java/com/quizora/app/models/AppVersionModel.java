package com.quizora.app.models;

import com.google.gson.annotations.SerializedName;

public class AppVersionModel {

    @SerializedName("platform")
    private String platform;

    @SerializedName("current_version")
    private String currentVersion;

    @SerializedName("minimum_supported_version")
    private String minimumSupportedVersion;

    @SerializedName("is_force_update_required")
    private boolean isForceUpdateRequired;

    @SerializedName("update_url")
    private String updateUrl;

    @SerializedName("release_notes")
    private String releaseNotes;

    public AppVersionModel() {}

    public String getPlatform() { return platform; }
    public String getCurrentVersion() { return currentVersion; }
    public String getMinimumSupportedVersion() { return minimumSupportedVersion; }
    public boolean isForceUpdateRequired() { return isForceUpdateRequired; }
    public String getUpdateUrl() { return updateUrl; }
    public String getReleaseNotes() { return releaseNotes; }
}
