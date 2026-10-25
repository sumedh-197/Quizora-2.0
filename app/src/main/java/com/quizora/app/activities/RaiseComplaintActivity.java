package com.quizora.app.activities;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityRaiseComplaintBinding;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;
import com.quizora.app.utils.ImageUploadHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RaiseComplaintActivity extends AppCompatActivity {

    public static class AttachedImageItem {
        public final Uri uri;
        public final byte[] bytes;
        public final String fileName;
        public final String mimeType;
        public final long fileSize;
        public final android.graphics.Bitmap thumbnail;

        public AttachedImageItem(Uri uri, byte[] bytes, String fileName, String mimeType, long fileSize) {
            this(uri, bytes, fileName, mimeType, fileSize, null);
        }

        public AttachedImageItem(Uri uri, byte[] bytes, String fileName, String mimeType, long fileSize, android.graphics.Bitmap thumbnail) {
            this.uri = uri;
            this.bytes = bytes;
            this.fileName = fileName;
            this.mimeType = mimeType;
            this.fileSize = fileSize;
            this.thumbnail = thumbnail;
        }
    }

    private ActivityRaiseComplaintBinding binding;
    private SupportRepository supportRepository;
    private String relatedArticleKey = null;

    private final List<AttachedImageItem> selectedAttachments = new ArrayList<>();

    private final String[] categoryLabels = {
            "Login & OTP",
            "Assessments & Exams",
            "Results & Rankings",
            "Account & Profile",
            "App & Technical Issues",
            "Other"
    };

    private final String[] categoryCodes = {
            "LOGIN_OTP",
            "ASSESSMENT",
            "RESULTS",
            "ACCOUNT_PROFILE",
            "TECHNICAL",
            "OTHER"
    };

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
        binding = ActivityRaiseComplaintBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarRaiseComplaint.setNavigationOnClickListener(v -> finish());

        setupCategoryDropdown();

        if (getIntent().hasExtra("article_key")) {
            relatedArticleKey = getIntent().getStringExtra("article_key");
        } else if (getIntent().hasExtra("related_article_key")) {
            relatedArticleKey = getIntent().getStringExtra("related_article_key");
        }

        String prefillTitle = getIntent().getStringExtra("prefill_title");
        if (prefillTitle == null) prefillTitle = getIntent().getStringExtra("title");
        if (prefillTitle != null && !prefillTitle.trim().isEmpty()) {
            binding.etComplaintTitle.setText(prefillTitle);
        }

        String prefillDesc = getIntent().getStringExtra("prefill_description");
        if (prefillDesc == null) prefillDesc = getIntent().getStringExtra("description");
        if (prefillDesc != null && !prefillDesc.trim().isEmpty()) {
            binding.etComplaintDescription.setText(prefillDesc);
        }

        String prefillCat = getIntent().getStringExtra("prefill_category");
        if (prefillCat == null) prefillCat = getIntent().getStringExtra("category");
        if (prefillCat != null && !prefillCat.trim().isEmpty()) {
            for (int i = 0; i < categoryCodes.length; i++) {
                if (categoryCodes[i].equalsIgnoreCase(prefillCat) || categoryLabels[i].equalsIgnoreCase(prefillCat)) {
                    binding.actvComplaintCategory.setText(categoryLabels[i], false);
                    break;
                }
            }
        }

        binding.btnAttachScreenshot.setOnClickListener(v -> {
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

        binding.btnRemoveAttachment.setOnClickListener(v -> clearAllAttachments());

        binding.btnSubmitComplaint.setOnClickListener(v -> submitComplaint());
    }

    private void setupCategoryDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categoryLabels);
        binding.actvComplaintCategory.setAdapter(adapter);
    }

    private void processSelectedUri(Uri uri) {
        if (selectedAttachments.size() >= 3) {
            binding.tvAttachmentLimitError.setVisibility(View.VISIBLE);
            return;
        }

        ImageUploadHelper.prepareImageForUpload(this, uri, new ImageUploadHelper.PrepareCallback() {
            @Override
            public void onSuccess(ImageUploadHelper.PreparedImage preparedImage) {
                if (selectedAttachments.size() >= 3) {
                    binding.tvAttachmentLimitError.setVisibility(View.VISIBLE);
                    return;
                }
                selectedAttachments.add(new AttachedImageItem(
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
            public void onError(String errorMessage) {
                Toast.makeText(RaiseComplaintActivity.this, errorMessage, Toast.LENGTH_LONG).show();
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
            AttachedImageItem item = selectedAttachments.get(i);
            View thumbView = LayoutInflater.from(this).inflate(R.layout.item_attachment_thumbnail, binding.containerAttachmentThumbnails, false);
            ImageView iv = thumbView.findViewById(R.id.ivThumbImage);
            TextView tvName = thumbView.findViewById(R.id.tvThumbName);
            TextView tvSize = thumbView.findViewById(R.id.tvThumbSize);
            ImageButton btnRemove = thumbView.findViewById(R.id.btnRemoveThumb);

            if (item.thumbnail != null) {
                iv.setImageBitmap(item.thumbnail);
            } else if (item.bytes != null && item.bytes.length > 0) {
                android.graphics.Bitmap bm = ImageUploadHelper.generateThumbnail(item.bytes);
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
            tvSize.setText(sizeKb > 1024 ? String.format(Locale.US, "%.1f MB", sizeKb / 1024.0) : (sizeKb + " KB"));

            btnRemove.setOnClickListener(v -> {
                selectedAttachments.remove(index);
                binding.tvAttachmentLimitError.setVisibility(View.GONE);
                renderAttachmentThumbnails();
            });

            binding.containerAttachmentThumbnails.addView(thumbView);
        }
    }

    private void clearAllAttachments() {
        selectedAttachments.clear();
        binding.tvAttachmentLimitError.setVisibility(View.GONE);
        renderAttachmentThumbnails();
    }

    private void submitComplaint() {
        String title = binding.etComplaintTitle.getText() != null ? binding.etComplaintTitle.getText().toString().trim() : "";
        String desc = binding.etComplaintDescription.getText() != null ? binding.etComplaintDescription.getText().toString().trim() : "";

        if (title.length() < 4) {
            binding.etComplaintTitle.setError("Title must be at least 4 characters");
            binding.etComplaintTitle.requestFocus();
            return;
        }

        if (desc.length() < 10) {
            binding.etComplaintDescription.setError("Please explain the problem in at least 10 characters");
            binding.etComplaintDescription.requestFocus();
            return;
        }

        String selectedText = binding.actvComplaintCategory.getText().toString();
        String selectedCode = "OTHER";
        for (int i = 0; i < categoryLabels.length; i++) {
            if (categoryLabels[i].equalsIgnoreCase(selectedText)) {
                selectedCode = categoryCodes[i];
                break;
            }
        }

        binding.btnSubmitComplaint.setEnabled(false);
        binding.btnAttachScreenshot.setEnabled(false);
        binding.pbSubmitComplaint.setVisibility(View.VISIBLE);

        Map<String, Object> req = new HashMap<>();
        req.put("category", selectedCode);
        req.put("title", title);
        req.put("description", desc);
        if (relatedArticleKey != null) {
            req.put("related_article_key", relatedArticleKey);
        }

        if (!selectedAttachments.isEmpty()) {
            uploadAttachmentsAndSubmit(req, 0, new ArrayList<>());
        } else {
            createTicket(req);
        }
    }

    private void uploadAttachmentsAndSubmit(Map<String, Object> req, int index, List<String> uploadedUrls) {
        if (index >= selectedAttachments.size()) {
            if (!uploadedUrls.isEmpty()) {
                req.put("attachment_urls", uploadedUrls);
                req.put("attachment_url", uploadedUrls.get(0));
            }
            createTicket(req);
            return;
        }

        AttachedImageItem item = selectedAttachments.get(index);
        supportRepository.uploadComplaintImage(item.bytes, item.fileName, item.mimeType, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                String attachmentUrl = data != null && data.containsKey("attachment_url") ? String.valueOf(data.get("attachment_url")) : null;
                if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
                    uploadedUrls.add(attachmentUrl.trim());
                }
                uploadAttachmentsAndSubmit(req, index + 1, uploadedUrls);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbSubmitComplaint.setVisibility(View.GONE);
                binding.btnSubmitComplaint.setEnabled(true);
                binding.btnAttachScreenshot.setEnabled(true);
                Toast.makeText(RaiseComplaintActivity.this, "Attachment upload failed: " + message + ". You can retry or remove attachments.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void createTicket(Map<String, Object> req) {
        supportRepository.createComplaint(req, new SupportRepository.ApiCallback<ComplaintModel>() {
            @Override
            public void onSuccess(ComplaintModel data, String message) {
                binding.pbSubmitComplaint.setVisibility(View.GONE);
                binding.btnSubmitComplaint.setEnabled(true);
                binding.btnAttachScreenshot.setEnabled(true);

                String code = data != null ? data.getComplaintCode() : "CMP";
                Toast.makeText(RaiseComplaintActivity.this, "Complaint registered: " + code, Toast.LENGTH_SHORT).show();

                android.content.Intent intent = new android.content.Intent(RaiseComplaintActivity.this, StudentComplaintDetailsActivity.class);
                if (data != null) {
                    intent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT, data);
                    intent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT_ID, data.getId());
                }
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbSubmitComplaint.setVisibility(View.GONE);
                binding.btnSubmitComplaint.setEnabled(true);
                binding.btnAttachScreenshot.setEnabled(true);
                Toast.makeText(RaiseComplaintActivity.this, "Submission failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
