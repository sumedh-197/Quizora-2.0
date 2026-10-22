package com.quizora.app.fragments.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.activities.AboutQuizoraActivity;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.activities.HelpActivity;
import com.quizora.app.activities.StudentEditProfileActivity;
import com.quizora.app.activities.StudentRequestsActivity;
import com.quizora.app.activities.StudentSecurityActivity;
import com.quizora.app.databinding.FragmentStudentProfileBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.R;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.session.SessionManager;
import com.quizora.app.utils.StudentDialogHelper;

import java.util.Locale;
import java.util.Map;

public class StudentProfileFragment extends Fragment {

    private FragmentStudentProfileBinding binding;
    private StudentRepository studentRepository;
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private boolean isFirstResume = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        studentRepository = new StudentRepository(requireContext());
        authRepository = new AuthRepository(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        setupNavigationActions();

        binding.btnRetryProfile.setOnClickListener(v -> loadProfile());
        binding.btnLogoutStudent.setOnClickListener(v -> logout());

        isFirstResume = true;
        loadProfile();
    }

    private void setupNavigationActions() {
        // 1. Edit Profile
        binding.cardNavEditProfile.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), StudentEditProfileActivity.class));
        });

        // 2. My Requests
        binding.cardNavMyRequests.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), StudentRequestsActivity.class));
        });

        // 3. Password & Security
        binding.cardNavSecurity.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), StudentSecurityActivity.class));
        });

        // 4. Help & Support
        binding.cardNavHelp.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), HelpActivity.class));
        });

        // 5. About Quizora
        binding.cardNavAbout.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AboutQuizoraActivity.class));
        });
    }

    private void loadProfile() {
        if (binding == null) return;
        binding.pbProfileLoading.setVisibility(View.VISIBLE);
        binding.errorViewProfile.setVisibility(View.GONE);
        binding.scrollProfileContent.setVisibility(View.GONE);

        studentRepository.getProfile(new StudentRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                if (!isAdded() || binding == null) return;

                binding.pbProfileLoading.setVisibility(View.GONE);
                binding.errorViewProfile.setVisibility(View.GONE);
                binding.scrollProfileContent.setVisibility(View.VISIBLE);

                if (user != null) {
                    renderUserProfile(user);
                    sessionManager.saveUser(user);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded() || binding == null) return;

                binding.pbProfileLoading.setVisibility(View.GONE);
                binding.scrollProfileContent.setVisibility(View.GONE);
                binding.errorViewProfile.setVisibility(View.VISIBLE);
                binding.tvProfileErrorMessage.setText(message != null ? message : "Failed to load profile.");
            }
        });
    }

    private void renderUserProfile(@NonNull UserModel user) {
        // Avatar / Initials
        String initials = "";
        String fName = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String lName = user.getLastName() != null ? user.getLastName().trim() : "";
        if (!fName.isEmpty()) {
            initials += fName.substring(0, 1).toUpperCase(Locale.US);
        }
        if (!lName.isEmpty()) {
            initials += lName.substring(0, 1).toUpperCase(Locale.US);
        }
        if (initials.isEmpty() && user.getFullName() != null && !user.getFullName().trim().isEmpty()) {
            String[] parts = user.getFullName().trim().split("\\s+");
            if (parts.length > 0 && !parts[0].isEmpty()) {
                initials += parts[0].substring(0, 1).toUpperCase(Locale.US);
            }
            if (parts.length > 1 && !parts[parts.length - 1].isEmpty()) {
                initials += parts[parts.length - 1].substring(0, 1).toUpperCase(Locale.US);
            }
        }
        if (initials.isEmpty()) {
            initials = "ST";
        }
        binding.tvProfileAvatarInitials.setText(initials);

        // Name & Email
        binding.tvProfileFullName.setText(user.getFullName());
        binding.tvProfileEmail.setText(user.getEmail());

        // Enrolled Class Badge (Support long class names, wrapped, no ID, hide if unavailable)
        String className = user.getClassName();
        if (className != null && !className.trim().isEmpty()) {
            binding.tvProfileClassBadge.setText("Enrolled Class: " + className.trim());
            binding.tvProfileClassBadge.setVisibility(View.VISIBLE);
        } else {
            binding.tvProfileClassBadge.setVisibility(View.GONE);
        }

        // Contact & Profile Details
        String mobile = user.getMobileNumber();
        binding.tvProfileMobileValue.setText(mobile != null && !mobile.trim().isEmpty() ? mobile.trim() : "Not provided");

        String location = user.getLocation();
        binding.tvProfileLocationValue.setText(location != null && !location.trim().isEmpty() ? location.trim() : "Not provided");

        // Enrolled Class
        binding.tvProfileClassValue.setText(className != null && !className.trim().isEmpty() ? className.trim() : "Unassigned");

        // Enrolled Academic Batch
        String academicYear = user.getAcademicYear();
        if (academicYear != null && !academicYear.trim().isEmpty()) {
            binding.tvProfileBatchValue.setText(academicYear.trim());
        } else if (className != null && !className.trim().isEmpty()) {
            binding.tvProfileBatchValue.setText(className.trim());
        } else {
            binding.tvProfileBatchValue.setText("Unassigned");
        }
    }

    private void logout() {
        if (getActivity() == null) return;
        StudentDialogHelper.showConfirmationDialog(
                getActivity(),
                "Sign out?",
                "Are you sure you want to sign out of Quizora?",
                "Sign Out",
                "Cancel",
                R.drawable.ic_logout,
                true,
                () -> performLogout()
        );
    }

    private void performLogout() {
        authRepository.logout(new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                sessionManager.clearSession();
                redirectToAuth();
            }

            @Override
            public void onError(String errorCode, String message) {
                sessionManager.clearSession();
                redirectToAuth();
            }
        });
    }

    private void redirectToAuth() {
        if (!isAdded()) return;
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadProfile();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
