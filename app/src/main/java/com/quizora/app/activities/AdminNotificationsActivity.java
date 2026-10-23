package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminNotificationsBinding;
import com.quizora.app.databinding.ItemAnnouncementHistoryBinding;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminNotificationsActivity extends AppCompatActivity {

    private ActivityAdminNotificationsBinding binding;
    private AdminRepository adminRepository;
    private final List<Map<String, Object>> notificationList = new ArrayList<>();
    private AdminNotifAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        binding.toolbarAdminNotifications.setNavigationOnClickListener(v -> finish());
        binding.toolbarAdminNotifications.inflateMenu(R.menu.menu_notifications);
        binding.toolbarAdminNotifications.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notif_diagnostics) {
                showNotificationSettingsDialog();
                return true;
            }
            return false;
        });

        // Announcements hub shortcut
        binding.cardGoToAnnouncements.setOnClickListener(v -> {
            startActivity(new Intent(AdminNotificationsActivity.this, AdminAnnouncementsActivity.class));
        });

        // Quick action: Pending approvals
        binding.cardPendingApprovalsAction.setOnClickListener(v -> {
            // Open students tab if parent is main, or open Student list
            Intent intent = new Intent(AdminNotificationsActivity.this, AdminMainActivity.class);
            intent.putExtra("NAVIGATE_TO", "PENDING_STUDENTS");
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        // Quick action: Requests
        binding.cardProfileRequestsAction.setOnClickListener(v -> {
            startActivity(new Intent(AdminNotificationsActivity.this, AdminRequestsActivity.class));
        });

        adapter = new AdminNotifAdapter();
        binding.rvAdminNotifications.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminNotifications.setAdapter(adapter);

        loadAdminNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAdminNotifications();
    }

    private void loadAdminNotifications() {
        binding.pbAdminNotifLoading.setVisibility(View.VISIBLE);
        binding.layoutEmptyAdminNotif.setVisibility(View.GONE);

        adminRepository.getAdminNotifications(new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminNotifLoading.setVisibility(View.GONE);

                if (data != null) {
                    if (data.get("pending_approvals_count") instanceof Number) {
                        int approvals = ((Number) data.get("pending_approvals_count")).intValue();
                        binding.tvPendingApprovalsCount.setText(String.valueOf(approvals));
                    }
                    if (data.get("pending_profile_requests_count") instanceof Number) {
                        int requests = ((Number) data.get("pending_profile_requests_count")).intValue();
                        binding.tvProfileRequestsCount.setText(String.valueOf(requests));
                    }

                    notificationList.clear();
                    Object notifs = data.get("notifications");
                    if (notifs instanceof List) {
                        for (Object o : (List<?>) notifs) {
                            if (o instanceof Map) {
                                notificationList.add((Map<String, Object>) o);
                            }
                        }
                    }
                }

                adapter.notifyDataSetChanged();

                if (notificationList.isEmpty()) {
                    binding.layoutEmptyAdminNotif.setVisibility(View.VISIBLE);
                    binding.rvAdminNotifications.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyAdminNotif.setVisibility(View.GONE);
                    binding.rvAdminNotifications.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminNotifLoading.setVisibility(View.GONE);
                if (notificationList.isEmpty()) {
                    binding.layoutEmptyAdminNotif.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private class AdminNotifAdapter extends RecyclerView.Adapter<AdminNotifAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAnnouncementHistoryBinding itemBinding = ItemAnnouncementHistoryBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = notificationList.get(position);

            String title = item.get("title") != null ? String.valueOf(item.get("title")) : "System Alert";
            String msg = item.get("message") != null ? String.valueOf(item.get("message")) : "";
            String category = item.get("category") != null ? String.valueOf(item.get("category")) : "SYSTEM";
            String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";

            holder.binding.tvAnnouncementTitle.setText(title);
            holder.binding.tvAnnouncementMessage.setText(msg);
            holder.binding.tvAnnouncementDate.setText(date);
            holder.binding.tvAnnouncementBadge.setText(category);
            holder.binding.tvAnnouncementAudience.setText("Admin Alert");
            holder.binding.tvAnnouncementRecipients.setVisibility(View.GONE);
        }

        @Override
        public int getItemCount() {
            return notificationList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAnnouncementHistoryBinding binding;

            ViewHolder(ItemAnnouncementHistoryBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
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
                    tvSync.setTextColor(androidx.core.content.ContextCompat.getColor(AdminNotificationsActivity.this, R.color.status_success));
                }

                @Override
                public void onError(String message) {
                    btnResync.setEnabled(true);
                    tvSync.setText("Sync error: " + message);
                    tvSync.setTextColor(androidx.core.content.ContextCompat.getColor(AdminNotificationsActivity.this, R.color.status_danger));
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
