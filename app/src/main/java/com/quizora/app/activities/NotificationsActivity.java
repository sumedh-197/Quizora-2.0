package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.quizora.app.R;
import com.quizora.app.adapters.NotificationsAdapter;
import com.quizora.app.databinding.ActivityNotificationsBinding;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.repository.StudentRepository;
import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {
    private NotificationsAdapter adapter;
    private ActivityNotificationsBinding binding;
    private StudentRepository studentRepository;
    private final List<NotificationModel> allNotifications = new ArrayList<>();
    private boolean isUnreadOnlyFilter = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.studentRepository = new StudentRepository(this);

        this.binding.toolbarNotifications.setNavigationOnClickListener(v -> finish());
        this.binding.toolbarNotifications.inflateMenu(R.menu.menu_notifications);
        this.binding.toolbarNotifications.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notif_diagnostics) {
                showNotificationSettingsDialog();
                return true;
            }
            return false;
        });

        this.adapter = new NotificationsAdapter(notification -> {
            boolean wasUnread = !notification.isRead();
            if (wasUnread) {
                notification.setRead(true);
                adapter.notifyDataSetChanged();
                com.quizora.app.notifications.NotificationBadgeManager.markAsRead(
                        NotificationsActivity.this,
                        String.valueOf(notification.getNotificationId())
                );
                studentRepository.markNotificationRead(notification.getNotificationId(), new StudentRepository.ApiCallback<Void>() {
                    @Override
                    public void onSuccess(Void data, String message) {
                        applyFilter();
                    }

                    @Override
                    public void onError(String errorCode, String message) {}
                });
            }

            String dateStr = notification.getCreatedAt() != null && !notification.getCreatedAt().isEmpty()
                    ? "\n\nDate: " + notification.getCreatedAt()
                    : "";

            new com.google.android.material.dialog.MaterialAlertDialogBuilder(NotificationsActivity.this)
                    .setTitle(notification.getTitle())
                    .setMessage(notification.getMessage() + dateStr)
                    .setPositiveButton("Close", null)
                    .show();
        });

        this.binding.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvNotifications.setAdapter(this.adapter);

        this.binding.chipGroupNotifFilter.setOnCheckedChangeListener((group, checkedId) -> {
            isUnreadOnlyFilter = (checkedId == R.id.chipNotifUnread);
            applyFilter();
        });

        this.binding.btnRetryNotif.setOnClickListener(v -> loadNotifications());

        loadNotifications();
    }

    private boolean isLoading = false;

    private void loadNotifications() {
        if (isLoading) return;
        isLoading = true;
        this.binding.pbNotifLoading.setVisibility(View.VISIBLE);
        this.binding.errorViewNotif.setVisibility(View.GONE);
        this.binding.emptyViewNotif.setVisibility(View.GONE);
        this.binding.rvNotifications.setVisibility(View.GONE);

        this.studentRepository.getNotifications(new StudentRepository.ApiCallback<List<NotificationModel>>() {
            @Override
            public void onSuccess(List<NotificationModel> data, String message) {
                isLoading = false;
                binding.pbNotifLoading.setVisibility(View.GONE);
                binding.errorViewNotif.setVisibility(View.GONE);

                allNotifications.clear();
                if (data != null) {
                    allNotifications.addAll(data);
                }
                com.quizora.app.notifications.NotificationBadgeManager.syncServerNotifications(NotificationsActivity.this, allNotifications);
                applyFilter();
            }

            @Override
            public void onError(String errorCode, String message) {
                isLoading = false;
                binding.pbNotifLoading.setVisibility(View.GONE);
                binding.rvNotifications.setVisibility(View.GONE);
                binding.emptyViewNotif.setVisibility(View.GONE);
                binding.errorViewNotif.setVisibility(View.VISIBLE);
                binding.tvNotifErrorMessage.setText(message != null ? message : "Failed to load notifications.");
            }
        });
    }

    private void applyFilter() {
        if (binding == null) return;
        List<NotificationModel> filtered = new ArrayList<>();
        for (NotificationModel n : allNotifications) {
            if (isUnreadOnlyFilter) {
                if (!n.isRead()) {
                    filtered.add(n);
                }
            } else {
                filtered.add(n);
            }
        }

        if (filtered.isEmpty()) {
            binding.rvNotifications.setVisibility(View.GONE);
            binding.emptyViewNotif.setVisibility(View.VISIBLE);
            if (isUnreadOnlyFilter) {
                binding.tvEmptyNotifTitle.setText("No Unread Notifications");
                binding.tvEmptyNotifSubtitle.setText("You have read all your notifications.");
            } else {
                binding.tvEmptyNotifTitle.setText("You're all caught up");
                binding.tvEmptyNotifSubtitle.setText("No notifications to display at this time.");
            }
        } else {
            adapter.setItems(filtered);
            binding.emptyViewNotif.setVisibility(View.GONE);
            binding.rvNotifications.setVisibility(View.VISIBLE);
        }
    }

    private void showNotificationSettingsDialog() {
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_notification_settings, null);
        android.widget.TextView tvPermission = dialogView.findViewById(R.id.tvSystemPermissionStatus);
        android.widget.TextView tvToken = dialogView.findViewById(R.id.tvDeviceTokenPreview);
        android.widget.TextView tvSync = dialogView.findViewById(R.id.tvServerSyncStatus);
        com.google.android.material.button.MaterialButton btnCopy = dialogView.findViewById(R.id.btnCopyFcmToken);
        com.google.android.material.button.MaterialButton btnResync = dialogView.findViewById(R.id.btnResyncToken);
        com.google.android.material.button.MaterialButton btnSettings = dialogView.findViewById(R.id.btnOpenSystemSettings);

        boolean enabled = com.quizora.app.notifications.NotificationHelper.areNotificationsEnabled(this);
        if (enabled) {
            tvPermission.setText("Notifications: Enabled");
            tvPermission.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.status_success));
            btnSettings.setVisibility(View.GONE);
        } else {
            tvPermission.setText("Notifications: Disabled / Blocked");
            tvPermission.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.status_warning));
            btnSettings.setVisibility(View.VISIBLE);
        }

        String token = com.quizora.app.notifications.NotificationTokenManager.getCachedToken(this);
        if (token != null && !token.trim().isEmpty()) {
            tvToken.setText(token);
            tvSync.setText("Token registered with backend");
            tvSync.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.status_success));
        } else {
            tvToken.setText("Fetching token...");
            tvSync.setText("Requesting token from Google...");
        }

        btnCopy.setOnClickListener(v -> com.quizora.app.notifications.NotificationTokenManager.copyTokenToClipboard(this));

        btnResync.setOnClickListener(v -> {
            btnResync.setEnabled(false);
            tvSync.setText("Syncing with backend...");
            com.quizora.app.notifications.NotificationTokenManager.syncDeviceToken(this, true, new com.quizora.app.notifications.NotificationTokenManager.TokenSyncCallback() {
                @Override
                public void onSuccess(String syncedToken) {
                    btnResync.setEnabled(true);
                    tvToken.setText(syncedToken);
                    tvSync.setText("Successfully registered with backend server");
                    tvSync.setTextColor(androidx.core.content.ContextCompat.getColor(NotificationsActivity.this, R.color.status_success));
                }

                @Override
                public void onError(String message) {
                    btnResync.setEnabled(true);
                    tvSync.setText("Sync error: " + message);
                    tvSync.setTextColor(androidx.core.content.ContextCompat.getColor(NotificationsActivity.this, R.color.status_danger));
                }
            });
        });

        btnSettings.setOnClickListener(v -> com.quizora.app.notifications.NotificationHelper.openNotificationSettings(this));

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Notification Status & Settings")
                .setView(dialogView)
                .setPositiveButton("Done", null)
                .show();
    }
}
