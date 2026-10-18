package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.quizora.app.R;
import com.quizora.app.adapters.AdminComplaintAdapter;
import com.quizora.app.databinding.ActivityAdminComplaintsBinding;
import com.quizora.app.models.ComplaintModel;
import com.quizora.app.repository.SupportRepository;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminComplaintsActivity extends AppCompatActivity {

    private ActivityAdminComplaintsBinding binding;
    private SupportRepository supportRepository;
    private AdminComplaintAdapter adapter;
    private String currentStatus = "ALL";
    private String currentSearch = "";
    private final Gson gson = new Gson();
    private final List<ComplaintModel> allComplaints = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminComplaintsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);

        binding.toolbarAdminComplaints.setNavigationOnClickListener(v -> finish());

        adapter = new AdminComplaintAdapter(complaint -> {
            Intent intent = new Intent(AdminComplaintsActivity.this, AdminComplaintDetailsActivity.class);
            intent.putExtra("complaint", complaint);
            intent.putExtra("complaint_id", complaint.getId());
            startActivity(intent);
        });

        binding.rvAdminComplaints.setLayoutManager(new LinearLayoutManager(this));
        binding.rvAdminComplaints.setAdapter(adapter);

        binding.chipGroupAdminStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipAdminPending) {
                currentStatus = "PENDING";
            } else if (id == R.id.chipAdminInReview) {
                currentStatus = "IN_REVIEW";
            } else if (id == R.id.chipAdminResolved) {
                currentStatus = "RESOLVED";
            } else if (id == R.id.chipAdminClosed) {
                currentStatus = "CLOSED";
            } else {
                currentStatus = "ALL";
            }
            loadComplaints();
        });

        binding.etSearchAdminComplaints.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearch = s != null ? s.toString().trim() : "";
                filterLocalComplaints();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadComplaints();
    }

    private void loadComplaints() {
        binding.pbAdminComplaints.setVisibility(View.VISIBLE);
        binding.layoutAdminComplaintsEmpty.setVisibility(View.GONE);

        supportRepository.getAdminComplaints(currentStatus, "ALL", currentSearch, new SupportRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbAdminComplaints.setVisibility(View.GONE);
                allComplaints.clear();

                if (data != null && data.containsKey("complaints")) {
                    Type listType = new TypeToken<List<ComplaintModel>>() {}.getType();
                    List<ComplaintModel> list = gson.fromJson(gson.toJson(data.get("complaints")), listType);
                    if (list != null) {
                        allComplaints.addAll(list);
                    }
                }

                filterLocalComplaints();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAdminComplaints.setVisibility(View.GONE);
                Toast.makeText(AdminComplaintsActivity.this, message != null ? message : "Failed to load complaints", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterLocalComplaints() {
        List<ComplaintModel> filtered = new ArrayList<>();
        String query = currentSearch.toLowerCase();

        for (ComplaintModel c : allComplaints) {
            boolean matchesSearch = query.isEmpty()
                    || c.getComplaintCode().toLowerCase().contains(query)
                    || c.getTitle().toLowerCase().contains(query)
                    || c.getStudentFullName().toLowerCase().contains(query)
                    || c.getStudentEmail().toLowerCase().contains(query);

            if (matchesSearch) {
                filtered.add(c);
            }
        }

        adapter.setComplaints(filtered);
        binding.layoutAdminComplaintsEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
