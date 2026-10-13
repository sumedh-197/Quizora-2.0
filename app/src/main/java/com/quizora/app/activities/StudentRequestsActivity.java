package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.adapters.StudentRequestsAdapter;
import com.quizora.app.databinding.ActivityStudentRequestsBinding;
import com.quizora.app.models.ProfileRequestModel;
import com.quizora.app.repository.StudentRepository;

import java.util.List;

public class StudentRequestsActivity extends AppCompatActivity {

    private ActivityStudentRequestsBinding binding;
    private StudentRepository studentRepository;
    private StudentRequestsAdapter adapter;
    private boolean isFirstResume = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentRequestsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        studentRepository = new StudentRepository(this);

        binding.toolbarStudentRequests.setNavigationOnClickListener(v -> finish());

        adapter = new StudentRequestsAdapter(this::showRequestDetails);
        binding.rvStudentRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvStudentRequests.setAdapter(adapter);

        binding.btnRetryRequests.setOnClickListener(v -> loadRequests());
        binding.btnEmptyNewRequest.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentEditProfileActivity.class));
        });

        isFirstResume = true;
        loadRequests();
    }

    private void loadRequests() {
        binding.pbRequestsLoading.setVisibility(View.VISIBLE);
        binding.errorViewRequests.setVisibility(View.GONE);
        binding.emptyViewRequests.setVisibility(View.GONE);
        binding.rvStudentRequests.setVisibility(View.GONE);

        studentRepository.getProfileRequests(new StudentRepository.ApiCallback<List<ProfileRequestModel>>() {
            @Override
            public void onSuccess(List<ProfileRequestModel> data, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);

                if (data == null || data.isEmpty()) {
                    binding.emptyViewRequests.setVisibility(View.VISIBLE);
                    binding.rvStudentRequests.setVisibility(View.GONE);
                } else {
                    adapter.setItems(data);
                    binding.emptyViewRequests.setVisibility(View.GONE);
                    binding.rvStudentRequests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);
                binding.rvStudentRequests.setVisibility(View.GONE);
                binding.emptyViewRequests.setVisibility(View.GONE);
                binding.errorViewRequests.setVisibility(View.VISIBLE);
                binding.tvRequestsErrorMessage.setText(message != null ? message : "Unable to load requests.");
            }
        });
    }

    private void showRequestDetails(ProfileRequestModel item) {
        StringBuilder sb = new StringBuilder();
        sb.append("Request Status: ").append(item.getStatus()).append("\n\n");
        sb.append("Requested Changes:\n").append(item.getChangesSummary()).append("\n\n");

        if (item.getReason() != null && !item.getReason().trim().isEmpty()) {
            sb.append("Your Reason:\n").append(item.getReason()).append("\n\n");
        }

        if (item.getAdminRemarks() != null && !item.getAdminRemarks().trim().isEmpty()) {
            sb.append("Administrator Remarks:\n").append(item.getAdminRemarks()).append("\n\n");
        }

        sb.append("Submitted Date: ").append(item.getCreatedAt() != null ? item.getCreatedAt() : "N/A").append("\n");

        if (item.getReviewedAt() != null && !item.getReviewedAt().trim().isEmpty()) {
            sb.append("Decision Date: ").append(item.getReviewedAt());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Profile Change Request #" + item.getId())
                .setMessage(sb.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadRequests();
        }
    }
}
