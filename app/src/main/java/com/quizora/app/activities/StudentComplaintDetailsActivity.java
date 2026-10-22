package com.quizora.app.activities;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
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
import com.quizora.app.databinding.ActivityStudentComplaintDetailsBinding;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StudentComplaintDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_COMPLAINT = "extra_complaint";
    public static final String EXTRA_COMPLAINT_ID = "extra_complaint_id";

    private ActivityStudentComplaintDetailsBinding binding;
    private SupportRepository supportRepository;
    private ComplaintThreadAdapter threadAdapter;
    private ComplaintModel complaint;
    private int complaintId = 0;
    private final Gson gson = new Gson();

    private Uri selectedImageUri = null;
    private byte[] selectedImageBytes = null;
    private String selectedImageMime = "image/jpeg";
    private String selectedImageFileName = "attachment.jpg";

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
        binding = ActivityStudentComplaintDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarComplaintDetails.setNavigationOnClickListener(v -> finish());

        threadAdapter = new ComplaintThreadAdapter();
        threadAdapter.setOnAttachmentClickListener(this::showFullscreenImage);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvComplaintMessages.setLayoutManager(lm);
        binding.rvComplaintMessages.setAdapter(threadAdapter);

        if (getIntent().hasExtra(EXTRA_COMPLAINT)) {
            complaint = (ComplaintModel) getIntent().getSerializableExtra(EXTRA_COMPLAINT);
            if (complaint != null) {
                complaintId = complaint.getId();
                populateHeader(complaint);
            }
        } else if (getIntent().hasExtra(EXTRA_COMPLAINT_ID)) {
            complaintId = getIntent().getIntExtra(EXTRA_COMPLAINT_ID, 0);
        }

        binding.btnAttachImage.setOnClickListener(v -> {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            } else {
                getContentLauncher.launch("image/*");
            }
        });

        binding.btnRemoveAttachment.setOnClickListener(v -> clearSelectedAttachment());
        binding.btnSendReply.setOnClickListener(v -> sendReply());

        loadDetails();
    }

    private void processSelectedUri(Uri uri) {
        try {
            selectedImageUri = uri;
            selectedImageMime = getContentResolver().getType(uri);
            if (selectedImageMime == null) selectedImageMime = "image/jpeg";

            selectedImageFileName = "screenshot_" + System.currentTimeMillis() + (selectedImageMime.contains("png") ? ".png" : ".jpg");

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
            binding.ivAttachmentPreview.setImageURI(uri);
            binding.tvAttachmentName.setText(selectedImageFileName);
            binding.layoutAttachmentPreview.setVisibility(View.VISIBLE);

        } catch (Exception e) {
            Toast.makeText(this, "Failed to load image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            clearSelectedAttachment();
        }
    }

    private void clearSelectedAttachment() {
        selectedImageUri = null;
        selectedImageBytes = null;
        binding.ivAttachmentPreview.setImageDrawable(null);
        binding.layoutAttachmentPreview.setVisibility(View.GONE);
    }

    private void populateHeader(ComplaintModel item) {
        binding.tvDetailCode.setText(item.getComplaintCode());
        binding.tvDetailTitle.setText(item.getTitle());
        binding.tvDetailCategory.setText("Category: " + item.getCategory().replace('_', ' ') + " • " + item.getCreatedAt());
        binding.tvDetailDescription.setText(item.getDescription());

        String status = item.getStatus();
        if ("OPEN".equalsIgnoreCase(status) || "PENDING".equalsIgnoreCase(status) || "IN_REVIEW".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.setText("OPEN");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.GONE);
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.setText("RESOLVED");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.GONE);
            binding.layoutAttachmentPreview.setVisibility(View.GONE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setText("This complaint is resolved and is read-only. Further replies are disabled.");
        } else {
            binding.tvDetailStatus.setText("CLOSED");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.GONE);
            binding.layoutAttachmentPreview.setVisibility(View.GONE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setText("This complaint is closed and is read-only. Further replies are disabled.");
        }

        if (item.getResolutionNotes() != null && !item.getResolutionNotes().trim().isEmpty()) {
            binding.tvDetailResolution.setVisibility(View.VISIBLE);
            binding.tvDetailResolution.setText("Resolution: " + item.getResolutionNotes());
        } else {
            binding.tvDetailResolution.setVisibility(View.GONE);
        }
    }

    private void loadDetails() {
        if (complaintId <= 0) {
            Toast.makeText(this, "Invalid ticket ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.pbDetailsLoading.setVisibility(View.VISIBLE);

        supportRepository.getComplaintDetails(complaintId, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbDetailsLoading.setVisibility(View.GONE);
                binding.layoutDetailsContent.setVisibility(View.VISIBLE);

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
                            if (!msgList.isEmpty()) {
                                binding.rvComplaintMessages.scrollToPosition(msgList.size() - 1);
                            }
                        }
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(StudentComplaintDetailsActivity.this, message != null ? message : "Failed to load details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendReply() {
        String msg = binding.etReplyMessage.getText() != null ? binding.etReplyMessage.getText().toString().trim() : "";
        if (msg.isEmpty() && selectedImageBytes == null) {
            return;
        }
        if (msg.isEmpty()) {
            msg = "Attached image";
        }

        final String finalMsg = msg;
        binding.btnSendReply.setEnabled(false);

        if (selectedImageBytes != null) {
            supportRepository.uploadComplaintImage(complaintId, selectedImageBytes, selectedImageFileName, selectedImageMime, new SupportRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String message) {
                    String attachmentUrl = data != null && data.containsKey("attachment_url") ? String.valueOf(data.get("attachment_url")) : null;
                    postReplyMessage(finalMsg, attachmentUrl);
                }

                @Override
                public void onError(String errorCode, String message) {
                    binding.btnSendReply.setEnabled(true);
                    Toast.makeText(StudentComplaintDetailsActivity.this, "Failed to upload image: " + message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            postReplyMessage(finalMsg, null);
        }
    }

    private void postReplyMessage(String message, String attachmentUrl) {
        supportRepository.replyToComplaint(complaintId, message, attachmentUrl, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.btnSendReply.setEnabled(true);
                binding.etReplyMessage.setText("");
                clearSelectedAttachment();
                Toast.makeText(StudentComplaintDetailsActivity.this, "Reply posted", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.btnSendReply.setEnabled(true);
                Toast.makeText(StudentComplaintDetailsActivity.this, message != null ? message : "Failed to send reply", Toast.LENGTH_SHORT).show();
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

        AlertDialog dialog = new MaterialAlertDialogBuilder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                .setView(dialogView)
                .create();

        btnClose.setOnClickListener(v -> dialog.dismiss());
        ivImage.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }
}
