package com.quizora.app.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminAnnouncementsBinding;
import com.quizora.app.databinding.DialogCreateAnnouncementBinding;
import com.quizora.app.databinding.DialogPreviewAnnouncementBinding;
import com.quizora.app.databinding.ItemAnnouncementHistoryBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminAnnouncementsActivity extends AppCompatActivity {

    private ActivityAdminAnnouncementsBinding binding;
    private AdminRepository adminRepository;
    private final List<Map<String, Object>> historyList = new ArrayList<>();
    private final List<ClassModel> classesList = new ArrayList<>();
    private AnnouncementHistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminAnnouncementsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        binding.toolbarAnnouncements.setNavigationOnClickListener(v -> finish());

        adapter = new AnnouncementHistoryAdapter();
        binding.rvAnnouncementsHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAnnouncementsHistory.setAdapter(adapter);

        binding.btnCreateAnnouncement.setOnClickListener(v -> showCreateAnnouncementDialog());
        binding.btnRetryAnnouncements.setOnClickListener(v -> loadHistory());

        loadClasses();
        loadHistory();
    }

    private void loadClasses() {
        adminRepository.getClasses(new AdminRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> data, String message) {
                classesList.clear();
                if (data != null) {
                    classesList.addAll(data);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                // Classes can still be retried if needed
            }
        });
    }

    private void loadHistory() {
        binding.pbAnnouncementsLoading.setVisibility(View.VISIBLE);
        binding.layoutEmptyAnnouncements.setVisibility(View.GONE);
        binding.layoutErrorAnnouncements.setVisibility(View.GONE);
        binding.rvAnnouncementsHistory.setVisibility(View.GONE);

        adminRepository.getAnnouncementHistory(new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAnnouncementsLoading.setVisibility(View.GONE);
                historyList.clear();

                if (data != null) {
                    Object obj = data.get("announcements");
                    if (obj == null) {
                        obj = data.get("notifications");
                    }
                    if (obj instanceof List) {
                        for (Object item : (List<?>) obj) {
                            if (item instanceof Map) {
                                historyList.add((Map<String, Object>) item);
                            }
                        }
                    }
                }

                adapter.notifyDataSetChanged();

                if (historyList.isEmpty()) {
                    binding.layoutEmptyAnnouncements.setVisibility(View.VISIBLE);
                    binding.rvAnnouncementsHistory.setVisibility(View.GONE);
                    binding.tvAnnouncementCount.setText("0 Sent");
                } else {
                    binding.layoutEmptyAnnouncements.setVisibility(View.GONE);
                    binding.rvAnnouncementsHistory.setVisibility(View.VISIBLE);
                    binding.tvAnnouncementCount.setText(historyList.size() + " Sent");
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAnnouncementsLoading.setVisibility(View.GONE);
                binding.rvAnnouncementsHistory.setVisibility(View.GONE);
                binding.layoutEmptyAnnouncements.setVisibility(View.GONE);
                binding.layoutErrorAnnouncements.setVisibility(View.VISIBLE);
                binding.tvAnnouncementsError.setText(message != null ? message : "Failed to load announcement history.");
            }
        });
    }

    private void showCreateAnnouncementDialog() {
        DialogCreateAnnouncementBinding dBinding = DialogCreateAnnouncementBinding.inflate(getLayoutInflater());

        // Setup Class spinner if classes available
        List<String> classNames = new ArrayList<>();
        for (ClassModel c : classesList) {
            classNames.add(c.getName() + " (" + c.getAcademicYear() + ")");
        }
        ArrayAdapter<String> classAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, classNames);
        dBinding.spClassSelector.setAdapter(classAdapter);

        dBinding.rgAudience.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbAudienceClass) {
                dBinding.spClassSelector.setVisibility(View.VISIBLE);
            } else {
                dBinding.spClassSelector.setVisibility(View.GONE);
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dBinding.getRoot())
                .create();

        // Preview button action
        dBinding.btnPreview.setOnClickListener(v -> {
            String title = dBinding.etTitle.getText() != null ? dBinding.etTitle.getText().toString().trim() : "";
            String message = dBinding.etMessage.getText() != null ? dBinding.etMessage.getText().toString().trim() : "";

            if (title.isEmpty()) {
                dBinding.tilTitle.setError("Title is required for preview");
                return;
            }
            dBinding.tilTitle.setError(null);

            if (message.isEmpty()) {
                dBinding.tilMessage.setError("Message body is required for preview");
                return;
            }
            dBinding.tilMessage.setError(null);

            boolean isClass = dBinding.rbAudienceClass.isChecked();
            String audienceLabel = "All Active Students";
            if (isClass) {
                int pos = dBinding.spClassSelector.getSelectedItemPosition();
                if (pos >= 0 && pos < classesList.size()) {
                    audienceLabel = "Class: " + classesList.get(pos).getName();
                } else {
                    audienceLabel = "Specific Class";
                }
            }

            showPreviewDialog(title, message, audienceLabel, () -> {
                // Confirm & Send callback from preview dialog
                dialog.dismiss();
                performBroadcast(title, message, isClass, dBinding.spClassSelector.getSelectedItemPosition());
            });
        });

        // Broadcast button action
        dBinding.btnBroadcast.setOnClickListener(v -> {
            String title = dBinding.etTitle.getText() != null ? dBinding.etTitle.getText().toString().trim() : "";
            String message = dBinding.etMessage.getText() != null ? dBinding.etMessage.getText().toString().trim() : "";

            if (title.isEmpty()) {
                dBinding.tilTitle.setError("Title is required");
                return;
            }
            dBinding.tilTitle.setError(null);

            if (message.isEmpty()) {
                dBinding.tilMessage.setError("Message body is required");
                return;
            }
            dBinding.tilMessage.setError(null);

            boolean isClass = dBinding.rbAudienceClass.isChecked();
            if (isClass && classesList.isEmpty()) {
                Toast.makeText(this, "No classes available. Please create a class first.", Toast.LENGTH_SHORT).show();
                return;
            }

            dBinding.pbDialogLoading.setVisibility(View.VISIBLE);
            dBinding.btnBroadcast.setEnabled(false);
            dBinding.btnPreview.setEnabled(false);

            int classPos = dBinding.spClassSelector.getSelectedItemPosition();
            String targetType = isClass ? "CLASS" : "ALL";
            Integer targetId = (isClass && classPos >= 0 && classPos < classesList.size())
                    ? classesList.get(classPos).getId() : null;

            adminRepository.broadcastNotification(title, message, targetType, targetId, "NORMAL", new AdminRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String msg) {
                    dialog.dismiss();
                    Toast.makeText(AdminAnnouncementsActivity.this, msg != null ? msg : "Announcement sent successfully!", Toast.LENGTH_LONG).show();
                    loadHistory();
                }

                @Override
                public void onError(String errorCode, String msg) {
                    dBinding.pbDialogLoading.setVisibility(View.GONE);
                    dBinding.btnBroadcast.setEnabled(true);
                    dBinding.btnPreview.setEnabled(true);
                    Toast.makeText(AdminAnnouncementsActivity.this, "Error: " + msg, Toast.LENGTH_LONG).show();
                }
            });
        });

        dialog.show();
    }

    private void showPreviewDialog(String title, String message, String audienceLabel, Runnable onConfirmSend) {
        DialogPreviewAnnouncementBinding pBinding = DialogPreviewAnnouncementBinding.inflate(getLayoutInflater());
        pBinding.tvPreviewTitle.setText(title);
        pBinding.tvPreviewMessage.setText(message);
        pBinding.tvPreviewAudienceChip.setText(audienceLabel);

        AlertDialog previewDialog = new MaterialAlertDialogBuilder(this)
                .setView(pBinding.getRoot())
                .create();

        pBinding.btnPreviewEdit.setOnClickListener(v -> previewDialog.dismiss());
        pBinding.btnPreviewConfirmSend.setOnClickListener(v -> {
            previewDialog.dismiss();
            if (onConfirmSend != null) {
                onConfirmSend.run();
            }
        });

        previewDialog.show();
    }

    private void performBroadcast(String title, String message, boolean isClass, int classPos) {
        String targetType = isClass ? "CLASS" : "ALL";
        Integer targetId = (isClass && classPos >= 0 && classPos < classesList.size())
                ? classesList.get(classPos).getId() : null;

        binding.pbAnnouncementsLoading.setVisibility(View.VISIBLE);
        adminRepository.broadcastNotification(title, message, targetType, targetId, "NORMAL", new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                binding.pbAnnouncementsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminAnnouncementsActivity.this, msg != null ? msg : "Announcement broadcasted successfully!", Toast.LENGTH_LONG).show();
                loadHistory();
            }

            @Override
            public void onError(String errorCode, String msg) {
                binding.pbAnnouncementsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminAnnouncementsActivity.this, "Broadcast error: " + msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    // --- Recycler View Adapter for Announcement History ---
    private class AnnouncementHistoryAdapter extends RecyclerView.Adapter<AnnouncementHistoryAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAnnouncementHistoryBinding itemBinding = ItemAnnouncementHistoryBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = historyList.get(position);

            String title = item.get("title") != null ? String.valueOf(item.get("title")) : "Announcement";
            String message = item.get("message") != null ? String.valueOf(item.get("message"))
                    : (item.get("content") != null ? String.valueOf(item.get("content")) : "");
            String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";
            String targetRole = item.get("target_role") != null ? String.valueOf(item.get("target_role")) : "STUDENT";

            int recipientsCount = 0;
            if (item.get("recipients_count") instanceof Number) {
                recipientsCount = ((Number) item.get("recipients_count")).intValue();
            }
            int readCount = 0;
            if (item.get("read_count") instanceof Number) {
                readCount = ((Number) item.get("read_count")).intValue();
            }

            holder.binding.tvAnnouncementBadge.setVisibility(View.GONE);
            holder.binding.tvAnnouncementTitle.setText(title);
            holder.binding.tvAnnouncementMessage.setText(message);
            holder.binding.tvAnnouncementDate.setText(date);

            String audience = "All Students";
            if ("ALL".equalsIgnoreCase(targetRole)) {
                audience = "All Users";
            }
            holder.binding.tvAnnouncementAudience.setText(audience);

            String deliveryStatusText;
            if (recipientsCount > 0) {
                deliveryStatusText = "Sent to " + recipientsCount + " students (" + readCount + " read)";
            } else {
                deliveryStatusText = "Sent to all students";
            }
            holder.binding.tvAnnouncementRecipients.setText(deliveryStatusText);
            holder.binding.tvAnnouncementRecipients.setVisibility(View.VISIBLE);

            final int finalRecipients = recipientsCount;
            final int finalRead = readCount;
            final String finalAudience = audience;
            final String finalTitle = title;
            final String finalMessage = message;
            final String finalDate = date;

            int announcementId = 0;
            if (item.get("id") instanceof Number) {
                announcementId = ((Number) item.get("id")).intValue();
            }
            final int finalId = announcementId;

            holder.itemView.setOnClickListener(v -> {
                showAnnouncementDetailDialog(finalId, finalTitle, finalMessage, finalDate, finalAudience, finalRecipients, finalRead);
            });
        }

        @Override
        public int getItemCount() {
            return historyList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAnnouncementHistoryBinding binding;

            ViewHolder(ItemAnnouncementHistoryBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }

    private void showAnnouncementDetailDialog(int announcementId, String title, String message, String date, String audience, int recipientsCount, int readCount) {
        if (announcementId <= 0) {
            String readPercentStr = recipientsCount > 0 ? String.format(Locale.getDefault(), " (%.0f%%)", ((double) readCount / recipientsCount) * 100.0) : "";
            String details = "Audience: " + audience + "\n"
                    + "Sent At: " + date + "\n"
                    + "Delivery: Delivered to " + recipientsCount + " student account(s)\n"
                    + "Read Status: " + readCount + " of " + recipientsCount + " confirmed read" + readPercentStr + "\n\n"
                    + "Announcement Message:\n" + message;

            new MaterialAlertDialogBuilder(this)
                    .setTitle(title)
                    .setMessage(details)
                    .setPositiveButton("Close", null)
                    .show();
            return;
        }

        androidx.appcompat.app.AlertDialog progressDialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Loading Details...")
                .setMessage("Retrieving recipient delivery and seen records...")
                .setCancelable(true)
                .show();

        adminRepository.getAnnouncementDetails(announcementId, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                if (isFinishing()) return;
                progressDialog.dismiss();

                StringBuilder sb = new StringBuilder();
                sb.append("Title: ").append(title).append("\n");
                sb.append("Sent: ").append(date).append("\n");
                sb.append("Audience: ").append(audience).append("\n");
                sb.append("Recorded Recipients: ").append(recipientsCount).append("\n");
                String readPercent = recipientsCount > 0 ? String.format(Locale.getDefault(), " (%.0f%%)", ((double) readCount / recipientsCount) * 100.0) : "";
                sb.append("Confirmed Seen: ").append(readCount).append(" of ").append(recipientsCount).append(readPercent).append("\n\n");
                sb.append("Announcement Message:\n").append(message).append("\n\n");
                sb.append("--- Student Recipient Records ---\n");

                boolean hasRecipients = false;
                if (data != null && data.get("announcement") instanceof Map) {
                    Map<?, ?> ann = (Map<?, ?>) data.get("announcement");
                    Object recList = ann.get("recipients");
                    if (recList instanceof List) {
                        List<?> list = (List<?>) recList;
                        if (!list.isEmpty()) {
                            hasRecipients = true;
                            for (Object item : list) {
                                if (item instanceof Map) {
                                    Map<?, ?> r = (Map<?, ?>) item;
                                    String sName = String.valueOf(r.get("student_name"));
                                    String sEmail = String.valueOf(r.get("email"));
                                    String sClass = r.get("class_name") != null ? String.valueOf(r.get("class_name")) : "N/A";
                                    boolean isRead = Boolean.TRUE.equals(r.get("is_read"));
                                    String readAt = r.get("read_at") != null ? String.valueOf(r.get("read_at")) : null;

                                    sb.append("• ").append(sName).append(" (").append(sClass).append(")\n");
                                    sb.append("  ").append(sEmail).append(" — ");
                                    if (isRead && readAt != null && !readAt.isEmpty() && !"null".equalsIgnoreCase(readAt)) {
                                        sb.append("Seen on ").append(readAt).append("\n");
                                    } else {
                                        sb.append("Delivered\n");
                                    }
                                }
                            }
                        }
                    }
                }

                if (!hasRecipients) {
                    sb.append("No individual student delivery records found.\n");
                }

                new MaterialAlertDialogBuilder(AdminAnnouncementsActivity.this)
                        .setTitle("Announcement Details")
                        .setMessage(sb.toString())
                        .setPositiveButton("Close", null)
                        .show();
            }

            @Override
            public void onError(String errorCode, String errorMsg) {
                if (isFinishing()) return;
                progressDialog.dismiss();

                String fallbackDetails = "Audience: " + audience + "\n"
                        + "Sent At: " + date + "\n"
                        + "Delivery: Delivered to " + recipientsCount + " student account(s)\n"
                        + "Read Status: " + readCount + " of " + recipientsCount + " confirmed read\n\n"
                        + "Announcement Message:\n" + message;

                new MaterialAlertDialogBuilder(AdminAnnouncementsActivity.this)
                        .setTitle(title)
                        .setMessage(fallbackDetails)
                        .setPositiveButton("Close", null)
                        .show();
            }
        });
    }
}
