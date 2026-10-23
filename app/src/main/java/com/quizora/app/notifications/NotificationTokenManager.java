package com.quizora.app.notifications;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.messaging.FirebaseMessaging;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.session.SessionManager;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Manages FCM registration tokens:
 * - Persistent client-side caching & accurate backend sync tracking
 * - Authenticated server registration via /api/device/token.php
 * - Clean server deactivation upon logout / account switching
 * - Safe logging with preview redaction
 * - Diagnostic token inspection and clipboard utilities for Firebase Console tests
 */
public class NotificationTokenManager {

    private static final String TAG = "NotificationTokenMgr";
    private static final String PREF_NAME = "quizora_fcm_prefs";
    private static final String KEY_CACHED_TOKEN = "cached_fcm_token";
    private static final String KEY_LAST_SYNCED_TOKEN = "last_synced_fcm_token";
    private static final String KEY_LAST_SYNCED_USER_ID = "last_synced_user_id";

    public interface TokenSyncCallback {
        void onSuccess(String token);
        void onError(String message);
    }

    /**
     * Retrieves the locally cached FCM token, or null if none is saved.
     */
    public static String getCachedToken(Context context) {
        if (context == null) return null;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CACHED_TOKEN, null);
    }

    /**
     * Saves the FCM token locally.
     */
    public static void saveCachedToken(Context context, String token) {
        if (context == null || token == null) return;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CACHED_TOKEN, token).apply();
    }

    /**
     * Clears cached token metadata.
     */
    public static void clearCachedToken(Context context) {
        if (context == null) return;
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }

    /**
     * Called by QuizoraFirebaseMessagingService on new token generated.
     */
    public static void onNewToken(Context context, String token) {
        if (context == null || token == null) return;
        saveCachedToken(context, token);
        logSafeToken("FCM Token refreshed", token);

        SessionManager session = SessionManager.getInstance(context);
        if (session.isLoggedIn()) {
            registerTokenWithBackend(context, token, true, null);
        }
    }

    /**
     * Syncs the current FCM registration token with the backend.
     */
    public static void syncDeviceToken(Context context) {
        syncDeviceToken(context, false, null);
    }

    public static void syncDeviceToken(Context context, boolean force, @Nullable TokenSyncCallback callback) {
        if (context == null) return;

        Context appCtx = context.getApplicationContext();
        SessionManager session = SessionManager.getInstance(appCtx);
        if (!session.isLoggedIn()) {
            if (callback != null) callback.onError("User not logged in");
            return;
        }

        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(new OnCompleteListener<String>() {
                @Override
                public void onComplete(@NonNull Task<String> task) {
                    if (!task.isSuccessful() || task.getResult() == null) {
                        String err = task.getException() != null ? task.getException().getMessage() : "Unknown error";
                        Log.w(TAG, "Fetching FCM registration token failed: " + err);
                        String cached = getCachedToken(appCtx);
                        if (cached != null && !cached.trim().isEmpty()) {
                            Log.i(TAG, "Falling back to cached FCM token for server registration");
                            registerTokenWithBackend(appCtx, cached, force, callback);
                            return;
                        }
                        if (callback != null) callback.onError("FCM token fetch failed: " + err);
                        return;
                    }

                    String token = task.getResult();
                    saveCachedToken(appCtx, token);
                    logSafeToken("Retrieved FCM token", token);

                    registerTokenWithBackend(appCtx, token, force, callback);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize FirebaseMessaging getToken: " + e.getMessage());
            if (callback != null) callback.onError("FirebaseMessaging init error: " + e.getMessage());
        }
    }

    /**
     * Registers the token with the backend server via authenticated HTTPS POST.
     */
    public static void registerTokenWithBackend(
            Context context,
            String token,
            boolean force,
            @Nullable TokenSyncCallback callback
    ) {
        if (context == null || token == null || token.trim().isEmpty()) {
            if (callback != null) callback.onError("Token is empty");
            return;
        }

        Context appCtx = context.getApplicationContext();
        SessionManager session = SessionManager.getInstance(appCtx);
        if (!session.isLoggedIn()) {
            if (callback != null) callback.onError("Session is not logged in");
            return;
        }

        int currentUserId = session.getUserId();
        SharedPreferences prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int lastSyncedUser = prefs.getInt(KEY_LAST_SYNCED_USER_ID, -1);
        String lastSyncedToken = prefs.getString(KEY_LAST_SYNCED_TOKEN, "");

        // If not forced and already confirmed synced for this user with same token, skip redundant call
        if (!force && currentUserId == lastSyncedUser && token.equals(lastSyncedToken)) {
            Log.d(TAG, "Token already verified synced with backend for user " + currentUserId);
            if (callback != null) callback.onSuccess(token);
            return;
        }

        ApiEndpoints api = ApiClient.getEndpoints(appCtx);

        Map<String, Object> body = new HashMap<>();
        body.put("fcm_token", token);
        body.put("platform", "ANDROID");
        body.put("device_info", Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ", SDK " + Build.VERSION.SDK_INT + ")");

        api.registerDeviceToken(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Map<String, Object>>> call,
                                   @NonNull Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    prefs.edit()
                            .putInt(KEY_LAST_SYNCED_USER_ID, currentUserId)
                            .putString(KEY_LAST_SYNCED_TOKEN, token)
                            .putString(KEY_CACHED_TOKEN, token)
                            .apply();
                    Log.d(TAG, "Device token registered with server successfully.");
                    if (callback != null) callback.onSuccess(token);
                } else {
                    String msg = response.body() != null ? response.body().getMessage() : "HTTP " + response.code();
                    Log.w(TAG, "Server returned failure registering device token: " + msg);
                    if (callback != null) callback.onError("Server registration failed: " + msg);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Map<String, Object>>> call, @NonNull Throwable t) {
                Log.w(TAG, "Network failure registering device token: " + t.getMessage());
                if (callback != null) callback.onError("Network error: " + t.getMessage());
            }
        });
    }

    /**
     * Deactivates the token on the server upon user logout.
     */
    public static void deactivateTokenOnLogout(Context context, Runnable onComplete) {
        if (context == null) {
            if (onComplete != null) onComplete.run();
            return;
        }

        Context appCtx = context.getApplicationContext();
        String cachedToken = getCachedToken(appCtx);

        SessionManager session = SessionManager.getInstance(appCtx);
        if (!session.isLoggedIn() || cachedToken == null || cachedToken.trim().isEmpty()) {
            clearCachedToken(appCtx);
            if (onComplete != null) onComplete.run();
            return;
        }

        ApiEndpoints api = ApiClient.getEndpoints(appCtx);
        Map<String, Object> body = new HashMap<>();
        body.put("fcm_token", cachedToken);

        api.deactivateDeviceToken(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Map<String, Object>>> call,
                                   @NonNull Response<ApiResponse<Map<String, Object>>> response) {
                clearCachedToken(appCtx);
                if (onComplete != null) onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Map<String, Object>>> call, @NonNull Throwable t) {
                clearCachedToken(appCtx);
                if (onComplete != null) onComplete.run();
            }
        });
    }

    /**
     * Copies the device's FCM token to the system clipboard for testing in Firebase Console.
     */
    public static void copyTokenToClipboard(Context context) {
        if (context == null) return;
        String token = getCachedToken(context);
        if (token == null || token.trim().isEmpty()) {
            Toast.makeText(context, "FCM token not available yet. Please wait...", Toast.LENGTH_SHORT).show();
            syncDeviceToken(context, true, null);
            return;
        }

        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Quizora FCM Token", token);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(context, "FCM Token copied to clipboard!", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Logs only the first 8 characters of an FCM token to prevent exposing sensitive tokens in logcat.
     */
    private static void logSafeToken(String prefix, String token) {
        if (token == null) return;
        String preview = token.length() > 8 ? token.substring(0, 8) + "..." : "short_token";
        Log.d(TAG, prefix + ": [" + preview + "]");
    }
}
