package com.quizora.app.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import com.quizora.app.R;
import com.quizora.app.activities.AdminComplaintDetailsActivity;
import com.quizora.app.activities.AdminMainActivity;
import com.quizora.app.activities.AdminNotificationsActivity;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.activities.NotificationsActivity;
import com.quizora.app.activities.StudentComplaintDetailsActivity;
import com.quizora.app.activities.StudentMainActivity;
import com.quizora.app.activities.TestInstructionsActivity;
import com.quizora.app.activities.TestResultActivity;
import com.quizora.app.session.SessionManager;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handles creation of notification channels and rendering of status-bar notifications
 * with proper deep linking, accessible styling, and safe PendingIntent flags.
 */
public class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    public static final String CHANNEL_GENERAL_ID = "quizora_general_notifications";
    public static final String CHANNEL_GENERAL_NAME = "Quizora Announcements";
    public static final String CHANNEL_GENERAL_DESC = "Institutional announcements and administrative broadcast alerts";

    public static final String CHANNEL_ACADEMIC_ID = "quizora_academic_alerts";
    public static final String CHANNEL_ACADEMIC_NAME = "Assessments & Results";
    public static final String CHANNEL_ACADEMIC_DESC = "Upcoming scheduled tests, live assessment reminders, and published score reports";

    public static final String CHANNEL_SUPPORT_ID = "quizora_support_channel";
    public static final String CHANNEL_SUPPORT_NAME = "Help & Grievance Support";
    public static final String CHANNEL_SUPPORT_DESC = "Replies from administrators regarding complaint tickets and student inquiries";

    private static final AtomicInteger NOTIFICATION_ID_GENERATOR = new AtomicInteger(1000);

    /**
     * Initializes notification channels required for Android 8.0 (API level 26) and above.
     * Safe to call repeatedly; creates or updates channel attributes without overriding user customizations.
     */
    public static void createNotificationChannels(Context context) {
        if (context == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            // 1. General Announcements Channel
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL_ID,
                    CHANNEL_GENERAL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            generalChannel.setDescription(CHANNEL_GENERAL_DESC);
            generalChannel.enableLights(true);
            generalChannel.setLightColor(Color.parseColor("#3F51B5"));
            generalChannel.enableVibration(true);
            generalChannel.setShowBadge(true);
            manager.createNotificationChannel(generalChannel);

            // 2. Academic & Tests Channel
            NotificationChannel academicChannel = new NotificationChannel(
                    CHANNEL_ACADEMIC_ID,
                    CHANNEL_ACADEMIC_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            academicChannel.setDescription(CHANNEL_ACADEMIC_DESC);
            academicChannel.enableLights(true);
            academicChannel.setLightColor(Color.parseColor("#1E3A8A"));
            academicChannel.enableVibration(true);
            academicChannel.setShowBadge(true);
            manager.createNotificationChannel(academicChannel);

            // 3. Support & Grievance Channel
            NotificationChannel supportChannel = new NotificationChannel(
                    CHANNEL_SUPPORT_ID,
                    CHANNEL_SUPPORT_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            supportChannel.setDescription(CHANNEL_SUPPORT_DESC);
            supportChannel.enableLights(true);
            supportChannel.setLightColor(Color.parseColor("#4338CA"));
            supportChannel.enableVibration(true);
            supportChannel.setShowBadge(true);
            manager.createNotificationChannel(supportChannel);
        }
    }

    /**
     * Checks if notification permissions and system settings allow displaying notifications.
     */
    public static boolean areNotificationsEnabled(Context context) {
        if (context == null) return false;
        try {
            NotificationManagerCompat manager = NotificationManagerCompat.from(context);
            if (!manager.areNotificationsEnabled()) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return ContextCompat.checkSelfPermission(context, "android.permission.POST_NOTIFICATIONS")
                        == PackageManager.PERMISSION_GRANTED;
            }
            return true;
        } catch (Throwable t) {
            return true;
        }
    }

    /**
     * Opens system notification settings for the Quizora application.
     */
    public static void openNotificationSettings(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
            } else {
                intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.fromParts("package", context.getPackageName(), null));
            }
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable e) {
            Log.e(TAG, "Failed opening notification settings: " + e.getMessage());
        }
    }

    /**
     * Builds and displays a notification on the device status bar with full BigTextStyle expansion,
     * appropriate channel assignment, and deep link navigation.
     */
    public static void displayNotification(Context context, String title, String body, Map<String, String> dataPayload) {
        if (context == null) return;

        createNotificationChannels(context);

        String safeTitle = !TextUtils.isEmpty(title) ? title : "Quizora Update";
        String safeBody = !TextUtils.isEmpty(body) ? body : "You have a new update in Quizora.";

        String category = dataPayload != null ? dataPayload.get("category") : "SYSTEM";
        String targetScreen = dataPayload != null ? dataPayload.get("target_screen") : "";

        String channelId = CHANNEL_GENERAL_ID;
        if ("TEST".equalsIgnoreCase(category) || "RESULT".equalsIgnoreCase(category)
                || "test_details".equalsIgnoreCase(targetScreen) || "test_result".equalsIgnoreCase(targetScreen)) {
            channelId = CHANNEL_ACADEMIC_ID;
        } else if ("SUPPORT".equalsIgnoreCase(category) || "complaint_details".equalsIgnoreCase(targetScreen)
                || "admin_complaint_details".equalsIgnoreCase(targetScreen)) {
            channelId = CHANNEL_SUPPORT_ID;
        }

        String notifIdStr = dataPayload != null ? (dataPayload.get("notification_id") != null ? dataPayload.get("notification_id") : dataPayload.get("id")) : null;
        int unreadCount = NotificationBadgeManager.recordIncomingNotification(context, notifIdStr);

        int notificationId = NOTIFICATION_ID_GENERATOR.incrementAndGet();

        PendingIntent pendingIntent = createDeepLinkPendingIntent(context, targetScreen, category, dataPayload, notificationId);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        int primaryColor = ContextCompat.getColor(context, R.color.quizora_primary);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(primaryColor)
                .setContentTitle(safeTitle)
                .setContentText(safeBody)
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText(safeBody)
                        .setSummaryText(getChannelSummary(channelId)))
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis())
                .setNumber(unreadCount)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(notificationId, builder.build());
        }
    }

    private static String getChannelSummary(String channelId) {
        if (CHANNEL_ACADEMIC_ID.equals(channelId)) return "Academic";
        if (CHANNEL_SUPPORT_ID.equals(channelId)) return "Support";
        return "Quizora";
    }

    /**
     * Creates a secure PendingIntent targeting the appropriate destination screen.
     * If the session is invalid or logged out, redirects safely to AuthActivity without leaking data.
     * Supports both Admin and Student navigation stacks.
     */
    private static PendingIntent createDeepLinkPendingIntent(
            Context context,
            String targetScreen,
            String category,
            Map<String, String> data,
            int requestCode
    ) {
        SessionManager session = SessionManager.getInstance(context);

        if (!session.isLoggedIn()) {
            Intent authIntent = new Intent(context, AuthActivity.class);
            authIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            return PendingIntent.getActivity(
                    context,
                    requestCode,
                    authIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(session.getUserRole());
        Intent destinationIntent = null;

        int testId = 0;
        int attemptId = 0;
        int complaintId = 0;

        if (data != null) {
            if (data.containsKey("test_id")) {
                try { testId = Integer.parseInt(data.get("test_id")); } catch (Exception ignored) {}
            }
            if (data.containsKey("attempt_id")) {
                try { attemptId = Integer.parseInt(data.get("attempt_id")); } catch (Exception ignored) {}
            }
            if (data.containsKey("complaint_id")) {
                try { complaintId = Integer.parseInt(data.get("complaint_id")); } catch (Exception ignored) {}
            }
        }

        if (isAdmin) {
            if ("complaint_details".equalsIgnoreCase(targetScreen) || "admin_complaint_details".equalsIgnoreCase(targetScreen)
                    || "SUPPORT".equalsIgnoreCase(category)) {
                if (complaintId > 0) {
                    destinationIntent = new Intent(context, AdminComplaintDetailsActivity.class);
                    destinationIntent.putExtra("complaint_id", complaintId);
                }
            }
            if (destinationIntent == null) {
                destinationIntent = new Intent(context, AdminNotificationsActivity.class);
            }

            TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
            stackBuilder.addNextIntent(new Intent(context, AdminMainActivity.class));
            stackBuilder.addNextIntent(destinationIntent);
            return stackBuilder.getPendingIntent(
                    requestCode,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
        }

        // Student Navigation
        if ("test_details".equalsIgnoreCase(targetScreen) || "TEST".equalsIgnoreCase(category)) {
            if (testId > 0) {
                destinationIntent = new Intent(context, TestInstructionsActivity.class);
                destinationIntent.putExtra(TestInstructionsActivity.EXTRA_TEST_ID, testId);
            }
        } else if ("test_result".equalsIgnoreCase(targetScreen) || "RESULT".equalsIgnoreCase(category)) {
            if (attemptId > 0 || testId > 0) {
                destinationIntent = new Intent(context, TestResultActivity.class);
                if (attemptId > 0) destinationIntent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, attemptId);
                if (testId > 0) destinationIntent.putExtra(TestResultActivity.EXTRA_TEST_ID, testId);
            }
        } else if ("complaint_details".equalsIgnoreCase(targetScreen) || "SUPPORT".equalsIgnoreCase(category)) {
            if (complaintId > 0) {
                destinationIntent = new Intent(context, StudentComplaintDetailsActivity.class);
                destinationIntent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT_ID, complaintId);
            }
        }

        if (destinationIntent == null) {
            destinationIntent = new Intent(context, NotificationsActivity.class);
        }

        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(new Intent(context, StudentMainActivity.class));
        stackBuilder.addNextIntent(destinationIntent);

        return stackBuilder.getPendingIntent(
                requestCode,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
