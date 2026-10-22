package com.quizora.app.activities;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.R;
import com.quizora.app.adapters.ComplaintThreadAdapter;
import com.quizora.app.databinding.ActivityAdminComplaintDetailsBinding;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class AdminComplaintDetailsActivity extends AppCompatActivity {

    private ActivityAdminComplaintDetailsBinding binding;
    private SupportRepository supportRepository;
    private ComplaintThreadAdapter threadAdapter;
    private ComplaintModel complaint;
    private int complaintId = 0;
    private final Gson gson = new Gson();

    private Uri selectedImageUri;
    private byte[] selectedImageBytes;
    private String selectedImageFileName;
    private String selectedImageMime = "image/jpeg";

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    processSelectedUri(uri);
                }
            });

    private final ActivityResultLauncher<String> getContentLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    processSelectedUri(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminComplaintDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarAdminComplaintDetails.setNavigationOnClickListener(v -> finish());

        threadAdapter = new ComplaintThreadAdapter();
        threadAdapter.setOnAttachmentClickListener(this::showFullscreenImage);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        binding.rvAdminComplaintMessages.setLayoutManager(lm);
        binding.rvAdminComplaintMessages.setAdapter(threadAdapter);

        if (getIntent().hasExtra("complaint")) {
            complaint = (ComplaintModel) getIntent().getSerializableExtra("complaint");
            if (complaint != null) {
                complaintId = complaint.getId();
                populateHeader(complaint);
            }
        } else if (getIntent().hasExtra("complaint_id")) {
            complaintId = getIntent().getIntExtra("complaint_id", 0);
        }

        binding.btnAdminAttachImage.setOnClickListener(v -> {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            } else {
                getContentLauncher.launch("image/*");
            }
        });
        binding.btnAdminRemoveAttachment.setOnClickListener(v -> clearSelectedAttachment());

        binding.btnAdminUpdateStatus.setOnClickListener(v -> showUpdateStatusDialog());
        binding.btnAdminSendReply.setOnClickListener(v -> sendAdminReply());

        loadDetails();
    }

    private void populateHeader(ComplaintModel item) {
        String studentName = item.getStudentFullName();
        if (studentName.isEmpty()) studentName = "Student #" + item.getId();
        binding.tvAdminDetailStudentName.setText(studentName);

        String email = item.getStudentEmail();
        String className = item.getClassName();
        binding.tvAdminDetailStudentMeta.setText((email.isEmpty() ? "No Email" : email) + " • " + (className.isEmpty() ? "No Class" : className));

        binding.tvAdminDetailCode.setText(item.getComplaintCode());
        binding.tvAdminDetailTitle.setText(item.getTitle());
        binding.tvAdminDetailCategory.setText("Category: " + item.getCategory().replace('_', ' ') + " • Created: " + item.getCreatedAt());
        binding.tvAdminDetailDescription.setText(item.getDescription());

        String status = item.getStatus();
        if ("OPEN".equalsIgnoreCase(status) || "PENDING".equalsIgnoreCase(status) || "IN_REVIEW".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.setText("OPEN");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(true);
            binding.btnAdminSendReply.setEnabled(true);
            binding.btnAdminAttachImage.setEnabled(true);
            binding.etAdminReplyMessage.setHint("Type official reply to student...");
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.setText("RESOLVED");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(false);
            binding.btnAdminSendReply.setEnabled(false);
            binding.btnAdminAttachImage.setEnabled(false);
            clearSelectedAttachment();
            binding.etAdminReplyMessage.setHint("Complaint is resolved (read-only)");
        } else {
            binding.tvAdminDetailStatus.setText("CLOSED");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(false);
            binding.btnAdminSendReply.setEnabled(false);
            binding.btnAdminAttachImage.setEnabled(false);
            clearSelectedAttachment();
            binding.etAdminReplyMessage.setHint("Complaint is closed (read-only)");
        }

        if (item.getResolutionNotes() != null && !item.getResolutionNotes().trim().isEmpty()) {
            binding.tvAdminResolutionNotes.setText("Resolution: " + item.getResolutionNotes());
        } else {
            binding.tvAdminResolutionNotes.setText("Status: " + binding.tvAdminDetailStatus.getText().toString());
        }
    }

    private void loadDetails() {
        if (complaintId <= 0) {
            Toast.makeText(this, "Invalid ticket ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.pbAdminDetailsLoading.setVisibility(View.VISIBLE);

        supportRepository.getComplaintDetails(complaintId, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);

                if (data != null) {
                    if (data.containsKey("complaint")) {
                        ComplaintModel c = gson.fromJson(gson.toJson(data.get("complaint")), ComplaintModel.class);
                        if (c != null) {
                            complaint = c;
                            populateHeader(c);
                        }
                    }

                    if (data.containsKey("messages")) {
                        Type listType = new TypeToken<List<ComplaintMessageModel>>() {}.getType();
                        List<ComplaintMessageModel> msgList = gson.fromJson(gson.toJson(data.get("messages")), listType);
                        if (msgList != null) {
                            threadAdapter.setMessages(msgList);
                        }
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to load details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void processSelectedUri(Uri uri) {
        try {
            selectedImageUri = uri;
            selectedImageMime = getContentResolver().getType(uri);
            if (selectedImageMime == null) selectedImageMime = "image/jpeg";

            selectedImageFileName = "admin_reply_" + System.currentTimeMillis() + (selectedImageMime.contains("png") ? ".png" : ".jpg");

            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) return;
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[8192];
            int nRead;
            while ((nRead = is.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            is.close();

            byte[] bytes = buffer.toByteArray();
            if (bytes.length > 5 * 1024 * 1024) {
                Toast.makeText(this, "Attachment size exceeds 5MB limit", Toast.LENGTH_LONG).show();
                clearSelectedAttachment();
                return;
            }

            selectedImageBytes = bytes;
            binding.ivAdminAttachmentPreview.setImageURI(uri);
            binding.tvAdminAttachmentName.setText(selectedImageFileName);
            binding.layoutAdminAttachmentPreview.setVisibility(View.VISIBLE);

        } catch (Exception e) {
            Toast.makeText(this, "Failed to load image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            clearSelectedAttachment();
        }
    }

    private void clearSelectedAttachment() {
        selectedImageUri = null;
        selectedImageBytes = null;
        binding.ivAdminAttachmentPreview.setImageDrawable(null);
        binding.layoutAdminAttachmentPreview.setVisibility(View.GONE);
    }

    private void sendAdminReply() {
        String msg = binding.etAdminReplyMessage.getText() != null ? binding.etAdminReplyMessage.getText().toString().trim() : "";
        if (msg.isEmpty() && selectedImageBytes == null) return;
        if (msg.isEmpty()) {
            msg = "Attached screenshot";
        }

        final String finalMsg = msg;
        binding.btnAdminSendReply.setEnabled(false);

        if (selectedImageBytes != null) {
            supportRepository.uploadComplaintImage(complaintId, selectedImageBytes, selectedImageFileName, selectedImageMime, new SupportRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String message) {
                    String attachmentUrl = data != null && data.containsKey("attachment_url") ? String.valueOf(data.get("attachment_url")) : null;
                    postAdminReplyMessage(finalMsg, attachmentUrl);
                }

                @Override
                public void onError(String errorCode, String message) {
                    binding.btnAdminSendReply.setEnabled(true);
                    Toast.makeText(AdminComplaintDetailsActivity.this, "Failed to upload image: " + message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            postAdminReplyMessage(finalMsg, null);
        }
    }

    private void postAdminReplyMessage(String message, String attachmentUrl) {
        supportRepository.adminReplyToComplaint(complaintId, message, attachmentUrl, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.btnAdminSendReply.setEnabled(true);
                binding.etAdminReplyMessage.setText("");
                clearSelectedAttachment();
                Toast.makeText(AdminComplaintDetailsActivity.this, "Reply dispatched to student", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.btnAdminSendReply.setEnabled(true);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to send reply", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUpdateStatusDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_complaint_status, null);
        RadioGroup rgStatus = dialogView.findViewById(R.id.rgComplaintStatus);
        EditText etNotes = dialogView.findViewById(R.id.etResolutionNotes);

        String currentStatus = complaint != null ? complaint.getStatus() : "OPEN";
        if ("RESOLVED".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusResolved);
        } else if ("CLOSED".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusClosed);
        } else {
            rgStatus.check(R.id.rbStatusOpen);
        }

        if (complaint != null && complaint.getResolutionNotes() != null) {
            etNotes.setText(complaint.getResolutionNotes());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Update Complaint Status")
                .setView(dialogView)
                .setPositiveButton("Save Status", (dialog, which) -> {
                    int checkedId = rgStatus.getCheckedRadioButtonId();
                    String newStatus = "OPEN";
                    if (checkedId == R.id.rbStatusResolved) newStatus = "RESOLVED";
                    else if (checkedId == R.id.rbStatusClosed) newStatus = "CLOSED";

                    String notes = etNotes.getText().toString().trim();
                    applyStatusUpdate(newStatus, notes);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyStatusUpdate(String status, String notes) {
        binding.pbAdminDetailsLoading.setVisibility(View.VISIBLE);
        supportRepository.updateAdminComplaintStatus(complaintId, status, notes, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, "Status updated to " + status, Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to update status", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFullscreenImage(String imageUrl) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) return;

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_fullscreen_screenshot, null);
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tvFullscreenTitle);
        android.widget.TextView tvCaption = dialogView.findViewById(R.id.tvFullscreenCaption);
        android.widget.ImageView ivImage = dialogView.findViewById(R.id.ivFullscreenImage);
        android.widget.ImageButton btnClose = dialogView.findViewById(R.id.btnCloseFullscreen);

        tvTitle.setText("Attachment");
        tvCaption.setText("Attached screenshot");

        com.quizora.app.utils.ImageLoaderHelper.loadImage(this, imageUrl, ivImage, R.drawable.ic_help);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                .setView(dialogView)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        ivImage.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
