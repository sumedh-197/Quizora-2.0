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
import com.quizora.app.databinding.FragmentForgotPasswordBinding;
import com.quizora.app.repository.AuthRepository;

import java.util.Map;

public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;
    private AuthRepository authRepository;

    public static ForgotPasswordFragment newInstance() {
        return new ForgotPasswordFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        authRepository = new AuthRepository(requireContext());

        binding.btnSendResetToken.setOnClickListener(v -> handleSendResetToken());

        binding.tvBackToLoginFromForgot.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });
    }

    private void handleSendResetToken() {
        String email = binding.etForgotEmail.getText() != null ? binding.etForgotEmail.getText().toString().trim() : "";
        if (email.isEmpty()) {
            binding.tilForgotEmail.setError("Email is required");
            return;
        }
        binding.tilForgotEmail.setError(null);
        binding.tvForgotError.setVisibility(View.GONE);

        setLoading(true);
        authRepository.forgotPassword(email, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded()) return;
                setLoading(false);
                Toast.makeText(requireContext(), message != null ? message : "Reset token generated and sent to email.", Toast.LENGTH_LONG).show();
                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).showResetPassword(email);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setLoading(false);
                binding.tvForgotError.setText(message != null ? message : "Failed to initiate password reset.");
                binding.tvForgotError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbForgotLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSendResetToken.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
