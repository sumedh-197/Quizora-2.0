package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityStudentChangePasswordBinding;
import com.quizora.app.repository.AuthRepository;

import java.util.Map;

public class StudentChangePasswordActivity extends AppCompatActivity {

    private ActivityStudentChangePasswordBinding binding;
    private AuthRepository authRepository;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);

        binding.toolbarChangePassword.setNavigationOnClickListener(v -> finish());

        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding != null) {
                    binding.tvChangePasswordError.setVisibility(View.GONE);
                    binding.tilCurrentPassword.setError(null);
                    binding.tilNewPassword.setError(null);
                    binding.tilConfirmNewPassword.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        binding.etCurrentPassword.addTextChangedListener(clearErrorWatcher);
        binding.etNewPassword.addTextChangedListener(clearErrorWatcher);
        binding.etConfirmNewPassword.addTextChangedListener(clearErrorWatcher);

        // Forgot Password link
        binding.tvLinkForgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(StudentChangePasswordActivity.this, StudentForgotPasswordActivity.class));
        });

        // Submit action
        binding.btnUpdatePassword.setOnClickListener(v -> handleUpdatePassword());
    }

    private void handleUpdatePassword() {
        if (isSubmitting) return;

        String currentPass = binding.etCurrentPassword.getText() != null
                ? binding.etCurrentPassword.getText().toString() : "";
        String newPass = binding.etNewPassword.getText() != null
                ? binding.etNewPassword.getText().toString() : "";
        String confirmPass = binding.etConfirmNewPassword.getText() != null
                ? binding.etConfirmNewPassword.getText().toString() : "";

        // Client-side validations
        if (currentPass.trim().isEmpty()) {
            binding.tilCurrentPassword.setError("Please enter your current password");
            binding.etCurrentPassword.requestFocus();
            return;
        }

        if (newPass.length() < 6) {
            binding.tilNewPassword.setError("New password must be at least 6 characters");
            binding.etNewPassword.requestFocus();
            return;
        }

        if (newPass.equals(currentPass)) {
            binding.tilNewPassword.setError("New password cannot be identical to your current password");
            binding.etNewPassword.requestFocus();
            return;
        }

        if (!newPass.equals(confirmPass)) {
            binding.tilConfirmNewPassword.setError("New passwords do not match");
            binding.etConfirmNewPassword.requestFocus();
            return;
        }

        setLoading(true);

        authRepository.changePassword(currentPass, newPass, confirmPass, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;
                showSuccessModal();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;

                String displayError;
                if ("INVALID_CURRENT_PASSWORD".equalsIgnoreCase(errorCode)) {
                    displayError = "Current password is incorrect. Please try again.";
                    binding.tilCurrentPassword.setError("Incorrect current password");
                    binding.etCurrentPassword.requestFocus();
                } else if ("PASSWORD_REUSED".equalsIgnoreCase(errorCode)) {
                    displayError = "New password cannot be identical to your current password.";
                    binding.tilNewPassword.setError(displayError);
                    binding.etNewPassword.requestFocus();
                } else if ("RATE_LIMITED".equalsIgnoreCase(errorCode)) {
                    displayError = message != null ? message : "Too many attempts. Please try again later.";
                } else {
                    displayError = message != null ? message : "Failed to change password. Please check your network connection.";
                }

                binding.tvChangePasswordError.setText(displayError);
                binding.tvChangePasswordError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showSuccessModal() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_success_action, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvSuccessDialogTitle);
        TextView tvMessage = dialogView.findViewById(R.id.tvSuccessDialogMessage);
        MaterialButton btnAction = dialogView.findViewById(R.id.btnSuccessDialogAction);

        tvTitle.setText("Password Updated Successfully!");
        tvMessage.setText("Your password has been changed. Use your new credentials to log back in.");
        btnAction.setText("Done");

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnAction.setOnClickListener(v -> {
            dialog.dismiss();
            finish();
        });

        dialog.show();
    }

    private void setLoading(boolean loading) {
        isSubmitting = loading;
        binding.btnUpdatePassword.setEnabled(!loading);
        binding.pbChangePasswordLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.etCurrentPassword.setEnabled(!loading);
        binding.etNewPassword.setEnabled(!loading);
        binding.etConfirmNewPassword.setEnabled(!loading);
    }
}
