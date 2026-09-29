package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.quizora.app.databinding.ActivityProfileChangeRequestBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.StudentRepository;

import java.util.Map;

public class ProfileChangeRequestActivity extends AppCompatActivity {
    private ActivityProfileChangeRequestBinding binding;
    private StudentRepository studentRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityProfileChangeRequestBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.studentRepository = new StudentRepository(this);
        this.binding.toolbarProfileRequest.setNavigationOnClickListener(v -> finish());

        loadCurrentProfile();

        this.binding.btnSubmitProfileRequest.setOnClickListener(v -> handleSubmitRequest());
    }

    private void loadCurrentProfile() {
        this.binding.pbRequestLoading.setVisibility(View.VISIBLE);
        this.studentRepository.getProfile(new StudentRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                binding.pbRequestLoading.setVisibility(View.GONE);
                if (user != null) {
                    binding.tvCurrentFullName.setText(user.getFullName());
                    binding.tvCurrentEmail.setText(user.getEmail());
                    binding.tvCurrentClass.setText("Class: " + (user.getClassName() != null ? user.getClassName() : "Unassigned"));
                    if (user.getMobileNumber() != null) {
                        binding.etReqMobile.setText(user.getMobileNumber());
                    }
                    if (user.getLocation() != null) {
                        binding.etReqLocation.setText(user.getLocation());
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbRequestLoading.setVisibility(View.GONE);
            }
        });
    }

    private void handleSubmitRequest() {
        String newMobile = this.binding.etReqMobile.getText() != null ? this.binding.etReqMobile.getText().toString().trim() : "";
        String newLocation = this.binding.etReqLocation.getText() != null ? this.binding.etReqLocation.getText().toString().trim() : "";
        String reason = this.binding.etReqReason.getText() != null ? this.binding.etReqReason.getText().toString().trim() : "";

        if (newMobile.isEmpty()) {
            this.binding.tilReqMobile.setError("Mobile number is required");
            return;
        }
        this.binding.tilReqMobile.setError(null);

        if (reason.length() < 5) {
            this.binding.tilReqReason.setError("Please provide a reason with at least 5 characters");
            return;
        }
        this.binding.tilReqReason.setError(null);

        setLoading(true);
        this.binding.tvRequestError.setVisibility(View.GONE);

        this.studentRepository.submitProfileRequest(newMobile, newLocation, reason, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                setLoading(false);
                Toast.makeText(ProfileChangeRequestActivity.this, message != null ? message : "Profile change request submitted for review.", Toast.LENGTH_LONG).show();
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                setLoading(false);
                binding.tvRequestError.setText(message != null ? message : "Failed to submit change request.");
                binding.tvRequestError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        this.binding.pbRequestLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        this.binding.btnSubmitProfileRequest.setEnabled(!loading);
    }
}
