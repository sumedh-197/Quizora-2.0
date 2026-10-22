package com.quizora.app.activities;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityRaiseComplaintBinding;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;
import com.quizora.app.utils.ImageUploadHelper;

import java.util.HashMap;
import java.util.Map;

public class RaiseComplaintActivity extends AppCompatActivity {

    private ActivityRaiseComplaintBinding binding;
    private SupportRepository supportRepository;
    private String relatedArticleKey = null;

    private Uri selectedImageUri = null;
    private byte[] selectedImageBytes = null;
    private String selectedImageFileName = null;
    private String selectedImageMime = "image/jpeg";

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

        if (getIntent().hasExtra("article_key")) {
            relatedArticleKey = getIntent().getStringExtra("article_key");
        }

        setupCategoryDropdown();

        binding.btnAttachScreenshot.setOnClickListener(v -> {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            } else {
                getContentLauncher.launch("image/*");
            }
        });

        binding.btnRemoveAttachment.setOnClickListener(v -> clearSelectedAttachment());

        binding.btnSubmitComplaint.setOnClickListener(v -> submitComplaint());
    }

    private void setupCategoryDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categoryLabels);
        binding.actvComplaintCategory.setAdapter(adapter);
    }

    private void processSelectedUri(Uri uri) {
        selectedImageUri = uri;
        binding.ivAttachmentPreview.setImageURI(uri);
        binding.tvAttachmentName.setText("Preparing attachment...");
        binding.layoutAttachmentPreview.setVisibility(View.VISIBLE);

        ImageUploadHelper.prepareImageForUpload(this, uri, new ImageUploadHelper.PrepareCallback() {
            @Override
            public void onSuccess(ImageUploadHelper.PreparedImage preparedImage) {
                selectedImageBytes = preparedImage.getBytes();
                selectedImageFileName = preparedImage.getFileName();
                selectedImageMime = preparedImage.getMimeType();

                long sizeKb = preparedImage.getFileSize() / 1024;
                binding.tvAttachmentName.setText(selectedImageFileName + " (" + (sizeKb > 1024 ? String.format("%.1f MB", sizeKb / 1024.0) : sizeKb + " KB") + ")");
            }

            @Override
            public void onError(String errorMessage) {
                Toast.makeText(RaiseComplaintActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                clearSelectedAttachment();
            }
        });
    }

    private void clearSelectedAttachment() {
        selectedImageUri = null;
        selectedImageBytes = null;
        selectedImageFileName = null;
        binding.ivAttachmentPreview.setImageDrawable(null);
        binding.layoutAttachmentPreview.setVisibility(View.GONE);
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

        if (selectedImageBytes != null) {
            // Upload attachment first
            supportRepository.uploadComplaintImage(selectedImageBytes, selectedImageFileName, selectedImageMime, new SupportRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String message) {
                    String attachmentUrl = data != null && data.containsKey("attachment_url") ? String.valueOf(data.get("attachment_url")) : null;
                    if (attachmentUrl != null && !attachmentUrl.trim().isEmpty()) {
                        req.put("attachment_url", attachmentUrl);
                    }
                    createTicket(req);
                }

                @Override
                public void onError(String errorCode, String message) {
                    binding.pbSubmitComplaint.setVisibility(View.GONE);
                    binding.btnSubmitComplaint.setEnabled(true);
                    binding.btnAttachScreenshot.setEnabled(true);
                    Toast.makeText(RaiseComplaintActivity.this, "Attachment upload failed: " + message + ". You can retry or remove the attachment.", Toast.LENGTH_LONG).show();
                }
            });
        } else {
            createTicket(req);
        }
    }

    private void createTicket(Map<String, Object> req) {
        supportRepository.createComplaint(req, new SupportRepository.ApiCallback<ComplaintModel>() {
            @Override
            public void onSuccess(ComplaintModel data, String message) {
                binding.pbSubmitComplaint.setVisibility(View.GONE);
                binding.btnSubmitComplaint.setEnabled(true);
                binding.btnAttachScreenshot.setEnabled(true);

                String code = data != null ? data.getComplaintCode() : "CMP";
                new MaterialAlertDialogBuilder(RaiseComplaintActivity.this)
                        .setTitle("Complaint Registered")
                        .setMessage("Your complaint ticket (" + code + ") has been submitted to the administration. You can track progress under 'My Complaints'.")
                        .setPositiveButton("Done", (dialog, which) -> {
                            dialog.dismiss();
                            finish();
                        })
                        .setCancelable(false)
                        .show();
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
