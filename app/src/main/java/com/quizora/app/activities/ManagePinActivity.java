package com.quizora.app.activities;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityManagePinBinding;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;
import java.util.Locale;
import java.util.Map;

/**
 * Dedicated Security PIN Management Activity.
 * Provides ONLY two flows:
 * 1. Change PIN (requires Current PIN + New PIN + Confirmation)
 * 2. Forgot PIN (requests OTP via registered email, then verifies OTP + New PIN + Confirmation)
 */
public class ManagePinActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_MODE = "extra_initial_mode";
    public static final String MODE_CHANGE = "CHANGE";
    public static final String MODE_FORGOT = "FORGOT";

    private ActivityManagePinBinding binding;
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private boolean isChangeMode = true;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityManagePinBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        sessionManager = SessionManager.getInstance(this);

        binding.toolbarManagePin.setNavigationOnClickListener(v -> finish());

        String initialMode = getIntent().getStringExtra(EXTRA_INITIAL_MODE);
        if (MODE_FORGOT.equalsIgnoreCase(initialMode)) {
            setMode(false);
        } else {
            setMode(true);
        }

        binding.togglePinMode.addOnButtonCheckedListener(new MaterialButtonToggleGroup.OnButtonCheckedListener() {
            @Override
            public void onButtonChecked(MaterialButtonToggleGroup group, int checkedId, boolean isChecked) {
                if (isChecked) {
                    setMode(checkedId == R.id.btnModeChangePin);
                }
            }
        });

        binding.btnSendPinOtp.setOnClickListener(v -> handleSendOtp());
        binding.btnSubmitPinAction.setOnClickListener(v -> handleSubmitPinAction());

        displayRegisteredEmail();
    }

    private void displayRegisteredEmail() {
        String email = sessionManager.getUserEmail();
        if (email != null && !email.trim().isEmpty()) {
            binding.tvRegisteredEmailNotice.setText(
                    String.format("A 6-digit verification code will be dispatched to your registered email: %s", email)
            );
        } else {
            binding.tvRegisteredEmailNotice.setText(
                    "A 6-digit verification code will be dispatched to your registered administrator email address."
            );
        }
    }

    private void setMode(boolean changeMode) {
        this.isChangeMode = changeMode;
        clearErrors();

        if (changeMode) {
            binding.togglePinMode.check(R.id.btnModeChangePin);
            binding.layoutChangePinFields.setVisibility(View.VISIBLE);
            binding.layoutForgotPinFields.setVisibility(View.GONE);
            binding.tvPinDescription.setText("Update your 4-digit security PIN to authorize sensitive administrative actions.");
            binding.btnSubmitPinAction.setText("Change PIN");
        } else {
            binding.togglePinMode.check(R.id.btnModeForgotPin);
            binding.layoutChangePinFields.setVisibility(View.GONE);
            binding.layoutForgotPinFields.setVisibility(View.VISIBLE);
            binding.tvPinDescription.setText("Reset your security PIN using an OTP code dispatched to your registered email address.");
            binding.btnSubmitPinAction.setText("Reset PIN with OTP");
        }
    }

    private void clearErrors() {
        binding.tilCurrentPin.setError(null);
        binding.tilPinOtp.setError(null);
        binding.tilNewPin.setError(null);
        binding.tilConfirmPin.setError(null);
        binding.tvPinFeedback.setVisibility(View.GONE);
    }

    private void handleSendOtp() {
        String email = sessionManager.getUserEmail();
        if (email == null || email.trim().isEmpty()) {
            showError("Registered email address not found. Please log in again.");
            return;
        }

        clearErrors();
        setLoading(true);

        authRepository.forgotPin(email.trim(), new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                Toast.makeText(ManagePinActivity.this,
                        message != null ? message : "Verification code sent to your registered email.",
                        Toast.LENGTH_LONG).show();
                startResendCooldown();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                showError(message != null ? message : "Unable to send verification code. Please try again.");
            }
        });
    }

    private void startResendCooldown() {
        binding.btnSendPinOtp.setEnabled(false);
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        resendTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.btnSendPinOtp.setText(
                        String.format(Locale.getDefault(), "Resend Code (%ds)", millisUntilFinished / 1000)
                );
            }

            @Override
            public void onFinish() {
                binding.btnSendPinOtp.setEnabled(true);
                binding.btnSendPinOtp.setText("Resend Verification Code");
            }
        }.start();
    }

    private void handleSubmitPinAction() {
        clearErrors();

        String newPin = binding.etNewPin.getText() != null ? binding.etNewPin.getText().toString().trim() : "";
        String confirmPin = binding.etConfirmPin.getText() != null ? binding.etConfirmPin.getText().toString().trim() : "";

        if (isChangeMode) {
            String currentPin = binding.etCurrentPin.getText() != null ? binding.etCurrentPin.getText().toString().trim() : "";
            if (currentPin.length() != 4 || !currentPin.matches("\\d{4}")) {
                binding.tilCurrentPin.setError("Enter current 4-digit PIN");
                return;
            }

            if (newPin.length() != 4 || !newPin.matches("\\d{4}")) {
                binding.tilNewPin.setError("New PIN must be exactly 4 digits");
                return;
            }

            if (!newPin.equals(confirmPin)) {
                binding.tilConfirmPin.setError("New PINs do not match");
                return;
            }

            setLoading(true);
            authRepository.changePin(currentPin, newPin, new AuthRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String message) {
                    setLoading(false);
                    Toast.makeText(ManagePinActivity.this,
                            message != null ? message : "PIN changed successfully.",
                            Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String errorCode, String message) {
                    setLoading(false);
                    showError(message != null ? message : "Failed to change PIN.");
                }
            });

        } else {
            // Forgot PIN flow (Reset via OTP)
            String email = sessionManager.getUserEmail();
            if (email == null || email.trim().isEmpty()) {
                showError("Registered email address not found. Please log in again.");
                return;
            }

            String otp = binding.etPinOtp.getText() != null ? binding.etPinOtp.getText().toString().trim() : "";
            if (otp.length() < 4) {
                binding.tilPinOtp.setError("Enter the verification code received via email");
                return;
            }

            if (newPin.length() != 4 || !newPin.matches("\\d{4}")) {
                binding.tilNewPin.setError("New PIN must be exactly 4 digits");
                return;
            }

            if (!newPin.equals(confirmPin)) {
                binding.tilConfirmPin.setError("New PINs do not match");
                return;
            }

            setLoading(true);
            authRepository.resetPin(email.trim(), otp, newPin, new AuthRepository.ApiCallback<Map<String, Object>>() {
                @Override
                public void onSuccess(Map<String, Object> data, String message) {
                    setLoading(false);
                    Toast.makeText(ManagePinActivity.this,
                            message != null ? message : "PIN reset successfully.",
                            Toast.LENGTH_SHORT).show();
                    finish();
                }

                @Override
                public void onError(String errorCode, String message) {
                    setLoading(false);
                    showError(message != null ? message : "Failed to reset PIN. Check verification code and try again.");
                }
            });
        }
    }

    private void showError(String message) {
        binding.tvPinFeedback.setText(message);
        binding.tvPinFeedback.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.pbPinLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitPinAction.setEnabled(!loading);
        binding.togglePinMode.setEnabled(!loading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (resendTimer != null) {
            resendTimer.cancel();
            resendTimer = null;
        }
    }
}
