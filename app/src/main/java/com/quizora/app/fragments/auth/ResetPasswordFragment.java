package com.quizora.app.fragments.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.quizora.app.activities.AuthActivity;
import com.quizora.app.databinding.FragmentResetPasswordBinding;
import com.quizora.app.repository.AuthRepository;

import java.util.Map;

public class ResetPasswordFragment extends Fragment {

    private static final String ARG_EMAIL = "arg_email";

    private FragmentResetPasswordBinding binding;
    private AuthRepository authRepository;

    public static ResetPasswordFragment newInstance(String email) {
        ResetPasswordFragment fragment = new ResetPasswordFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EMAIL, email);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentResetPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authRepository = new AuthRepository(requireContext());

        if (getArguments() != null && getArguments().containsKey(ARG_EMAIL)) {
            String email = getArguments().getString(ARG_EMAIL);
            if (email != null) {
                binding.etResetEmail.setText(email);
            }
        }

        binding.btnSubmitResetPassword.setOnClickListener(v -> handleResetPassword());

        binding.tvBackToLoginFromReset.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });
    }

    private void handleResetPassword() {
        String email = binding.etResetEmail.getText() != null ? binding.etResetEmail.getText().toString().trim() : "";
        String token = binding.etResetToken.getText() != null ? binding.etResetToken.getText().toString().trim() : "";
        String newPass = binding.etNewPassword.getText() != null ? binding.etNewPassword.getText().toString().trim() : "";
        String confirmPass = binding.etConfirmNewPassword.getText() != null ? binding.etConfirmNewPassword.getText().toString().trim() : "";

        if (email.isEmpty()) {
            binding.tilResetEmail.setError("Email is required");
            return;
        }
        binding.tilResetEmail.setError(null);

        if (token.isEmpty()) {
            binding.tilResetToken.setError("Reset token is required");
            return;
        }
        binding.tilResetToken.setError(null);

        if (newPass.length() < 6) {
            binding.tilNewPassword.setError("Password must be at least 6 characters");
            return;
        }
        binding.tilNewPassword.setError(null);

        if (!newPass.equals(confirmPass)) {
            binding.tilConfirmNewPassword.setError("Passwords do not match");
            return;
        }
        binding.tilConfirmNewPassword.setError(null);

        binding.tvResetError.setVisibility(View.GONE);
        setLoading(true);

        authRepository.resetPassword(email, token, newPass, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                setLoading(false);
                Toast.makeText(requireContext(), message != null ? message : "Password updated successfully. Please sign in.", Toast.LENGTH_LONG).show();
                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).showLogin();
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setLoading(false);
                binding.tvResetError.setText(message != null ? message : "Failed to reset password.");
                binding.tvResetError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbResetLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitResetPassword.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
