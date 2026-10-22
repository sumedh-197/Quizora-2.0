package com.quizora.app.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import com.quizora.app.R;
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
 * Handles creation of notification channels and rendering of local status-bar notifications
 * with proper deep linking, accessible styling, and safe PendingIntent flags.
 */
public class NotificationHelper {

    private static final String TAG = "NotificationHelper";

    public static final String CHANNEL_GENERAL_ID = "quizora_general_notifications";
    public static final String CHANNEL_GENERAL_NAME = "Quizora Alerts";
    public static final String CHANNEL_GENERAL_DESC = "Assessment schedules, announcements, and results";

    public static final String CHANNEL_ACADEMIC_ID = "quizora_academic_alerts";
    public static final String CHANNEL_ACADEMIC_NAME = "Academic & Tests";
    public static final String CHANNEL_ACADEMIC_DESC = "Upcoming tests, live assessments, and published scores";

    private static final AtomicInteger NOTIFICATION_ID_GENERATOR = new AtomicInteger(1000);

    /**
     * Initializes notification channels required for Android 8.0 (API level 26) and above.
     */
    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;

            // 1. General Announcements & System Channel
            NotificationChannel generalChannel = new NotificationChannel(
                    CHANNEL_GENERAL_ID,
                    CHANNEL_GENERAL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            generalChannel.setDescription(CHANNEL_GENERAL_DESC);
            generalChannel.enableLights(true);
            generalChannel.setLightColor(Color.BLUE);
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
            academicChannel.setLightColor(Color.BLUE);
            academicChannel.enableVibration(true);
            academicChannel.setShowBadge(true);
            manager.createNotificationChannel(academicChannel);
        }
    }

    /**
     * Builds and displays a notification on the device status bar.
     */
    public static void displayNotification(Context context, String title, String body, Map<String, String> dataPayload) {
        if (context == null) return;

        createNotificationChannels(context);

        String safeTitle = !TextUtils.isEmpty(title) ? title : "Quizora Update";
        String safeBody = !TextUtils.isEmpty(body) ? body : "You have a new update in Quizora.";

        String category = dataPayload != null ? dataPayload.get("category") : "SYSTEM";
        String targetScreen = dataPayload != null ? dataPayload.get("target_screen") : "";
        String channelId = ("TEST".equalsIgnoreCase(category) || "RESULT".equalsIgnoreCase(category))
                ? CHANNEL_ACADEMIC_ID
                : CHANNEL_GENERAL_ID;

        int notificationId = NOTIFICATION_ID_GENERATOR.incrementAndGet();

        PendingIntent pendingIntent = createDeepLinkPendingIntent(context, targetScreen, category, dataPayload, notificationId);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        int primaryColor = ContextCompat.getColor(context, R.color.quizora_primary);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(primaryColor)
                .setContentTitle(safeTitle)
                .setContentText(safeBody)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(safeBody))
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(notificationId, builder.build());
        }
    }

    /**
     * Creates a secure PendingIntent targeting the appropriate destination screen.
     * If the session is invalid or logged out, redirects safely to AuthActivity without leaking data.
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

        // Use TaskStackBuilder so back button returns user to StudentMainActivity
        TaskStackBuilder stackBuilder = TaskStackBuilder.create(context);
        stackBuilder.addNextIntent(new Intent(context, StudentMainActivity.class));
        stackBuilder.addNextIntent(destinationIntent);

        return stackBuilder.getPendingIntent(
                requestCode,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
