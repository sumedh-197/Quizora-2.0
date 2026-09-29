package com.quizora.app.fragments.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.quizora.app.activities.AuthActivity;
import com.quizora.app.databinding.FragmentRegisterBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.RegistrationRequest;
import com.quizora.app.models.RegistrationResponseData;
import com.quizora.app.repository.AuthRepository;

import java.util.List;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private AuthRepository authRepository;
    private List<ClassModel> classList;
    private boolean isLoadingClasses = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());

        loadClasses();

        binding.tvRetryClasses.setOnClickListener(v -> loadClasses());

        binding.btnRegister.setOnClickListener(v -> handleRegistration());

        binding.tvSwitchToLogin.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });
    }

    private void loadClasses() {
        if (isLoadingClasses) return;
        isLoadingClasses = true;

        binding.pbClassLoading.setVisibility(View.VISIBLE);
        binding.tvRetryClasses.setVisibility(View.GONE);
        binding.tvClassError.setVisibility(View.GONE);
        binding.spClass.setEnabled(false);

        authRepository.getActiveClasses(new AuthRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> data, String message) {
                isLoadingClasses = false;
                if (!isAdded()) return;
                binding.pbClassLoading.setVisibility(View.GONE);
                binding.spClass.setEnabled(true);

                if (data == null || data.isEmpty()) {
                    classList = null;
                    binding.tvClassError.setText("No active academic classes found. Please contact administration.");
                    binding.tvClassError.setVisibility(View.VISIBLE);
                    binding.tvRetryClasses.setVisibility(View.VISIBLE);
                    binding.spClass.setAdapter(null);
                    return;
                }

                classList = data;
                ArrayAdapter<ClassModel> adapter = new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_dropdown_item,
                        classList
                );
                binding.spClass.setAdapter(adapter);
            }

            @Override
            public void onError(String errorCode, String message) {
                isLoadingClasses = false;
                if (!isAdded()) return;
                binding.pbClassLoading.setVisibility(View.GONE);
                binding.tvRetryClasses.setVisibility(View.VISIBLE);
                binding.tvClassError.setText(message != null ? message : "Failed to load academic classes.");
                binding.tvClassError.setVisibility(View.VISIBLE);
                binding.spClass.setEnabled(false);
                binding.spClass.setAdapter(null);
                classList = null;
            }
        });
    }

    private void handleRegistration() {
        String firstName = getTrimmedText(binding.etFirstName);
        String middleName = getTrimmedText(binding.etMiddleName);
        String lastName = getTrimmedText(binding.etLastName);
        String email = getTrimmedText(binding.etEmail);
        String mobile = getTrimmedText(binding.etMobile);
        String location = getTrimmedText(binding.etLocation);
        String password = getTrimmedText(binding.etPassword);
        String confirmPassword = getTrimmedText(binding.etConfirmPassword);

        if (firstName.isEmpty()) {
            binding.tilFirstName.setError("First name is required");
            return;
        }
        binding.tilFirstName.setError(null);

        if (lastName.isEmpty()) {
            binding.tilLastName.setError("Last name is required");
            return;
        }
        binding.tilLastName.setError(null);

        if (email.isEmpty()) {
            binding.tilEmail.setError("Email is required");
            return;
        }
        binding.tilEmail.setError(null);

        if (mobile.isEmpty()) {
            binding.tilMobile.setError("Mobile number is required");
            return;
        }
        binding.tilMobile.setError(null);

        if (location.isEmpty()) {
            binding.tilLocation.setError("Location is required");
            return;
        }
        binding.tilLocation.setError(null);

        if (password.length() < 8) {
            binding.tilPassword.setError("Password must be at least 8 characters");
            return;
        }
        binding.tilPassword.setError(null);

        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.setError("Please confirm your password");
            return;
        }
        if (!password.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Passwords do not match");
            return;
        }
        binding.tilConfirmPassword.setError(null);

        if (classList == null || classList.isEmpty()) {
            binding.tvClassError.setText("Please wait for classes to load or tap Retry.");
            binding.tvClassError.setVisibility(View.VISIBLE);
            return;
        }

        int selectedPos = binding.spClass.getSelectedItemPosition();
        if (selectedPos < 0 || selectedPos >= classList.size()) {
            binding.tvClassError.setText("Please select a valid class from the list.");
            binding.tvClassError.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvClassError.setVisibility(View.GONE);

        ClassModel selectedClass = classList.get(selectedPos);
        if (selectedClass == null || selectedClass.getId() <= 0) {
            binding.tvClassError.setText("Invalid class selected.");
            binding.tvClassError.setVisibility(View.VISIBLE);
            return;
        }
        int classId = selectedClass.getId();

        RegistrationRequest req = new RegistrationRequest(
                firstName,
                middleName.isEmpty() ? null : middleName,
                lastName,
                email,
                mobile,
                location,
                classId,
                password,
                confirmPassword
        );

        setLoading(true);
        binding.tvErrorMessage.setVisibility(View.GONE);

        authRepository.register(req, new AuthRepository.ApiCallback<RegistrationResponseData>() {
            @Override
            public void onSuccess(RegistrationResponseData data, String message) {
                if (!isAdded()) return;
                setLoading(false);

                if (getActivity() instanceof AuthActivity) {
                    ((AuthActivity) getActivity()).showOtp(email);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                setLoading(false);

                String displayMessage;
                if ("OTP_EMAIL_FAILED".equals(errorCode)) {
                    displayMessage = "Registration was initiated, but the verification email could not be delivered. Please check your internet connection and try registering again or request a new code.";
                } else if ("EMAIL_ALREADY_EXISTS".equals(errorCode)) {
                    displayMessage = "An active or approved account with this email address already exists. Please sign in.";
                } else if ("PASSWORD_MISMATCH".equals(errorCode)) {
                    displayMessage = "Passwords do not match. Please verify your password entry.";
                } else if (message != null && !message.trim().isEmpty()) {
                    displayMessage = message;
                } else {
                    displayMessage = "Registration failed. Please try again.";
                }

                binding.tvErrorMessage.setText(displayMessage);
                binding.tvErrorMessage.setVisibility(View.VISIBLE);
            }
        });
    }

    private String getTrimmedText(com.google.android.material.textfield.TextInputEditText editText) {
        return editText != null && editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setEnabled(!loading);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
