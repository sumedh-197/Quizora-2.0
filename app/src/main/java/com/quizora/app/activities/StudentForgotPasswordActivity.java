package com.quizora.app.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityStudentForgotPasswordBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

import java.util.Locale;
import java.util.Map;

public class StudentForgotPasswordActivity extends AppCompatActivity {

    private ActivityStudentForgotPasswordBinding binding;
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private boolean isOtpSent = false;
    private boolean isLoading = false;
    private CountDownTimer resendTimer;
    private EditText[] otpBoxes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        sessionManager = SessionManager.getInstance(this);

        binding.toolbarForgotPassword.setNavigationOnClickListener(v -> finish());

        // Prepopulate student's email if available in current session
        UserModel user = sessionManager.getUser();
        if (user != null && user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
            binding.etForgotEmail.setText(user.getEmail().trim());
        }

        setupOtpBoxes();

        // Clear error text watchers
        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding != null) {
                    binding.tvForgotError.setVisibility(View.GONE);
                    binding.tilForgotEmail.setError(null);
                    binding.tilForgotNewPassword.setError(null);
                    binding.tilForgotConfirmPassword.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        binding.etForgotEmail.addTextChangedListener(clearErrorWatcher);
        binding.etForgotNewPassword.addTextChangedListener(clearErrorWatcher);
        binding.etForgotConfirmPassword.addTextChangedListener(clearErrorWatcher);

        // Stage A action: Send Verification Code
        binding.btnSendVerificationCode.setOnClickListener(v -> handleSendResetCode());

        // Stage C action: Reset Password
        binding.btnResetPassword.setOnClickListener(v -> handleResetPassword());

        // Resend OTP action
        binding.tvResendOtpButton.setOnClickListener(v -> handleResendCode());
    }

    private void setupOtpBoxes() {
        otpBoxes = new EditText[]{
                binding.etOtpDigit1,
                binding.etOtpDigit2,
                binding.etOtpDigit3,
                binding.etOtpDigit4,
                binding.etOtpDigit5,
                binding.etOtpDigit6
        };

        for (int i = 0; i < otpBoxes.length; i++) {
            final int index = i;
            final EditText box = otpBoxes[index];

            box.addTextChangedListener(new TextWatcher() {
                private boolean isPasting = false;

                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (isPasting) return;

                    if (s != null && s.length() > 1) {
                        // User pasted multi-digit text
                        isPasting = true;
                        String digits = s.toString().replaceAll("\\D", "");
                        for (int j = 0; j < otpBoxes.length && j < digits.length(); j++) {
                            otpBoxes[j].setText(String.valueOf(digits.charAt(j)));
                        }
                        if (digits.length() >= otpBoxes.length) {
                            otpBoxes[otpBoxes.length - 1].requestFocus();
                        } else {
                            otpBoxes[digits.length()].requestFocus();
                        }
                        isPasting = false;
                        return;
                    }

                    if (binding != null) {
                        binding.tvForgotError.setVisibility(View.GONE);
                    }

                    if (s != null && s.length() == 1 && index < otpBoxes.length - 1) {
                        otpBoxes[index + 1].requestFocus();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });

            box.setOnKeyListener((v, keyCode, event) -> {
                if (event.getAction() == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (box.getText().length() == 0 && index > 0) {
                        otpBoxes[index - 1].setText("");
                        otpBoxes[index - 1].requestFocus();
                        return true;
                    }
                }
                return false;
            });
        }
    }

    private String getEnteredOtp() {
        StringBuilder sb = new StringBuilder();
        for (EditText box : otpBoxes) {
            sb.append(box.getText().toString().trim());
        }
        return sb.toString();
    }

    private void clearOtpBoxes() {
        for (EditText box : otpBoxes) {
            box.setText("");
        }
        if (otpBoxes.length > 0) {
            otpBoxes[0].requestFocus();
        }
    }

    private void handleSendResetCode() {
        if (isLoading) return;

        String email = binding.etForgotEmail.getText() != null
                ? binding.etForgotEmail.getText().toString().trim() : "";

        if (email.isEmpty()) {
            binding.tilForgotEmail.setError("Email address is required");
            binding.etForgotEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilForgotEmail.setError("Please enter a valid email address");
            binding.etForgotEmail.requestFocus();
            return;
        }

        setLoading(true);

        authRepository.forgotPassword(email, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;

                isOtpSent = true;
                binding.layoutStageOtpAndReset.setVisibility(View.VISIBLE);
                binding.tilForgotEmail.setEnabled(false);
                binding.btnSendVerificationCode.setVisibility(View.GONE);

                binding.tvOtpSentNotice.setText("Verification code dispatched to " + email + ". Check your inbox.");
                clearOtpBoxes();

                startResendTimer();
                Toast.makeText(StudentForgotPasswordActivity.this, message != null ? message : "Verification code dispatched.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;

                binding.tvForgotError.setText(message != null ? message : "Failed to send reset code. Please try again.");
                binding.tvForgotError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleResendCode() {
        if (isLoading) return;

        String email = binding.etForgotEmail.getText() != null
                ? binding.etForgotEmail.getText().toString().trim() : "";

        if (email.isEmpty()) {
            binding.tilForgotEmail.setError("Email address is required");
            return;
        }

        setLoading(true);

        authRepository.forgotPassword(email, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;

                startResendTimer();
                clearOtpBoxes();
                Toast.makeText(StudentForgotPasswordActivity.this, "A fresh verification code was sent to your email.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;
                binding.tvForgotError.setText(message != null ? message : "Failed to resend code.");
                binding.tvForgotError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleResetPassword() {
        if (isLoading) return;

        String email = binding.etForgotEmail.getText() != null
                ? binding.etForgotEmail.getText().toString().trim() : "";
        String otp = getEnteredOtp();
        String newPass = binding.etForgotNewPassword.getText() != null
                ? binding.etForgotNewPassword.getText().toString() : "";
        String confirmPass = binding.etForgotConfirmPassword.getText() != null
                ? binding.etForgotConfirmPassword.getText().toString() : "";

        if (otp.length() < 6) {
            binding.tvForgotError.setText("Please enter the complete 6-digit verification code");
            binding.tvForgotError.setVisibility(View.VISIBLE);
            if (otpBoxes.length > 0) {
                otpBoxes[Math.min(otp.length(), otpBoxes.length - 1)].requestFocus();
            }
            return;
        }

        if (newPass.length() < 6) {
            binding.tilForgotNewPassword.setError("New password must be at least 6 characters");
            binding.etForgotNewPassword.requestFocus();
            return;
        }

        if (!newPass.equals(confirmPass)) {
            binding.tilForgotConfirmPassword.setError("Passwords do not match");
            binding.etForgotConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);

        authRepository.resetPassword(email, otp, newPass, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;
                showResetSuccessModal();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                if (isFinishing() || binding == null) return;

                String displayError;
                if ("INVALID_OTP".equalsIgnoreCase(errorCode)) {
                    displayError = message != null ? message : "Invalid verification code.";
                    clearOtpBoxes();
                } else if ("OTP_EXPIRED".equalsIgnoreCase(errorCode)) {
                    displayError = "Verification code has expired. Please tap 'Resend Code'.";
                    clearOtpBoxes();
                } else if ("OTP_MAX_ATTEMPTS".equalsIgnoreCase(errorCode)) {
                    displayError = "Maximum verification attempts exceeded. Please request a new code.";
                    clearOtpBoxes();
                } else if ("RATE_LIMITED".equalsIgnoreCase(errorCode)) {
                    displayError = message != null ? message : "Too many requests. Please try again later.";
                } else {
                    displayError = message != null ? message : "Failed to reset password. Please try again.";
                }

                binding.tvForgotError.setText(displayError);
                binding.tvForgotError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showResetSuccessModal() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_success_action, null);
        TextView tvTitle = dialogView.findViewById(R.id.tvSuccessDialogTitle);
        TextView tvMessage = dialogView.findViewById(R.id.tvSuccessDialogMessage);
        MaterialButton btnAction = dialogView.findViewById(R.id.btnSuccessDialogAction);

        tvTitle.setText("Password Reset Successfully!");
        tvMessage.setText("Your password has been changed. Use your new credentials to log back in.");
        btnAction.setText("Go to Sign In");

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnAction.setOnClickListener(v -> {
            dialog.dismiss();
            sessionManager.clearSession();
            Intent intent = new Intent(StudentForgotPasswordActivity.this, AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        dialog.show();
    }

    private void startResendTimer() {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding.tvResendOtpButton.setEnabled(false);
        binding.tvResendOtpButton.setTextColor(android.graphics.Color.parseColor("#94A3B8"));

        resendTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding != null) {
                    binding.tvResendOtpButton.setText(String.format(Locale.US, "Resend in %ds", millisUntilFinished / 1000));
                }
            }

            @Override
            public void onFinish() {
                if (binding != null) {
                    binding.tvResendOtpButton.setText("Resend Code");
                    binding.tvResendOtpButton.setEnabled(true);
                    binding.tvResendOtpButton.setTextColor(getResources().getColor(R.color.brand_primary));
                }
            }
        }.start();
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        binding.btnSendVerificationCode.setEnabled(!loading);
        binding.btnResetPassword.setEnabled(!loading);
        binding.pbForgotLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.etForgotEmail.setEnabled(!loading && !isOtpSent);

        for (EditText box : otpBoxes) {
            box.setEnabled(!loading);
        }
        binding.etForgotNewPassword.setEnabled(!loading);
        binding.etForgotConfirmPassword.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding = null;
    }
}
