package com.quizora.app.fragments.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.quizora.app.activities.AuthActivity;
import com.quizora.app.databinding.FragmentOtpBinding;
import com.quizora.app.repository.AuthRepository;

import java.util.Map;

public class OtpFragment extends Fragment {

    private static final String ARG_EMAIL = "arg_email";
    private static final String STATE_REMAINING_SECS = "state_remaining_secs";
    private static final String STATE_EMAIL = "state_email";

    private FragmentOtpBinding binding;
    private AuthRepository authRepository;
    private String email;
    private CountDownTimer resendTimer;
    private long remainingCooldownSecs = 60;
    private boolean isVerifying = false;
    private boolean isResending = false;

    public static OtpFragment newInstance(String email) {
        OtpFragment fragment = new OtpFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EMAIL, email);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOtpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (savedInstanceState != null) {
            email = savedInstanceState.getString(STATE_EMAIL);
            remainingCooldownSecs = savedInstanceState.getLong(STATE_REMAINING_SECS, 60);
        } else if (getArguments() != null) {
            email = getArguments().getString(ARG_EMAIL);
        }
        if (email == null) email = "";

        binding.tvTargetEmail.setText(email);
        authRepository = new AuthRepository(requireContext());

        // Instant error clearance on typing
        binding.etOtp.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.tilOtp.setError(null);
                binding.tvErrorMessage.setVisibility(View.GONE);
                binding.btnRetryOtp.setVisibility(View.GONE);
            }
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        binding.btnVerifyOtp.setOnClickListener(v -> handleVerifyOtp());
        binding.btnRetryOtp.setOnClickListener(v -> handleVerifyOtp());
        binding.btnResendOtp.setOnClickListener(v -> handleResendOtp());

        binding.tvBackToLogin.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });

        if (remainingCooldownSecs > 0) {
            startResendCooldown((int) remainingCooldownSecs);
        } else {
            binding.btnResendOtp.setEnabled(true);
            binding.tvResendTimer.setVisibility(View.GONE);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EMAIL, email);
        outState.putLong(STATE_REMAINING_SECS, remainingCooldownSecs);
    }

    private void handleVerifyOtp() {
        if (isVerifying || isResending) return;

        String otp = binding.etOtp.getText() != null ? binding.etOtp.getText().toString().trim() : "";
        if (otp.length() != 6) {
            binding.tilOtp.setError("Please enter the complete 6-digit code");
            return;
        }
        binding.tilOtp.setError(null);

        setVerifyLoading(true);
        binding.tvErrorMessage.setVisibility(View.GONE);
        binding.btnRetryOtp.setVisibility(View.GONE);

        authRepository.verifyOtp(email, otp, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                setVerifyLoading(false);

                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).showAccountStatus("PENDING",
                            "Email address verified successfully. Your account is now pending administrator approval.", email, null);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setVerifyLoading(false);

                if ("OTP_MAX_ATTEMPTS".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Maximum verification attempts reached. Please request a new verification code.");
                    binding.btnRetryOtp.setVisibility(View.GONE);
                } else if ("OTP_EXPIRED".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Verification code has expired. Please request a new code below.");
                    binding.btnRetryOtp.setVisibility(View.GONE);
                } else if ("INVALID_OTP".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Invalid 6-digit code. Please verify the code and try again.");
                    binding.btnRetryOtp.setVisibility(View.VISIBLE);
                } else if ("EMAIL_SEND_FAILED".equals(errorCode) || "EMAIL_DELIVERY_FAILURE".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Email delivery issue. Please verify your email or click resend.");
                    binding.btnRetryOtp.setVisibility(View.VISIBLE);
                } else if ("NETWORK_ERROR".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Connection failure. Check internet connection and tap retry.");
                    binding.btnRetryOtp.setVisibility(View.VISIBLE);
                } else {
                    binding.tvErrorMessage.setText(message != null ? message : "Verification failed. Please retry.");
                    binding.btnRetryOtp.setVisibility(View.VISIBLE);
                }
                binding.tvErrorMessage.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleResendOtp() {
        if (isVerifying || isResending) return;

        setResendLoading(true);
        binding.tvErrorMessage.setVisibility(View.GONE);
        binding.btnRetryOtp.setVisibility(View.GONE);

        authRepository.resendOtp(email, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                setResendLoading(false);
                startResendCooldown(60);
                android.widget.Toast.makeText(requireContext(), message != null ? message : "New OTP sent to email", android.widget.Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setResendLoading(false);
                if ("EMAIL_SEND_FAILED".equals(errorCode)) {
                    binding.tvErrorMessage.setText("Failed to deliver OTP to email. Check email address or try again later.");
                } else {
                    binding.tvErrorMessage.setText(message != null ? message : "Could not resend OTP. Tap retry or try again shortly.");
                }
                binding.tvErrorMessage.setVisibility(View.VISIBLE);
                binding.btnResendOtp.setEnabled(true);
            }
        });
    }

    private void startResendCooldown(int seconds) {
        remainingCooldownSecs = seconds;
        binding.btnResendOtp.setEnabled(false);
        binding.tvResendTimer.setVisibility(View.VISIBLE);

        if (resendTimer != null) {
            resendTimer.cancel();
        }

        resendTimer = new CountDownTimer(seconds * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingCooldownSecs = millisUntilFinished / 1000L;
                if (isAdded() && binding != null) {
                    binding.tvResendTimer.setText("Resend available in " + remainingCooldownSecs + "s");
                }
            }

            @Override
            public void onFinish() {
                remainingCooldownSecs = 0;
                if (isAdded() && binding != null) {
                    binding.btnResendOtp.setEnabled(!isResending && !isVerifying);
                    binding.tvResendTimer.setVisibility(View.GONE);
                }
            }
        }.start();
    }

    private void setVerifyLoading(boolean loading) {
        this.isVerifying = loading;
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnVerifyOtp.setEnabled(!loading);
        binding.btnRetryOtp.setEnabled(!loading);
        binding.etOtp.setEnabled(!loading);
    }

    private void setResendLoading(boolean loading) {
        this.isResending = loading;
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnResendOtp.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        super.onDestroyView();
        binding = null;
    }
}
