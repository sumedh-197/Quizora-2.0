package com.quizora.app.activities;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityChangeEmailBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.session.SessionManager;

import java.util.Map;

public class ChangeEmailActivity extends AppCompatActivity {

    private ActivityChangeEmailBinding binding;
    private StudentRepository studentRepository;
    private SessionManager sessionManager;

    private String currentEmail;
    private String pendingNewEmail;
    private CountDownTimer cooldownTimer;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangeEmailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        studentRepository = new StudentRepository(this);
        sessionManager = SessionManager.getInstance(this);

        binding.toolbarChangeEmail.setNavigationOnClickListener(v -> finish());

        currentEmail = sessionManager.getUserEmail();
        binding.tvCurrentEmailDisplay.setText(currentEmail != null && !currentEmail.isEmpty() ? currentEmail : "Loading...");

        // Also fetch authoritative profile
        studentRepository.getProfile(new StudentRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                if (user != null && user.getEmail() != null) {
                    currentEmail = user.getEmail();
                    binding.tvCurrentEmailDisplay.setText(currentEmail);
                }
            }

            @Override
            public void onError(String errorCode, String message) {}
        });

        binding.btnSendEmailOtp.setOnClickListener(v -> handleSendOtp());
        binding.btnResendEmailOtp.setOnClickListener(v -> handleSendOtp());
        binding.btnVerifyAndChangeEmail.setOnClickListener(v -> handleVerifyAndChange());
    }

    private void handleSendOtp() {
        if (isLoading) return;

        String newEmail = binding.etNewEmail.getText() != null ? binding.etNewEmail.getText().toString().trim() : "";

        if (newEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            binding.tilNewEmail.setError("Please enter a valid email address");
            return;
        }

        if (currentEmail != null && newEmail.equalsIgnoreCase(currentEmail.trim())) {
            binding.tilNewEmail.setError("New email must be different from current email");
            return;
        }

        binding.tilNewEmail.setError(null);
        pendingNewEmail = newEmail;

        setLoading(true);
        binding.tvEmailError.setVisibility(View.GONE);

        studentRepository.requestEmailChangeOtp(newEmail, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                binding.layoutOtpSection.setVisibility(View.VISIBLE);
                binding.tvOtpSentNotice.setText("A 6-digit security code was sent to " + pendingNewEmail + ".");
                binding.btnSendEmailOtp.setText("Change Target Email");
                binding.etEmailOtp.requestFocus();

                startCooldown(60);
                Toast.makeText(ChangeEmailActivity.this, "Verification code sent to your new email.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                binding.tvEmailError.setText(message != null ? message : "Failed to send verification code.");
                binding.tvEmailError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleVerifyAndChange() {
        if (isLoading) return;

        String otp = binding.etEmailOtp.getText() != null ? binding.etEmailOtp.getText().toString().trim() : "";
        if (otp.length() != 6) {
            binding.tilEmailOtp.setError("Please enter the complete 6-digit verification code");
            return;
        }
        binding.tilEmailOtp.setError(null);

        if (pendingNewEmail == null || pendingNewEmail.isEmpty()) {
            Toast.makeText(this, "Please enter your new email address first.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        binding.tvEmailError.setVisibility(View.GONE);

        studentRepository.verifyAndChangeEmail(pendingNewEmail, otp, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);

                // Update session manager cache
                UserModel updated = sessionManager.getUser();
                if (updated != null) {
                    updated.setEmail(pendingNewEmail);
                    sessionManager.saveUser(updated);
                }

                new MaterialAlertDialogBuilder(ChangeEmailActivity.this)
                        .setTitle("Email Address Updated")
                        .setMessage("Your primary account email address has been successfully changed to " + pendingNewEmail + ".")
                        .setPositiveButton("Done", (dialog, which) -> {
                            setResult(RESULT_OK);
                            finish();
                        })
                        .setCancelable(false)
                        .show();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                binding.tvEmailError.setText(message != null ? message : "Failed to verify code.");
                binding.tvEmailError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void startCooldown(int seconds) {
        binding.btnResendEmailOtp.setEnabled(false);
        if (cooldownTimer != null) {
            cooldownTimer.cancel();
        }
        cooldownTimer = new CountDownTimer(seconds * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secs = (int) (millisUntilFinished / 1000);
                binding.tvResendCooldown.setText("Resend code in " + secs + "s");
            }

            @Override
            public void onFinish() {
                binding.btnResendEmailOtp.setEnabled(true);
                binding.tvResendCooldown.setText("");
            }
        }.start();
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        binding.pbEmailLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSendEmailOtp.setEnabled(!loading);
        binding.btnVerifyAndChangeEmail.setEnabled(!loading);
        binding.etNewEmail.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cooldownTimer != null) {
            cooldownTimer.cancel();
        }
    }
}
