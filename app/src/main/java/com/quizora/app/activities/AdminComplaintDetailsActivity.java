package com.quizora.app.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.R;
import com.quizora.app.adapters.ComplaintThreadAdapter;
import com.quizora.app.databinding.ActivityAdminComplaintDetailsBinding;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class AdminComplaintDetailsActivity extends AppCompatActivity {

    private ActivityAdminComplaintDetailsBinding binding;
    private SupportRepository supportRepository;
    private ComplaintThreadAdapter threadAdapter;
    private ComplaintModel complaint;
    private int complaintId = 0;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminComplaintDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarAdminComplaintDetails.setNavigationOnClickListener(v -> finish());

        threadAdapter = new ComplaintThreadAdapter();
        LinearLayoutManager lm = new LinearLayoutManager(this);
        binding.rvAdminComplaintMessages.setLayoutManager(lm);
        binding.rvAdminComplaintMessages.setAdapter(threadAdapter);

        if (getIntent().hasExtra("complaint")) {
            complaint = (ComplaintModel) getIntent().getSerializableExtra("complaint");
            if (complaint != null) {
                complaintId = complaint.getId();
                populateHeader(complaint);
            }
        } else if (getIntent().hasExtra("complaint_id")) {
            complaintId = getIntent().getIntExtra("complaint_id", 0);
        }

        binding.btnAdminUpdateStatus.setOnClickListener(v -> showUpdateStatusDialog());
        binding.btnAdminSendReply.setOnClickListener(v -> sendAdminReply());

        loadDetails();
    }

    private void populateHeader(ComplaintModel item) {
        String studentName = item.getStudentFullName();
        if (studentName.isEmpty()) studentName = "Student #" + item.getId();
        binding.tvAdminDetailStudentName.setText(studentName);

        String email = item.getStudentEmail();
        String className = item.getClassName();
        binding.tvAdminDetailStudentMeta.setText((email.isEmpty() ? "No Email" : email) + " • " + (className.isEmpty() ? "No Class" : className));

        binding.tvAdminDetailCode.setText(item.getComplaintCode());
        binding.tvAdminDetailTitle.setText(item.getTitle());
        binding.tvAdminDetailCategory.setText("Category: " + item.getCategory().replace('_', ' ') + " • Created: " + item.getCreatedAt());
        binding.tvAdminDetailDescription.setText(item.getDescription());

        String status = item.getStatus();
        binding.tvAdminDetailStatus.setText(status);

        if ("PENDING".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
        } else if ("IN_REVIEW".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#3B82F6"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
        } else {
            binding.tvAdminDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvAdminDetailStatus.setTextColor(Color.WHITE);
        }

        if (item.getResolutionNotes() != null && !item.getResolutionNotes().trim().isEmpty()) {
            binding.tvAdminResolutionNotes.setText("Resolution: " + item.getResolutionNotes());
        } else {
            binding.tvAdminResolutionNotes.setText("Status: " + status);
        }
    }

    private void loadDetails() {
        if (complaintId <= 0) {
            Toast.makeText(this, "Invalid ticket ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.pbAdminDetailsLoading.setVisibility(View.VISIBLE);

        supportRepository.getComplaintDetails(complaintId, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);

                if (data != null) {
                    if (data.containsKey("complaint")) {
                        ComplaintModel c = gson.fromJson(gson.toJson(data.get("complaint")), ComplaintModel.class);
                        if (c != null) {
                            complaint = c;
                            populateHeader(c);
                        }
                    }

                    if (data.containsKey("messages")) {
                        Type listType = new TypeToken<List<ComplaintMessageModel>>() {}.getType();
                        List<ComplaintMessageModel> msgList = gson.fromJson(gson.toJson(data.get("messages")), listType);
                        if (msgList != null) {
                            threadAdapter.setMessages(msgList);
                        }
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to load details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendAdminReply() {
        String msg = binding.etAdminReplyMessage.getText().toString().trim();
        if (msg.isEmpty()) return;

        binding.btnAdminSendReply.setEnabled(false);
        supportRepository.adminReplyToComplaint(complaintId, msg, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.btnAdminSendReply.setEnabled(true);
                binding.etAdminReplyMessage.setText("");
                Toast.makeText(AdminComplaintDetailsActivity.this, "Reply dispatched to student", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.btnAdminSendReply.setEnabled(true);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to send reply", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUpdateStatusDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_complaint_status, null);
        RadioGroup rgStatus = dialogView.findViewById(R.id.rgComplaintStatus);
        EditText etNotes = dialogView.findViewById(R.id.etResolutionNotes);

        String currentStatus = complaint != null ? complaint.getStatus() : "PENDING";
        if ("PENDING".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusPending);
        } else if ("IN_REVIEW".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusInReview);
        } else if ("RESOLVED".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusResolved);
        } else if ("CLOSED".equalsIgnoreCase(currentStatus)) {
            rgStatus.check(R.id.rbStatusClosed);
        }

        if (complaint != null && complaint.getResolutionNotes() != null) {
            etNotes.setText(complaint.getResolutionNotes());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Update Complaint Status")
                .setView(dialogView)
                .setPositiveButton("Save Status", (dialog, which) -> {
                    int checkedId = rgStatus.getCheckedRadioButtonId();
                    String newStatus = "IN_REVIEW";
                    if (checkedId == R.id.rbStatusPending) newStatus = "PENDING";
                    else if (checkedId == R.id.rbStatusInReview) newStatus = "IN_REVIEW";
                    else if (checkedId == R.id.rbStatusResolved) newStatus = "RESOLVED";
                    else if (checkedId == R.id.rbStatusClosed) newStatus = "CLOSED";

                    String notes = etNotes.getText().toString().trim();
                    applyStatusUpdate(newStatus, notes);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyStatusUpdate(String status, String notes) {
        binding.pbAdminDetailsLoading.setVisibility(View.VISIBLE);
        supportRepository.updateAdminComplaintStatus(complaintId, status, notes, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, "Status updated to " + status, Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintDetailsActivity.this, message != null ? message : "Failed to update status", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
