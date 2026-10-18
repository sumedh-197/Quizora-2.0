package com.quizora.app.activities;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.adapters.ComplaintThreadAdapter;
import com.quizora.app.databinding.ActivityStudentComplaintDetailsBinding;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StudentComplaintDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_COMPLAINT = "extra_complaint";
    public static final String EXTRA_COMPLAINT_ID = "extra_complaint_id";

    private ActivityStudentComplaintDetailsBinding binding;
    private SupportRepository supportRepository;
    private ComplaintThreadAdapter threadAdapter;
    private ComplaintModel complaint;
    private int complaintId = 0;
    private final Gson gson = new Gson();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentComplaintDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarComplaintDetails.setNavigationOnClickListener(v -> finish());

        threadAdapter = new ComplaintThreadAdapter();
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvComplaintMessages.setLayoutManager(lm);
        binding.rvComplaintMessages.setAdapter(threadAdapter);

        if (getIntent().hasExtra(EXTRA_COMPLAINT)) {
            complaint = (ComplaintModel) getIntent().getSerializableExtra(EXTRA_COMPLAINT);
            if (complaint != null) {
                complaintId = complaint.getId();
                populateHeader(complaint);
            }
        } else if (getIntent().hasExtra(EXTRA_COMPLAINT_ID)) {
            complaintId = getIntent().getIntExtra(EXTRA_COMPLAINT_ID, 0);
        }

        binding.btnSendReply.setOnClickListener(v -> sendReply());

        loadDetails();
    }

    private void populateHeader(ComplaintModel item) {
        binding.tvDetailCode.setText(item.getComplaintCode());
        binding.tvDetailTitle.setText(item.getTitle());
        binding.tvDetailCategory.setText("Category: " + item.getCategory().replace('_', ' ') + " • " + item.getCreatedAt());
        binding.tvDetailDescription.setText(item.getDescription());

        String status = item.getStatus();
        binding.tvDetailStatus.setText(status);
        if ("PENDING".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#F59E0B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
        } else if ("IN_REVIEW".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#3B82F6"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#10B981"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
        } else {
            binding.tvDetailStatus.getBackground().setTint(Color.parseColor("#64748B"));
            binding.tvDetailStatus.setTextColor(Color.WHITE);
        }

        if (item.getResolutionNotes() != null && !item.getResolutionNotes().trim().isEmpty()) {
            binding.tvDetailResolution.setVisibility(View.VISIBLE);
            binding.tvDetailResolution.setText("Resolution: " + item.getResolutionNotes());
        } else {
            binding.tvDetailResolution.setVisibility(View.GONE);
        }
    }

    private void loadDetails() {
        if (complaintId <= 0) {
            Toast.makeText(this, "Invalid ticket ID", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.pbDetailsLoading.setVisibility(View.VISIBLE);

        supportRepository.getComplaintDetails(complaintId, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbDetailsLoading.setVisibility(View.GONE);
                binding.layoutDetailsContent.setVisibility(View.VISIBLE);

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
                            if (!msgList.isEmpty()) {
                                binding.rvComplaintMessages.scrollToPosition(msgList.size() - 1);
                            }
                        }
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbDetailsLoading.setVisibility(View.GONE);
                Toast.makeText(StudentComplaintDetailsActivity.this, message != null ? message : "Failed to load details", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendReply() {
        String msg = binding.etReplyMessage.getText().toString().trim();
        if (msg.isEmpty()) {
            return;
        }

        binding.btnSendReply.setEnabled(false);
        supportRepository.replyToComplaint(complaintId, msg, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.btnSendReply.setEnabled(true);
                binding.etReplyMessage.setText("");
                Toast.makeText(StudentComplaintDetailsActivity.this, "Reply posted", Toast.LENGTH_SHORT).show();
                loadDetails();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.btnSendReply.setEnabled(true);
                Toast.makeText(StudentComplaintDetailsActivity.this, message != null ? message : "Failed to send reply", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
