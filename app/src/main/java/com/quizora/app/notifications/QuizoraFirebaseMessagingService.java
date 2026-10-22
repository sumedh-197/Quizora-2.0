package com.quizora.app.notifications;

import android.app.ActivityManager;
import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.List;
import java.util.Map;

/**
 * Quizora Firebase Cloud Messaging Service.
 * Listens for token refreshes and incoming push notifications.
 * Accurately coordinates foreground vs background presentation to prevent duplicate alerts.
 */
public class QuizoraFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "QuizoraFCM";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        NotificationTokenManager.onNewToken(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        Map<String, String> data = remoteMessage.getData();
        RemoteMessage.Notification notification = remoteMessage.getNotification();

        String title = null;
        String body = null;

        if (notification != null) {
            title = notification.getTitle();
            body = notification.getBody();
        }

        if (data != null && !data.isEmpty()) {
            if (title == null && data.containsKey("title")) {
                title = data.get("title");
            }
            if (body == null && data.containsKey("message")) {
                body = data.get("message");
            } else if (body == null && data.containsKey("body")) {
                body = data.get("body");
            }
        }

        // When a message has a 'notification' payload and the app is in the BACKGROUND,
        // Google Play services automatically displays it in the notification tray.
        // If app is in FOREGROUND, system does NOT display it automatically, so we must display it.
        // For DATA-ONLY messages, onMessageReceived is called in both states, so we display it.
        boolean isForeground = isAppInForeground(this);

        if (notification != null && !isForeground) {
            // Already handled and shown by Android OS system tray
            Log.d(TAG, "Notification payload received in background; system handles display.");
            return;
        }

        // Display via our custom notification builder with deep linking
        NotificationHelper.displayNotification(getApplicationContext(), title, body, data);
    }

    /**
     * Helper to determine whether the app is currently visible in the foreground.
     */
    private boolean isAppInForeground(Context context) {
        ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (activityManager == null) return false;

        List<ActivityManager.RunningAppProcessInfo> appProcesses = activityManager.getRunningAppProcesses();
        if (appProcesses == null) return false;

        final String packageName = context.getPackageName();
        for (ActivityManager.RunningAppProcessInfo appProcess : appProcesses) {
            if (appProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                    && appProcess.processName.equals(packageName)) {
                return true;
            }
        }
        return false;
    }
}
