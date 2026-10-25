package com.quizora.app.activities;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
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

    private final List<RaiseComplaintActivity.AttachedImageItem> selectedAttachments = new ArrayList<>();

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

        binding.layoutSummaryHeader.setOnClickListener(v -> toggleSummaryExpanded());
        binding.ivToggleDetails.setOnClickListener(v -> toggleSummaryExpanded());

        binding.btnAttachImage.setOnClickListener(v -> {
            if (selectedAttachments.size() >= 3) {
                binding.tvAttachmentLimitError.setVisibility(View.VISIBLE);
                return;
            }
            binding.tvAttachmentLimitError.setVisibility(View.GONE);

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

    private boolean isSummaryExpanded = false;

    private void toggleSummaryExpanded() {
        isSummaryExpanded = !isSummaryExpanded;
        binding.layoutCollapsibleDetails.setVisibility(isSummaryExpanded ? View.VISIBLE : View.GONE);
        binding.ivToggleDetails.setRotation(isSummaryExpanded ? 270 : 90);
    }

    private void processSelectedUri(Uri uri) {
        if (selectedAttachments.size() >= 3) {
            binding.tvAttachmentLimitError.setVisibility(View.VISIBLE);
            return;
        }

        com.quizora.app.utils.ImageUploadHelper.prepareImageForUpload(this, uri, new com.quizora.app.utils.ImageUploadHelper.PrepareCallback() {
            @Override
            public void onSuccess(@androidx.annotation.NonNull com.quizora.app.utils.ImageUploadHelper.PreparedImage preparedImage) {
                if (selectedAttachments.size() >= 3) {
                    binding.tvAttachmentLimitError.setVisibility(View.VISIBLE);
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
                renderAttachmentThumbnails();
            }

            @Override
            public void onError(@androidx.annotation.NonNull String errorMessage) {
                Toast.makeText(StudentComplaintDetailsActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderAttachmentThumbnails() {
        binding.containerAttachmentThumbnails.removeAllViews();
        if (selectedAttachments.isEmpty()) {
            binding.scrollAttachments.setVisibility(View.GONE);
            binding.layoutAttachmentPreview.setVisibility(View.GONE);
            binding.tvAttachmentLimitError.setVisibility(View.GONE);
            return;
        }

        binding.scrollAttachments.setVisibility(View.VISIBLE);

        for (int i = 0; i < selectedAttachments.size(); i++) {
            final int index = i;
            RaiseComplaintActivity.AttachedImageItem item = selectedAttachments.get(i);
            View thumbView = LayoutInflater.from(this).inflate(R.layout.item_attachment_thumbnail, binding.containerAttachmentThumbnails, false);
            ImageView iv = thumbView.findViewById(R.id.ivThumbImage);
            TextView tvName = thumbView.findViewById(R.id.tvThumbName);
            TextView tvSize = thumbView.findViewById(R.id.tvThumbSize);
            ImageButton btnRemove = thumbView.findViewById(R.id.btnRemoveThumb);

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
                selectedAttachments.remove(index);
                binding.tvAttachmentLimitError.setVisibility(View.GONE);
                renderAttachmentThumbnails();
            });

            binding.containerAttachmentThumbnails.addView(thumbView);
        }
    }

    private void clearSelectedAttachment() {
        selectedAttachments.clear();
        binding.tvAttachmentLimitError.setVisibility(View.GONE);
        renderAttachmentThumbnails();
    }

    private void populateHeader(ComplaintModel item) {
        String code = item.getComplaintCode();
        binding.toolbarComplaintDetails.setTitle(code != null && !code.isEmpty() ? code : "Support Ticket");
        binding.toolbarComplaintDetails.setSubtitle("Category: " + item.getCategory().replace('_', ' '));

        binding.tvDetailCode.setText(item.getComplaintCode());
        binding.tvDetailTitle.setText(item.getTitle());
        binding.tvDetailCategory.setText("Category: " + item.getCategory().replace('_', ' ') + " • " + item.getCreatedAt());
        binding.tvDetailDescription.setText(item.getDescription());

        String status = item.getStatus();
        if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.setText("RESOLVED");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.GONE);
            binding.layoutAttachmentPreview.setVisibility(View.GONE);
            binding.scrollAttachments.setVisibility(View.GONE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setText("This complaint is resolved and is read-only. Further replies are disabled.");
        } else if ("CLOSED".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.setText("CLOSED");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.GONE);
            binding.layoutAttachmentPreview.setVisibility(View.GONE);
            binding.scrollAttachments.setVisibility(View.GONE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setText("This complaint is closed and is read-only. Further replies are disabled.");
        } else {
            binding.tvDetailStatus.setText("OPEN");
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
            binding.layoutReplyBar.setVisibility(View.VISIBLE);
            binding.tvComplaintReadOnlyNotice.setVisibility(View.GONE);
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

    private boolean isSendingReply = false;

    private void sendReply() {
        if (isSendingReply) return;

        String msg = binding.etReplyMessage.getText() != null ? binding.etReplyMessage.getText().toString().trim() : "";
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
            postReplyMessage(finalMsg, new ArrayList<>());
        }
    }

    private void setReplySendingState(boolean sending) {
        isSendingReply = sending;
        binding.btnSendReply.setEnabled(!sending);
        binding.btnAttachImage.setEnabled(!sending);
        binding.etReplyMessage.setEnabled(!sending);
        binding.pbDetailsLoading.setVisibility(sending ? View.VISIBLE : View.GONE);
    }

    private void uploadAttachmentsAndReply(String message, int index, List<String> uploadedUrls) {
        if (index >= selectedAttachments.size()) {
            postReplyMessage(message, uploadedUrls);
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
                Toast.makeText(StudentComplaintDetailsActivity.this, "Failed to upload image " + (index + 1) + ": " + msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void postReplyMessage(String message, List<String> attachmentUrls) {
        supportRepository.replyToComplaint(complaintId, message, attachmentUrls, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setReplySendingState(false);
                binding.etReplyMessage.setText("");
                clearSelectedAttachment();
                Toast.makeText(StudentComplaintDetailsActivity.this, "Reply posted", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                setReplySendingState(false);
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
