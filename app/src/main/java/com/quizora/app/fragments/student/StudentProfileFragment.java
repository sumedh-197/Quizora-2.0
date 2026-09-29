package com.quizora.app.fragments.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.activities.ProfileChangeRequestActivity;
import com.quizora.app.databinding.FragmentStudentProfileBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.session.SessionManager;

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

        binding.btnRetryProfile.setOnClickListener(v -> loadProfile());
        binding.btnSaveProfile.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ProfileChangeRequestActivity.class);
            startActivity(intent);
        });
        binding.btnSubmitFeedback.setOnClickListener(v -> submitFeedback());
        binding.btnLogoutStudent.setOnClickListener(v -> logout());

        isFirstResume = true;
        loadProfile();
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

                binding.tvProfileFullName.setText(user.getFullName());
                binding.tvProfileEmail.setText(user.getEmail());
                binding.tvProfileClass.setText("Enrolled Class: " + (user.getClassName() != null ? user.getClassName() : "N/A"));

                String mobile = user.getMobileNumber();
                binding.tvProfileMobileValue.setText(mobile != null && !mobile.trim().isEmpty() ? mobile : "Not provided");

                String location = user.getLocation();
                binding.tvProfileLocationValue.setText(location != null && !location.trim().isEmpty() ? location : "Not provided");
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

    private void submitFeedback() {
        String msg = binding.etFeedbackMessage.getText() != null ? binding.etFeedbackMessage.getText().toString().trim() : "";
        if (msg.isEmpty()) {
            binding.tilFeedbackMessage.setError("Please enter your feedback message");
            return;
        }
        if (msg.length() < 5) {
            binding.tilFeedbackMessage.setError("Feedback message must be at least 5 characters");
            return;
        }
        binding.tilFeedbackMessage.setError(null);

        String category = "GENERAL";
        int checkedCatId = binding.rgFeedbackCategory.getCheckedRadioButtonId();
        if (checkedCatId == R.id.rbFeedbackTest) {
            category = "TEST_EXPERIENCE";
        } else if (checkedCatId == R.id.rbFeedbackPerf) {
            category = "APP_PERFORMANCE";
        } else if (checkedCatId == R.id.rbFeedbackError) {
            category = "QUESTION_ERROR";
        }

        int rating = 5;
        int checkedRatingId = binding.rgFeedbackRating.getCheckedRadioButtonId();
        if (checkedRatingId == R.id.rbRating1) rating = 1;
        else if (checkedRatingId == R.id.rbRating2) rating = 2;
        else if (checkedRatingId == R.id.rbRating3) rating = 3;
        else if (checkedRatingId == R.id.rbRating4) rating = 4;
        else if (checkedRatingId == R.id.rbRating5) rating = 5;

        binding.btnSubmitFeedback.setEnabled(false);
        studentRepository.submitFeedback(category, rating, msg, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (!isAdded() || binding == null) return;
                binding.btnSubmitFeedback.setEnabled(true);
                binding.etFeedbackMessage.setText("");
                Toast.makeText(requireContext(), message != null ? message : "Feedback submitted. Thank you!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded() || binding == null) return;
                binding.btnSubmitFeedback.setEnabled(true);
                Toast.makeText(requireContext(), message != null ? message : "Failed to submit feedback.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void logout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sign out?")
                .setMessage("Are you sure you want to sign out of Quizora?")
                .setPositiveButton("Sign Out", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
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
