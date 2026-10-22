package com.quizora.app.fragments.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.quizora.app.activities.AdminMainActivity;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.activities.StudentMainActivity;
import com.quizora.app.databinding.FragmentLoginBinding;
import com.quizora.app.models.LoginResponseData;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthRepository authRepository;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        binding.tvErrorMessage.setVisibility(View.GONE);

        binding.tvForgotPassword.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showForgotPassword();
            }
        });

        binding.btnLogin.setOnClickListener(v -> handleLogin());

        binding.tvSwitchToRegister.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showRegister();
            }
        });
    }

    private void handleLogin() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString() : "";

        if (email.isEmpty()) {
            binding.tilEmail.setError("Email is required");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Enter a valid email address");
            return;
        }
        binding.tilEmail.setError(null);

        if (password.isEmpty()) {
            binding.tilPassword.setError("Password is required");
            return;
        }
        binding.tilPassword.setError(null);

        setLoading(true);
        binding.tvErrorMessage.setVisibility(View.GONE);

        authRepository.login(email, password, new AuthRepository.ApiCallback<LoginResponseData>() {
            @Override
            public void onSuccess(LoginResponseData data, String message) {
                if (!isAdded()) return;
                setLoading(false);

                if (data != null && data.getToken() != null && data.getUser() != null) {
                    sessionManager.saveSession(data.getToken(), data.getUser());
                    com.quizora.app.notifications.NotificationTokenManager.syncDeviceToken(requireContext());

                    UserModel user = data.getUser();
                    if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                        startActivity(new Intent(requireActivity(), AdminMainActivity.class));
                        requireActivity().finish();
                    } else {
                        startActivity(new Intent(requireActivity(), StudentMainActivity.class));
                        requireActivity().finish();
                    }
                } else {
                    binding.tvErrorMessage.setText("Invalid server response. Please try again.");
                    binding.tvErrorMessage.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setLoading(false);

                if ("EMAIL_NOT_VERIFIED".equals(errorCode)) {
                    if (getActivity() instanceof AuthActivity) {
                        ((AuthActivity) getActivity()).showOtp(email);
                    }
                    return;
                }
                if ("ACCOUNT_PENDING".equals(errorCode)) {
                    if (getActivity() instanceof AuthActivity) {
                        ((AuthActivity) getActivity()).showAccountStatus("PENDING", message, email, password);
                    }
                    return;
                }
                if ("ACCOUNT_REJECTED".equals(errorCode)) {
                    if (getActivity() instanceof AuthActivity) {
                        ((AuthActivity) getActivity()).showAccountStatus("REJECTED", message, email, password);
                    }
                    return;
                }
                if ("ACCOUNT_INACTIVE".equals(errorCode)) {
                    if (getActivity() instanceof AuthActivity) {
                        ((AuthActivity) getActivity()).showAccountStatus("INACTIVE", message, email, password);
                    }
                    return;
                }

                binding.tvErrorMessage.setText(message != null ? message : "Login failed. Please verify credentials.");
                binding.tvErrorMessage.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
        binding.etEmail.setEnabled(!loading);
        binding.etPassword.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
