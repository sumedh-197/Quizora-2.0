package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.adapters.StudentComplaintAdapter;
import com.quizora.app.databinding.ActivityStudentComplaintsBinding;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.util.ArrayList;
import java.util.List;

public class StudentComplaintsActivity extends AppCompatActivity {

    private ActivityStudentComplaintsBinding binding;
    private SupportRepository supportRepository;
    private StudentComplaintAdapter adapter;
    private String currentStatusFilter = null;
    private final List<ComplaintModel> allComplaints = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentComplaintsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarComplaints.setNavigationOnClickListener(v -> finish());

        adapter = new StudentComplaintAdapter(complaint -> {
            Intent intent = new Intent(StudentComplaintsActivity.this, StudentComplaintDetailsActivity.class);
            intent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT, complaint);
            intent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT_ID, complaint.getId());
            startActivity(intent);
        });

        binding.rvComplaints.setLayoutManager(new LinearLayoutManager(this));
        binding.rvComplaints.setAdapter(adapter);

        binding.btnRetryComplaints.setOnClickListener(v -> loadComplaints());
        binding.btnEmptyRaiseComplaint.setOnClickListener(v -> openRaiseComplaint());
        binding.fabRaiseComplaint.setOnClickListener(v -> openRaiseComplaint());

        binding.chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipPending) {
                currentStatusFilter = "PENDING";
            } else if (id == R.id.chipInReview) {
                currentStatusFilter = "IN_REVIEW";
            } else if (id == R.id.chipResolved) {
                currentStatusFilter = "RESOLVED";
            } else {
                currentStatusFilter = null;
            }
            applyFilter();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadComplaints();
    }

    private void openRaiseComplaint() {
        Intent intent = new Intent(this, RaiseComplaintActivity.class);
        startActivity(intent);
    }

    private void loadComplaints() {
        binding.pbComplaintsLoading.setVisibility(View.VISIBLE);
        binding.errorViewComplaints.setVisibility(View.GONE);
        binding.emptyViewComplaints.setVisibility(View.GONE);
        binding.rvComplaints.setVisibility(View.GONE);

        supportRepository.getComplaints(null, null, new SupportRepository.ApiCallback<List<ComplaintModel>>() {
            @Override
            public void onSuccess(List<ComplaintModel> data, String message) {
                binding.pbComplaintsLoading.setVisibility(View.GONE);
                allComplaints.clear();
                if (data != null) {
                    allComplaints.addAll(data);
                }
                applyFilter();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbComplaintsLoading.setVisibility(View.GONE);
                binding.rvComplaints.setVisibility(View.GONE);
                binding.emptyViewComplaints.setVisibility(View.GONE);
                binding.errorViewComplaints.setVisibility(View.VISIBLE);
                binding.tvErrorMessage.setText(message != null ? message : "Unable to load complaints");
            }
        });
    }

    private void applyFilter() {
        List<ComplaintModel> filtered = new ArrayList<>();
        if (currentStatusFilter == null) {
            filtered.addAll(allComplaints);
        } else {
            for (ComplaintModel item : allComplaints) {
                if (currentStatusFilter.equalsIgnoreCase(item.getStatus())) {
                    filtered.add(item);
                }
            }
        }

        if (filtered.isEmpty()) {
            binding.rvComplaints.setVisibility(View.GONE);
            binding.emptyViewComplaints.setVisibility(View.VISIBLE);
        } else {
            binding.emptyViewComplaints.setVisibility(View.GONE);
            binding.rvComplaints.setVisibility(View.VISIBLE);
            adapter.setComplaints(filtered);
        }
    }
}
