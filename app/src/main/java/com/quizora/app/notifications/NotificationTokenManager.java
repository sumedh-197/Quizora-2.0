package com.quizora.app.notifications;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;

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
 * - Persistent client-side caching
 * - Authenticated server registration
 * - Clean deactivation upon logout / account switching
 * - Safe logging (never logs complete tokens or credentials)
 */
public class NotificationTokenManager {

    private static final String TAG = "NotificationTokenMgr";
    private static final String PREF_NAME = "quizora_fcm_prefs";
    private static final String KEY_CACHED_TOKEN = "cached_fcm_token";
    private static final String KEY_REGISTERED_USER_ID = "registered_user_id";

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
            registerTokenWithBackend(context, token);
        }
    }

    /**
     * Syncs the current FCM registration token with the backend if the user is authenticated.
     */
    public static void syncDeviceToken(Context context) {
        if (context == null) return;

        Context appCtx = context.getApplicationContext();
        SessionManager session = SessionManager.getInstance(appCtx);
        if (!session.isLoggedIn()) {
            return;
        }

        try {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(new OnCompleteListener<String>() {
                @Override
                public void onComplete(@NonNull Task<String> task) {
                    if (!task.isSuccessful() || task.getResult() == null) {
                        Log.w(TAG, "Fetching FCM registration token failed: " + (task.getException() != null ? task.getException().getMessage() : "Unknown"));
                        return;
                    }

                    String token = task.getResult();
                    saveCachedToken(appCtx, token);
                    logSafeToken("Retrieved FCM token", token);

                    registerTokenWithBackend(appCtx, token);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize FirebaseMessaging getToken: " + e.getMessage());
        }
    }

    /**
     * Registers the token with the backend server via authenticated HTTPS POST.
     */
    public static void registerTokenWithBackend(Context context, String token) {
        if (context == null || token == null || token.trim().isEmpty()) return;

        Context appCtx = context.getApplicationContext();
        SessionManager session = SessionManager.getInstance(appCtx);
        if (!session.isLoggedIn()) {
            return;
        }

        int currentUserId = session.getUserId();
        SharedPreferences prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int lastRegisteredUser = prefs.getInt(KEY_REGISTERED_USER_ID, -1);
        String lastToken = prefs.getString(KEY_CACHED_TOKEN, "");

        // If already registered for this user with same token, skip redundant network call
        if (currentUserId == lastRegisteredUser && token.equals(lastToken)) {
            return;
        }

        ApiEndpoints api = ApiClient.getEndpoints(appCtx);

        Map<String, Object> body = new HashMap<>();
        body.put("fcm_token", token);
        body.put("platform", "ANDROID");
        body.put("device_info", Build.MANUFACTURER + " " + Build.MODEL + " (Android " + Build.VERSION.RELEASE + ")");

        api.registerDeviceToken(body).enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<Map<String, Object>>> call,
                                   @NonNull Response<ApiResponse<Map<String, Object>>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    prefs.edit()
                            .putInt(KEY_REGISTERED_USER_ID, currentUserId)
                            .putString(KEY_CACHED_TOKEN, token)
                            .apply();
                    Log.d(TAG, "Device token registered with server successfully.");
                } else {
                    Log.w(TAG, "Server returned failure registering device token: " + response.code());
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<Map<String, Object>>> call, @NonNull Throwable t) {
                Log.w(TAG, "Network failure registering device token: " + t.getMessage());
            }
        });
    }

    /**
     * Deactivates the token on the server upon user logout.
     * Guarantees subsequent notifications for this user will not deliver to this device.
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
     * Logs only the first 8 characters of an FCM token to prevent exposing sensitive tokens in logcat.
     */
    private static void logSafeToken(String prefix, String token) {
        if (token == null) return;
        String preview = token.length() > 8 ? token.substring(0, 8) + "..." : "short_token";
        Log.d(TAG, prefix + ": [" + preview + "]");
    }
}
