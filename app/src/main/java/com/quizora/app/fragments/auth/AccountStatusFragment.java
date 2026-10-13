package com.quizora.app.fragments.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.quizora.app.R;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.activities.StudentMainActivity;
import com.quizora.app.databinding.FragmentAccountStatusBinding;
import com.quizora.app.models.LoginResponseData;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

public class AccountStatusFragment extends Fragment {

    private static final String ARG_STATUS = "arg_status";
    private static final String ARG_MESSAGE = "arg_message";
    private static final String ARG_EMAIL = "arg_email";
    private static final String ARG_PASSWORD = "arg_password";

    private FragmentAccountStatusBinding binding;
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private String status;
    private String message;
    private String email;
    private String password;
    private boolean isCheckingStatus = false;

    public static AccountStatusFragment newInstance(String status, String message) {
        return newInstance(status, message, null, null);
    }

    public static AccountStatusFragment newInstance(String status, String message, String email, String password) {
        AccountStatusFragment fragment = new AccountStatusFragment();
        Bundle args = new Bundle();
        args.putString(ARG_STATUS, status);
        args.putString(ARG_MESSAGE, message);
        args.putString(ARG_EMAIL, email);
        args.putString(ARG_PASSWORD, password);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAccountStatusBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        if (getArguments() != null) {
            status = getArguments().getString(ARG_STATUS);
            message = getArguments().getString(ARG_MESSAGE);
            email = getArguments().getString(ARG_EMAIL);
            password = getArguments().getString(ARG_PASSWORD);
        }

        renderCurrentStatus();

        binding.btnRefreshStatus.setOnClickListener(v -> checkAuthoritativeStatus());

        binding.btnLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });
    }

    private void renderCurrentStatus() {
        if (binding == null || !isAdded()) return;

        if ("REJECTED".equalsIgnoreCase(status)) {
            binding.tvStatusTitle.setText(R.string.status_rejected_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));
            binding.tvStatusMessage.setText(message != null && !message.isEmpty() ? message :
                    "Your registration has been rejected by the administrator. Please contact your institution.");
            binding.btnRefreshStatus.setText(R.string.action_check_status);
        } else if ("INACTIVE".equalsIgnoreCase(status)) {
            binding.tvStatusTitle.setText(R.string.status_inactive_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));
            binding.tvStatusMessage.setText(message != null && !message.isEmpty() ? message : getString(R.string.status_inactive_desc));
            binding.btnRefreshStatus.setText(R.string.action_check_status);
        } else {
            // Default: PENDING
            binding.tvStatusTitle.setText(R.string.status_pending_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
            binding.tvStatusMessage.setText(message != null && !message.isEmpty() ? message : getString(R.string.status_pending_desc));
            binding.btnRefreshStatus.setText(R.string.action_check_status);
        }

        if (sessionManager.isLoggedIn()) {
            binding.btnLogout.setText(R.string.action_logout);
        } else {
            binding.btnLogout.setText("Back to Sign In");
        }
    }

    private void setCheckingLoading(boolean loading) {
        isCheckingStatus = loading;
        if (binding == null) return;
        binding.pbStatusChecking.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRefreshStatus.setEnabled(!loading);
        binding.btnLogout.setEnabled(!loading);
        if (loading) {
            binding.btnRefreshStatus.setText("Checking Status with Server...");
        } else {
            binding.btnRefreshStatus.setText(R.string.action_check_status);
        }
    }

    private void checkAuthoritativeStatus() {
        if (isCheckingStatus) return;
        setCheckingLoading(true);

        if (sessionManager.isLoggedIn()) {
            // 1. Authoritative check via active authenticated session
            authRepository.verifySession(new AuthRepository.ApiCallback<UserModel>() {
                @Override
                public void onSuccess(UserModel user, String msg) {
                    if (!isAdded() || binding == null) return;
                    setCheckingLoading(false);

                    if (user != null) {
                        String approval = user.getApprovalStatus();
                        String userStatus = user.getStatus();

                        if ("INACTIVE".equalsIgnoreCase(userStatus)) {
                            status = "INACTIVE";
                            message = "Your account has been deactivated by the administrator.";
                            sessionManager.saveUser(user);
                            renderCurrentStatus();
                            Toast.makeText(requireContext(), "Account is deactivated.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        if ("APPROVED".equalsIgnoreCase(approval)) {
                            sessionManager.saveUser(user);
                            Toast.makeText(requireContext(), "Account approved! Opening Student Portal...", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(requireActivity(), StudentMainActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            requireActivity().finish();
                            return;
                        }

                        if ("REJECTED".equalsIgnoreCase(approval)) {
                            status = "REJECTED";
                            message = user.getRejectionReason() != null ? user.getRejectionReason() : "Your registration was rejected by the administrator.";
                            sessionManager.saveUser(user);
                            renderCurrentStatus();
                            Toast.makeText(requireContext(), "Account registration was rejected.", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // Still PENDING
                        status = "PENDING";
                        message = "Your registration is currently under review by the administrator. Please check back later.";
                        renderCurrentStatus();
                        Toast.makeText(requireContext(), "Your registration is still awaiting administrator review.", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onError(String errorCode, String errorMsg) {
                    if (!isAdded() || binding == null) return;

                    // If session was revoked or expired, attempt credential fallback if available
                    if ("SESSION_REVOKED".equals(errorCode) || (errorCode != null && errorCode.contains("401"))) {
                        if (email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
                            checkViaLoginCredentials();
                            return;
                        }
                        setCheckingLoading(false);
                        sessionManager.clearSession();
                        Toast.makeText(requireContext(), "Your session has expired. Please sign in to verify your account status.", Toast.LENGTH_LONG).show();
                        if (getActivity() instanceof AuthActivity) {
                            ((AuthActivity) getActivity()).showLogin();
                        }
                        return;
                    }

                    setCheckingLoading(false);
                    Toast.makeText(requireContext(), errorMsg != null ? errorMsg : "Unable to verify status. Please check your internet connection.", Toast.LENGTH_LONG).show();
                }
            });
        } else if (email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
            // 2. Authoritative check via established login authentication flow
            checkViaLoginCredentials();
        } else {
            // 3. No session and no credentials available -> direct user to login form
            setCheckingLoading(false);
            Toast.makeText(requireContext(), "Please sign in to check your latest account status.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        }
    }

    private void checkViaLoginCredentials() {
        authRepository.login(email, password, new AuthRepository.ApiCallback<LoginResponseData>() {
            @Override
            public void onSuccess(LoginResponseData data, String msg) {
                if (!isAdded() || binding == null) return;
                setCheckingLoading(false);

                if (data != null && data.getToken() != null && data.getUser() != null) {
                    sessionManager.saveSession(data.getToken(), data.getUser());
                    Toast.makeText(requireContext(), "Account approved! Welcome to Quizora.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(requireActivity(), StudentMainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                }
            }

            @Override
            public void onError(String errorCode, String errorMsg) {
                if (!isAdded() || binding == null) return;
                setCheckingLoading(false);

                if ("ACCOUNT_PENDING".equals(errorCode)) {
                    status = "PENDING";
                    message = errorMsg != null ? errorMsg : "Your registration is currently under review by the administrator. Please check back later.";
                    renderCurrentStatus();
                    Toast.makeText(requireContext(), "Your registration is still awaiting administrator review.", Toast.LENGTH_SHORT).show();
                } else if ("ACCOUNT_REJECTED".equals(errorCode)) {
                    status = "REJECTED";
                    message = errorMsg != null ? errorMsg : "Your registration has been rejected by the administrator.";
                    renderCurrentStatus();
                    Toast.makeText(requireContext(), "Account registration was rejected.", Toast.LENGTH_SHORT).show();
                } else if ("ACCOUNT_INACTIVE".equals(errorCode)) {
                    status = "INACTIVE";
                    message = errorMsg != null ? errorMsg : "Your account has been deactivated.";
                    renderCurrentStatus();
                    Toast.makeText(requireContext(), "Account is deactivated.", Toast.LENGTH_SHORT).show();
                } else if ("INVALID_CREDENTIALS".equals(errorCode)) {
                    Toast.makeText(requireContext(), "Invalid credentials. Please sign in again.", Toast.LENGTH_SHORT).show();
                    if (getActivity() instanceof AuthActivity) {
                        ((AuthActivity) getActivity()).showLogin();
                    }
                } else {
                    Toast.makeText(requireContext(), errorMsg != null ? errorMsg : "Unable to verify status. Please check your internet connection.", Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private boolean isFirstResume = true;

    @Override
    public void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            if (!isCheckingStatus && (sessionManager.isLoggedIn() || (email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()))) {
                checkAuthoritativeStatus();
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
