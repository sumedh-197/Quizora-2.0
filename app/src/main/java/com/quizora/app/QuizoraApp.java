package com.quizora.app;

import android.app.Application;
import android.util.Log;

import com.quizora.app.notifications.NotificationHelper;

/**
 * Quizora 2.0 Application class.
 * Initializes notification channels at the process level before any background
 * or foreground services/activities run.
 */
public class QuizoraApp extends Application {

    private static final String TAG = "QuizoraApp";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            NotificationHelper.createNotificationChannels(this);
            Log.d(TAG, "Notification channels registered at Application start.");
        } catch (Throwable t) {
            Log.e(TAG, "Failed to initialize notification channels: " + t.getMessage());
        }
    }
}
