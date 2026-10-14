package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityStudentEditProfileBinding;
import com.quizora.app.models.ClassModel;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.repository.StudentRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentEditProfileActivity extends AppCompatActivity {

    private ActivityStudentEditProfileBinding binding;
    private StudentRepository studentRepository;
    private AuthRepository authRepository;

    private UserModel currentProfile;
    private final List<ClassModel> activeClasses = new ArrayList<>();
    private Integer selectedClassId = null;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        studentRepository = new StudentRepository(this);
        authRepository = new AuthRepository(this);

        binding.toolbarEditProfile.setNavigationOnClickListener(v -> finish());

        // Contact change shortcuts inside Edit Profile
        binding.btnEditChangeEmail.setOnClickListener(v -> {
            startActivity(new Intent(this, ChangeEmailActivity.class));
        });

        binding.btnEditChangeMobile.setOnClickListener(v -> {
            startActivity(new Intent(this, ChangeMobileActivity.class));
        });

        binding.btnSubmitEditRequest.setOnClickListener(v -> handleSubmitRequest());
        binding.btnViewExistingRequests.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentRequestsActivity.class));
        });

        loadData();
    }

    private void loadData() {
        setLoading(true);
        binding.tvEditProfileError.setVisibility(View.GONE);

        // Load active classes
        authRepository.getActiveClasses(new AuthRepository.ApiCallback<List<ClassModel>>() {
            @Override
            public void onSuccess(List<ClassModel> classes, String message) {
                activeClasses.clear();
                if (classes != null) {
                    activeClasses.addAll(classes);
                    List<String> classNames = new ArrayList<>();
                    for (ClassModel c : classes) {
                        classNames.add(c.getClassName() + (c.getAcademicYear() != null ? " (" + c.getAcademicYear() + ")" : ""));
                    }
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(StudentEditProfileActivity.this,
                            android.R.layout.simple_dropdown_item_1line, classNames);
                    binding.actvEditClass.setAdapter(adapter);
                    binding.actvEditClass.setOnItemClickListener((parent, view, position, id) -> {
                        if (position >= 0 && position < activeClasses.size()) {
                            selectedClassId = activeClasses.get(position).getId();
                        }
                    });
                }

                loadProfile();
            }

            @Override
            public void onError(String errorCode, String message) {
                loadProfile();
            }
        });
    }

    private void loadProfile() {
        studentRepository.getProfile(new StudentRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                setLoading(false);
                currentProfile = user;
                if (user != null) {
                    // Personal Information
                    binding.etEditFirstName.setText(user.getFirstName());
                    binding.etEditMiddleName.setText(user.getMiddleName());
                    binding.etEditLastName.setText(user.getLastName());
                    binding.etEditLocation.setText(user.getLocation());

                    // Contact Information
                    binding.tvEditCurrentEmail.setText(user.getEmail() != null && !user.getEmail().isEmpty() ? user.getEmail() : "Not provided");
                    binding.tvEditCurrentMobile.setText(user.getMobileNumber() != null && !user.getMobileNumber().isEmpty() ? user.getMobileNumber() : "Not provided");

                    // Academic Information
                    String className = user.getClassName();
                    binding.tvEditCurrentClass.setText(className != null && !className.isEmpty() ? className : "Unassigned");
                    if (className != null && !className.isEmpty()) {
                        binding.actvEditClass.setText(className, false);
                        selectedClassId = user.getClassId();
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                binding.tvEditProfileError.setText(message != null ? message : "Failed to load current profile details.");
                binding.tvEditProfileError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleSubmitRequest() {
        if (isSubmitting) return;

        String fName = binding.etEditFirstName.getText() != null ? binding.etEditFirstName.getText().toString().trim() : "";
        String mName = binding.etEditMiddleName.getText() != null ? binding.etEditMiddleName.getText().toString().trim() : "";
        String lName = binding.etEditLastName.getText() != null ? binding.etEditLastName.getText().toString().trim() : "";
        String location = binding.etEditLocation.getText() != null ? binding.etEditLocation.getText().toString().trim() : "";
        String reason = binding.etEditReason.getText() != null ? binding.etEditReason.getText().toString().trim() : "";

        if (fName.isEmpty()) {
            binding.tilEditFirstName.setError("First name is required");
            return;
        }
        binding.tilEditFirstName.setError(null);

        if (lName.isEmpty()) {
            binding.tilEditLastName.setError("Last name is required");
            return;
        }
        binding.tilEditLastName.setError(null);

        if (reason.length() < 5) {
            binding.tilEditReason.setError("Please provide a reason with at least 5 characters");
            return;
        }
        binding.tilEditReason.setError(null);

        Map<String, Object> requestedChanges = new HashMap<>();

        if (currentProfile == null || !fName.equals(currentProfile.getFirstName())) {
            requestedChanges.put("first_name", fName);
        }
        String currMName = currentProfile != null && currentProfile.getMiddleName() != null ? currentProfile.getMiddleName() : "";
        if (!mName.equals(currMName)) {
            requestedChanges.put("middle_name", mName);
        }
        if (currentProfile == null || !lName.equals(currentProfile.getLastName())) {
            requestedChanges.put("last_name", lName);
        }
        String currLoc = currentProfile != null && currentProfile.getLocation() != null ? currentProfile.getLocation() : "";
        if (!location.equals(currLoc)) {
            requestedChanges.put("location", location);
        }
        if (selectedClassId != null && (currentProfile == null || !selectedClassId.equals(currentProfile.getClassId()))) {
            requestedChanges.put("class_id", selectedClassId);
        }

        if (requestedChanges.isEmpty()) {
            Toast.makeText(this, "No profile modifications detected. Please modify at least one field.", Toast.LENGTH_SHORT).show();
            return;
        }

        isSubmitting = true;
        setLoading(true);
        binding.tvEditProfileError.setVisibility(View.GONE);

        studentRepository.submitFullProfileRequest(requestedChanges, reason, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                isSubmitting = false;
                setLoading(false);

                new MaterialAlertDialogBuilder(StudentEditProfileActivity.this)
                        .setTitle("Request Submitted")
                        .setMessage("Your profile change request has been submitted for administrator review. Your authoritative profile will update once approved.")
                        .setPositiveButton("View My Requests", (dialog, which) -> {
                            startActivity(new Intent(StudentEditProfileActivity.this, StudentRequestsActivity.class));
                            finish();
                        })
                        .setNegativeButton("Close", (dialog, which) -> finish())
                        .setCancelable(false)
                        .show();
            }

            @Override
            public void onError(String errorCode, String message) {
                isSubmitting = false;
                setLoading(false);

                if ("PENDING_REQUEST_EXISTS".equals(errorCode)) {
                    new MaterialAlertDialogBuilder(StudentEditProfileActivity.this)
                            .setTitle("Pending Request Exists")
                            .setMessage("You already have a pending profile change request under review by the administrator. You cannot submit another request until the current one is resolved.")
                            .setPositiveButton("View My Requests", (dialog, which) -> {
                                startActivity(new Intent(StudentEditProfileActivity.this, StudentRequestsActivity.class));
                                finish();
                            })
                            .setNegativeButton("OK", null)
                            .show();
                    return;
                }

                binding.tvEditProfileError.setText(message != null ? message : "Failed to submit request.");
                binding.tvEditProfileError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbEditLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitEditRequest.setEnabled(!loading);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh contact information if user changed email or mobile in child activity
        if (currentProfile != null) {
            loadProfile();
        }
    }
}
