package com.quizora.app.notifications;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.quizora.app.models.NotificationModel;
import com.quizora.app.session.SessionManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Quizora 2.0 Unified Notification Badge Manager.
 * Single consistent source of truth for unread notification counts:
 * - Separates Student and Admin counts per authenticated user ID.
 * - Deduplicates incoming notifications using a unique ID set to prevent duplicate incrementing.
 * - Accurately decrements or clears when notifications are read, opened, or deleted.
 * - Coordinates status bar notification numbering with Android launcher badges.
 */
public class NotificationBadgeManager {

    private static final String TAG = "BadgeManager";
    private static final String PREF_NAME = "quizora_badge_prefs";
    private static final String KEY_UNREAD_PREFIX = "unread_count_";
    private static final String KEY_SEEN_IDS_PREFIX = "unread_ids_";

    public interface OnBadgeCountChangeListener {
        void onBadgeCountChanged(int count);
    }

    private static final Set<OnBadgeCountChangeListener> listeners = new HashSet<>();

    public static synchronized void addListener(OnBadgeCountChangeListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public static synchronized void removeListener(OnBadgeCountChangeListener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    private static synchronized void notifyListeners(int count) {
        for (OnBadgeCountChangeListener listener : listeners) {
            try {
                listener.onBadgeCountChanged(count);
            } catch (Throwable t) {
                Log.e(TAG, "Listener error: " + t.getMessage());
            }
        }
    }

    private static String getUserScopeKey(Context context) {
        SessionManager session = SessionManager.getInstance(context);
        int userId = session.getUserId();
        String role = session.getUserRole();
        if (userId <= 0 || role == null) {
            return "guest";
        }
        return role.toLowerCase() + "_" + userId;
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Get current verified unread notification count for the active user.
     */
    public static int getUnreadCount(Context context) {
        if (context == null) return 0;
        String scope = getUserScopeKey(context);
        return Math.max(0, getPrefs(context).getInt(KEY_UNREAD_PREFIX + scope, 0));
    }

    /**
     * Explicitly sync and overwrite the unread count and unread ID set from authoritative server response.
     */
    public static synchronized void syncServerNotifications(Context context, @Nullable List<NotificationModel> items) {
        if (context == null) return;
        String scope = getUserScopeKey(context);
        Set<String> unreadIds = new HashSet<>();
        int count = 0;

        if (items != null) {
            for (NotificationModel item : items) {
                if (item != null && !item.isRead()) {
                    unreadIds.add(String.valueOf(item.getNotificationId()));
                    count++;
                }
            }
        }

        getPrefs(context).edit()
                .putInt(KEY_UNREAD_PREFIX + scope, count)
                .putStringSet(KEY_SEEN_IDS_PREFIX + scope, unreadIds)
                .apply();

        notifyListeners(count);
        applyLauncherBadge(context, count);
    }

    /**
     * Increment unread count upon receiving an incoming push notification, ensuring deduplication.
     */
    public static synchronized int recordIncomingNotification(Context context, @Nullable String notificationId) {
        if (context == null) return 0;
        String scope = getUserScopeKey(context);
        SharedPreferences prefs = getPrefs(context);

        Set<String> unreadIds = new HashSet<>(prefs.getStringSet(KEY_SEEN_IDS_PREFIX + scope, new HashSet<>()));

        if (notificationId != null && !notificationId.trim().isEmpty()) {
            if (unreadIds.contains(notificationId)) {
                // Already recorded; do not double count
                int current = prefs.getInt(KEY_UNREAD_PREFIX + scope, 0);
                return current;
            }
            unreadIds.add(notificationId);
        }

        int currentCount = prefs.getInt(KEY_UNREAD_PREFIX + scope, 0);
        int newCount = currentCount + 1;

        prefs.edit()
                .putInt(KEY_UNREAD_PREFIX + scope, newCount)
                .putStringSet(KEY_SEEN_IDS_PREFIX + scope, unreadIds)
                .apply();

        notifyListeners(newCount);
        applyLauncherBadge(context, newCount);
        return newCount;
    }

    /**
     * Mark a specific notification ID as read.
     */
    public static synchronized void markAsRead(Context context, @Nullable String notificationId) {
        if (context == null) return;
        String scope = getUserScopeKey(context);
        SharedPreferences prefs = getPrefs(context);

        Set<String> unreadIds = new HashSet<>(prefs.getStringSet(KEY_SEEN_IDS_PREFIX + scope, new HashSet<>()));
        boolean removed = false;
        if (notificationId != null) {
            removed = unreadIds.remove(notificationId);
        }

        int currentCount = prefs.getInt(KEY_UNREAD_PREFIX + scope, 0);
        int newCount = removed ? Math.max(0, currentCount - 1) : Math.max(0, unreadIds.size());

        prefs.edit()
                .putInt(KEY_UNREAD_PREFIX + scope, newCount)
                .putStringSet(KEY_SEEN_IDS_PREFIX + scope, unreadIds)
                .apply();

        notifyListeners(newCount);
        applyLauncherBadge(context, newCount);
    }

    /**
     * Mark all notifications as read for current user.
     */
    public static synchronized void markAllAsRead(Context context) {
        if (context == null) return;
        String scope = getUserScopeKey(context);

        getPrefs(context).edit()
                .putInt(KEY_UNREAD_PREFIX + scope, 0)
                .putStringSet(KEY_SEEN_IDS_PREFIX + scope, new HashSet<>())
                .apply();

        notifyListeners(0);
        applyLauncherBadge(context, 0);
    }

    /**
     * Clear badge count and active status bar notifications on logout or account switch.
     */
    public static synchronized void onAccountSwitchedOrLoggedOut(Context context) {
        if (context == null) return;
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancelAll();
            }
        } catch (Throwable ignored) {}
        applyLauncherBadge(context, 0);
        notifyListeners(0);
    }

    /**
     * Safely applies launcher badge count across modern Android systems.
     * Uses standard Android O notification channel badge settings and handles vendor-specific broadcasts gracefully.
     */
    private static void applyLauncherBadge(Context context, int count) {
        if (context == null) return;
        try {
            // Xiaomi / MIUI badge broadcast
            Intent miuiIntent = new Intent("android.intent.action.APPLICATION_MESSAGE_UPDATE");
            miuiIntent.putExtra("android.intent.extra.update_application_component_name",
                    context.getPackageName() + "/com.quizora.app.activities.SplashActivity");
            miuiIntent.putExtra("android.intent.extra.update_application_message_text", String.valueOf(count));
            context.sendBroadcast(miuiIntent);
        } catch (Throwable ignored) {}

        try {
            // Samsung / Sony / HTC / Apex badge broadcast
            Intent standardIntent = new Intent("com.sonyericsson.home.action.UPDATE_BADGE");
            standardIntent.putExtra("com.sonyericsson.home.intent.extra.badge.PACKAGE_NAME", context.getPackageName());
            standardIntent.putExtra("com.sonyericsson.home.intent.extra.badge.ACTIVITY_NAME", "com.quizora.app.activities.SplashActivity");
            standardIntent.putExtra("com.sonyericsson.home.intent.extra.badge.SHOW_MESSAGE", count > 0);
            standardIntent.putExtra("com.sonyericsson.home.intent.extra.badge.MESSAGE", String.valueOf(count));
            context.sendBroadcast(standardIntent);
        } catch (Throwable ignored) {}
    }
}
