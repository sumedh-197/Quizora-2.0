package com.quizora.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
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
import androidx.core.content.ContextCompat;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminComplaintDetailsActivity extends AppCompatActivity {

    private ActivityAdminComplaintDetailsBinding binding;
    private SupportRepository supportRepository;
    private ComplaintThreadAdapter threadAdapter;
    private ComplaintModel complaint;
    private int complaintId = 0;
    private final Gson gson = new Gson();

    private final List<RaiseComplaintActivity.AttachedImageItem> selectedAttachments = new ArrayList<>();
    private boolean isSendingReply = false;

    private final ActivityResultLauncher<String[]> photoPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean isGranted = false;
                for (Boolean granted : result.values()) {
                    if (Boolean.TRUE.equals(granted)) {
                        isGranted = true;
                        break;
                    }
                }
                if (isGranted) {
                    openGalleryPicker();
                } else {
                    showPermissionRationaleDialog();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(3), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    for (Uri uri : uris) {
                        processSelectedUri(uri);
                    }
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
        threadAdapter.setViewMode(ComplaintThreadAdapter.ViewMode.ADMIN_VIEW);
        threadAdapter.setOnAttachmentClickListener(this::showFullscreenImage);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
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

        binding.btnAdminAttachImage.setOnClickListener(v -> checkPermissionAndOpenGallery());
        binding.btnAdminRemoveAttachment.setOnClickListener(v -> clearSelectedAttachment());

        binding.btnAdminUpdateStatus.setOnClickListener(v -> showUpdateStatusDialog());
        binding.btnAdminSendReply.setOnClickListener(v -> sendAdminReply());

        loadDetails();
    }

    private void checkPermissionAndOpenGallery() {
        if (complaint != null) {
            String s = complaint.getStatus();
            if ("RESOLVED".equalsIgnoreCase(s) || "CLOSED".equalsIgnoreCase(s)) {
                Toast.makeText(this, "This complaint is " + s.toLowerCase(Locale.US) + ". Attachments are disabled.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (selectedAttachments.size() >= 3) {
            binding.tvAdminAttachmentLimitError.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvAdminAttachmentLimitError.setVisibility(View.GONE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            boolean hasFull = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
            boolean hasPartial = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED;
            if (hasFull || hasPartial) {
                openGalleryPicker();
            } else {
                photoPermissionLauncher.launch(new String[]{
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                });
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED) {
                openGalleryPicker();
            } else {
                photoPermissionLauncher.launch(new String[]{
                        Manifest.permission.READ_MEDIA_IMAGES
                });
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                openGalleryPicker();
            } else {
                photoPermissionLauncher.launch(new String[]{
                        Manifest.permission.READ_EXTERNAL_STORAGE
                });
            }
        }
    }

    private void openGalleryPicker() {
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
            pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        } else {
            getContentLauncher.launch("image/*");
        }
    }

    private void showPermissionRationaleDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Photos Permission Required")
                .setMessage("Quizora needs access to your photos to attach screenshots to the complaint thread.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    try {
                        Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(this, "Please enable photos permission in App Settings.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void populateHeader(ComplaintModel item) {
        String studentName = item.getStudentFullName();
        if (studentName.isEmpty()) studentName = "Student #" + item.getId();
        binding.tvAdminDetailStudentName.setText(studentName);

        String email = item.getStudentEmail();
        String className = item.getClassName();
        binding.tvAdminDetailStudentMeta.setText((email.isEmpty() ? "No Email" : email) + " • " + (className.isEmpty() ? "No Class" : className));

        binding.tvAdminDetailCode.setText(item.getComplaintCode());
        binding.toolbarAdminComplaintDetails.setSubtitle("Ticket: " + item.getComplaintCode() + " • " + ComplaintThreadAdapter.getCategoryLabel(item.getCategory()));

        String status = item.getStatus();
        if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.setText("RESOLVED");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(false);
            binding.btnAdminSendReply.setEnabled(false);
            binding.btnAdminAttachImage.setEnabled(false);
            clearSelectedAttachment();
            binding.etAdminReplyMessage.setHint("Complaint is resolved (read-only)");
        } else if ("CLOSED".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.setText("CLOSED");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(false);
            binding.btnAdminSendReply.setEnabled(false);
            binding.btnAdminAttachImage.setEnabled(false);
            clearSelectedAttachment();
            binding.etAdminReplyMessage.setHint("Complaint is closed (read-only)");
        } else {
            binding.tvAdminDetailStatus.setText("OPEN");
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
            binding.etAdminReplyMessage.setEnabled(true);
            binding.btnAdminSendReply.setEnabled(true);
            binding.btnAdminAttachImage.setEnabled(true);
            binding.etAdminReplyMessage.setHint("Type official reply to student...");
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
                            threadAdapter.setComplaint(c);
                            threadAdapter.setStudentFirstName(c.getStudentFirstName());
                        }
                    }

                    if (data.containsKey("messages")) {
                        Type listType = new TypeToken<List<ComplaintMessageModel>>() {}.getType();
                        List<ComplaintMessageModel> msgList = gson.fromJson(gson.toJson(data.get("messages")), listType);
                        if (msgList != null) {
                            threadAdapter.setMessages(msgList);
                            if (threadAdapter.getItemCount() > 0) {
                                binding.rvAdminComplaintMessages.scrollToPosition(threadAdapter.getItemCount() - 1);
                            }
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
        if (selectedAttachments.size() >= 3) {
            binding.tvAdminAttachmentLimitError.setVisibility(View.VISIBLE);
            return;
        }

        com.quizora.app.utils.ImageUploadHelper.prepareImageForUpload(this, uri, new com.quizora.app.utils.ImageUploadHelper.PrepareCallback() {
            @Override
            public void onSuccess(@androidx.annotation.NonNull com.quizora.app.utils.ImageUploadHelper.PreparedImage preparedImage) {
                if (selectedAttachments.size() >= 3) {
                    binding.tvAdminAttachmentLimitError.setVisibility(View.VISIBLE);
                    return;
                }
                selectedAttachments.add(new RaiseComplaintActivity.AttachedImageItem(
                        uri,
                        preparedImage.getBytes(),
                        preparedImage.getFileName(),
                        preparedImage.getMimeType(),
                        preparedImage.getFileSize(),
                        preparedImage.getThumbnail()
                ));
                binding.tvAdminAttachmentLimitError.setVisibility(View.GONE);
                renderAttachmentThumbnails();
            }

            @Override
            public void onError(@androidx.annotation.NonNull String errorMessage) {
                Toast.makeText(AdminComplaintDetailsActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderAttachmentThumbnails() {
        binding.containerAdminAttachmentThumbnails.removeAllViews();
        if (selectedAttachments.isEmpty()) {
            binding.scrollAdminAttachments.setVisibility(View.GONE);
            binding.layoutAdminAttachmentPreview.setVisibility(View.GONE);
            binding.tvAdminAttachmentLimitError.setVisibility(View.GONE);
            return;
        }

        binding.scrollAdminAttachments.setVisibility(View.VISIBLE);
        binding.layoutAdminAttachmentPreview.setVisibility(View.GONE);

        for (int i = 0; i < selectedAttachments.size(); i++) {
            final int index = i;
            RaiseComplaintActivity.AttachedImageItem item = selectedAttachments.get(i);
            View thumbView = LayoutInflater.from(this).inflate(R.layout.item_attachment_thumbnail, binding.containerAdminAttachmentThumbnails, false);
            android.widget.ImageView iv = thumbView.findViewById(R.id.ivThumbImage);
            android.widget.TextView tvName = thumbView.findViewById(R.id.tvThumbName);
            android.widget.TextView tvSize = thumbView.findViewById(R.id.tvThumbSize);
            android.widget.ImageButton btnRemove = thumbView.findViewById(R.id.btnRemoveThumb);

            if (item.thumbnail != null) {
                iv.setImageBitmap(item.thumbnail);
            } else if (item.bytes != null && item.bytes.length > 0) {
                android.graphics.Bitmap bm = com.quizora.app.utils.ImageUploadHelper.generateThumbnail(item.bytes);
                if (bm != null) {
                    iv.setImageBitmap(bm);
                } else {
                    iv.setImageResource(R.drawable.ic_image_placeholder);
                }
            } else {
                iv.setImageResource(R.drawable.ic_image_placeholder);
            }
            tvName.setText(item.fileName != null ? item.fileName : ("image_" + (index + 1) + ".jpg"));
            long sizeKb = item.fileSize / 1024;
            tvSize.setText(sizeKb > 1024 ? String.format(java.util.Locale.US, "%.1f MB", sizeKb / 1024.0) : (sizeKb + " KB"));

            btnRemove.setOnClickListener(v -> {
                if (!isSendingReply) {
                    selectedAttachments.remove(index);
                    binding.tvAdminAttachmentLimitError.setVisibility(View.GONE);
                    renderAttachmentThumbnails();
                }
            });

            binding.containerAdminAttachmentThumbnails.addView(thumbView);
        }
    }

    private void clearSelectedAttachment() {
        selectedAttachments.clear();
        binding.tvAdminAttachmentLimitError.setVisibility(View.GONE);
        renderAttachmentThumbnails();
    }

    private void sendAdminReply() {
        if (isSendingReply) return;

        if (complaint != null) {
            String s = complaint.getStatus();
            if ("RESOLVED".equalsIgnoreCase(s) || "CLOSED".equalsIgnoreCase(s)) {
                Toast.makeText(this, "This complaint is " + s.toLowerCase(Locale.US) + ". Replies and attachments are disabled.", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        String msg = binding.etAdminReplyMessage.getText() != null ? binding.etAdminReplyMessage.getText().toString().trim() : "";
        if (msg.isEmpty() && selectedAttachments.isEmpty()) {
            return;
        }
        if (msg.isEmpty()) {
            msg = "Attached " + (selectedAttachments.size() > 1 ? selectedAttachments.size() + " images" : "image");
        }

        final String finalMsg = msg;
        setReplySendingState(true);

        if (!selectedAttachments.isEmpty()) {
            uploadAttachmentsAndReply(finalMsg, 0, new ArrayList<>());
        } else {
            postAdminReplyMessage(finalMsg, new ArrayList<>());
        }
    }

    private void setReplySendingState(boolean sending) {
        isSendingReply = sending;
        binding.btnAdminSendReply.setEnabled(!sending);
        binding.btnAdminAttachImage.setEnabled(!sending);
        binding.etAdminReplyMessage.setEnabled(!sending);
        binding.pbAdminDetailsLoading.setVisibility(sending ? View.VISIBLE : View.GONE);
    }

    private void uploadAttachmentsAndReply(String message, int index, List<String> uploadedUrls) {
        if (index >= selectedAttachments.size()) {
            postAdminReplyMessage(message, uploadedUrls);
            return;
        }

        RaiseComplaintActivity.AttachedImageItem item = selectedAttachments.get(index);
        supportRepository.uploadComplaintImage(complaintId, item.bytes, item.fileName, item.mimeType, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String msg) {
                String attachmentUrl = data != null && data.containsKey("attachment_url") ? String.valueOf(data.get("attachment_url")) : null;
                if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
                    uploadedUrls.add(attachmentUrl.trim());
                }
                uploadAttachmentsAndReply(message, index + 1, uploadedUrls);
            }

            @Override
            public void onError(String errorCode, String msg) {
                setReplySendingState(false);
                Toast.makeText(AdminComplaintDetailsActivity.this, "Failed to upload image " + (index + 1) + ": " + msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void postAdminReplyMessage(String message, List<String> attachmentUrls) {
        supportRepository.adminReplyToComplaint(complaintId, message, attachmentUrls, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setReplySendingState(false);
                binding.etAdminReplyMessage.setText("");
                clearSelectedAttachment();
                Toast.makeText(AdminComplaintDetailsActivity.this, "Reply dispatched to student", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                setReplySendingState(false);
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
