package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityChangeMobileBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.session.SessionManager;

import java.util.Map;

public class ChangeMobileActivity extends AppCompatActivity {

    private ActivityChangeMobileBinding binding;
    private StudentRepository studentRepository;
    private SessionManager sessionManager;
    private String currentMobile;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangeMobileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        studentRepository = new StudentRepository(this);
        sessionManager = SessionManager.getInstance(this);

        binding.toolbarChangeMobile.setNavigationOnClickListener(v -> finish());

        currentMobile = sessionManager.getUserMobile();
        binding.tvCurrentMobileDisplay.setText(currentMobile != null && !currentMobile.isEmpty() ? currentMobile : "Not provided");

        studentRepository.getProfile(new StudentRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                if (user != null && user.getMobileNumber() != null) {
                    currentMobile = user.getMobileNumber();
                    binding.tvCurrentMobileDisplay.setText(currentMobile);
                }
            }

            @Override
            public void onError(String errorCode, String message) {}
        });

        binding.btnSubmitMobileRequest.setOnClickListener(v -> handleSubmit());
        binding.btnViewMobileExistingRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentRequestsActivity.class));
        });
    }

    private void handleSubmit() {
        if (isSubmitting) return;

        String newMobile = binding.etNewMobile.getText() != null ? binding.etNewMobile.getText().toString().trim() : "";
        String reason = binding.etMobileReason.getText() != null ? binding.etMobileReason.getText().toString().trim() : "";

        if (newMobile.isEmpty() || newMobile.length() < 7) {
            binding.tilNewMobile.setError("Please enter a valid mobile number (min. 7 digits)");
            return;
        }
        binding.tilNewMobile.setError(null);

        if (currentMobile != null && newMobile.equals(currentMobile.trim())) {
            binding.tilNewMobile.setError("New mobile number must be different from current mobile number");
            return;
        }

        if (reason.length() < 5) {
            binding.tilMobileReason.setError("Please provide a reason with at least 5 characters");
            return;
        }
        binding.tilMobileReason.setError(null);

        isSubmitting = true;
        setLoading(true);
        binding.tvMobileError.setVisibility(View.GONE);

        studentRepository.submitProfileRequest(newMobile, null, reason, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                isSubmitting = false;
                setLoading(false);

                new MaterialAlertDialogBuilder(ChangeMobileActivity.this)
                        .setTitle("Mobile Update Request Submitted")
                        .setMessage("Your mobile number change request has been submitted for administrator review. Your profile will update upon approval.")
                        .setPositiveButton("View My Requests", (dialog, which) -> {
                            startActivity(new Intent(ChangeMobileActivity.this, StudentRequestsActivity.class));
                            finish();
                        })
                        .setNegativeButton("Close", (dialog, which) -> finish())
                        .setCancelable(false)
                        .show();
            }

            @Override
            public void onError(String errorCode, String message) {
                isSubmitting = false;
                setLoading(false);

                if ("PENDING_REQUEST_EXISTS".equals(errorCode)) {
                    new MaterialAlertDialogBuilder(ChangeMobileActivity.this)
                            .setTitle("Pending Request Exists")
                            .setMessage("You already have an active profile change request awaiting administrator review. Please wait for the current request to be processed.")
                            .setPositiveButton("View My Requests", (dialog, which) -> {
                                startActivity(new Intent(ChangeMobileActivity.this, StudentRequestsActivity.class));
                                finish();
                            })
                            .setNegativeButton("OK", null)
                            .show();
                    return;
                }

                binding.tvMobileError.setText(message != null ? message : "Failed to submit mobile update request.");
                binding.tvMobileError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbMobileLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitMobileRequest.setEnabled(!loading);
        binding.etNewMobile.setEnabled(!loading);
        binding.etMobileReason.setEnabled(!loading);
    }
}
