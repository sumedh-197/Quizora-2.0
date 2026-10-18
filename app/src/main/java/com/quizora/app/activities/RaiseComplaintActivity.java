package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityRaiseComplaintBinding;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.util.HashMap;
import java.util.Map;

public class RaiseComplaintActivity extends AppCompatActivity {

    private ActivityRaiseComplaintBinding binding;
    private SupportRepository supportRepository;
    private String relatedArticleKey = null;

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

        binding.btnSubmitComplaint.setOnClickListener(v -> submitComplaint());
    }

    private void setupCategoryDropdown() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categoryLabels);
        binding.actvComplaintCategory.setAdapter(adapter);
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
        binding.pbSubmitComplaint.setVisibility(View.VISIBLE);

        Map<String, Object> req = new HashMap<>();
        req.put("category", selectedCode);
        req.put("title", title);
        req.put("description", desc);
        if (relatedArticleKey != null) {
            req.put("related_article_key", relatedArticleKey);
        }

        supportRepository.createComplaint(req, new SupportRepository.ApiCallback<ComplaintModel>() {
            @Override
            public void onSuccess(ComplaintModel data, String message) {
                binding.pbSubmitComplaint.setVisibility(View.GONE);
                binding.btnSubmitComplaint.setEnabled(true);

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
                Toast.makeText(RaiseComplaintActivity.this, "Submission failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
