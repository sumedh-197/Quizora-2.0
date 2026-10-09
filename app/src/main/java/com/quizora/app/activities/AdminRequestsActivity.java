package com.quizora.app.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminRequestsBinding;
import com.quizora.app.databinding.ItemAdminRequestBinding;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminRequestsActivity extends AppCompatActivity {

    private ActivityAdminRequestsBinding binding;
    private AdminRepository adminRepository;
    private final List<Map<String, Object>> requestsList = new ArrayList<>();
    private RequestsAdapter adapter;
    private String currentFilter = "PENDING";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminRequestsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        binding.toolbarRequests.setNavigationOnClickListener(v -> finish());

        adapter = new RequestsAdapter();
        binding.rvRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRequests.setAdapter(adapter);

        binding.btnReqFilterPending.setOnClickListener(v -> setFilter("PENDING"));
        binding.btnReqFilterApproved.setOnClickListener(v -> setFilter("APPROVED"));
        binding.btnReqFilterRejected.setOnClickListener(v -> setFilter("REJECTED"));
        binding.btnReqFilterAll.setOnClickListener(v -> setFilter("ALL"));

        updateFilterButtons();
        loadRequests();
    }

    private void setFilter(String filter) {
        currentFilter = filter;
        updateFilterButtons();
        loadRequests();
    }

    private void updateFilterButtons() {
        int activeStroke = getResources().getColor(R.color.brand_primary);
        int inactiveStroke = getResources().getColor(R.color.border_light);

        binding.btnReqFilterPending.setStrokeColorResource("PENDING".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnReqFilterApproved.setStrokeColorResource("APPROVED".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnReqFilterRejected.setStrokeColorResource("REJECTED".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnReqFilterAll.setStrokeColorResource("ALL".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
    }

    private void loadRequests() {
        binding.pbRequestsLoading.setVisibility(View.VISIBLE);
        binding.layoutEmptyRequests.setVisibility(View.GONE);
        binding.rvRequests.setVisibility(View.GONE);

        adminRepository.getAdminRequests(currentFilter, "ALL", new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);
                requestsList.clear();

                if (data != null && data.containsKey("requests")) {
                    Object obj = data.get("requests");
                    if (obj instanceof List) {
                        for (Object o : (List<?>) obj) {
                            if (o instanceof Map) {
                                requestsList.add((Map<String, Object>) o);
                            }
                        }
                    }
                }

                adapter.notifyDataSetChanged();

                if (requestsList.isEmpty()) {
                    binding.layoutEmptyRequests.setVisibility(View.VISIBLE);
                    binding.rvRequests.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyRequests.setVisibility(View.GONE);
                    binding.rvRequests.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);
                if (requestsList.isEmpty()) {
                    binding.layoutEmptyRequests.setVisibility(View.VISIBLE);
                    binding.tvEmptyRequestsSubtitle.setText(message != null ? message : "Failed to load requests.");
                }
                Toast.makeText(AdminRequestsActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showRequestDetails(Map<String, Object> item) {
        String name = String.valueOf(item.get("student_name"));
        String email = String.valueOf(item.get("student_email"));
        String currentClass = item.get("current_class") != null ? String.valueOf(item.get("current_class")) : "N/A";
        String type = item.get("request_type_label") != null ? String.valueOf(item.get("request_type_label")) : "Request";
        String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";
        String status = item.get("status") != null ? String.valueOf(item.get("status")) : "PENDING";
        String summary = item.get("summary") != null ? String.valueOf(item.get("summary")) : "";
        String reason = item.get("reason") != null ? String.valueOf(item.get("reason")) : "";
        String remarks = item.get("admin_remarks") != null ? String.valueOf(item.get("admin_remarks")) : "";

        StringBuilder sb = new StringBuilder();
        sb.append("Student: ").append(name).append("\n");
        sb.append("Email: ").append(email).append("\n");
        sb.append("Class: ").append(currentClass).append("\n");
        sb.append("Type: ").append(type).append("\n");
        sb.append("Status: ").append(status).append("\n");
        sb.append("Submitted: ").append(date).append("\n\n");
        sb.append("Summary:\n").append(summary).append("\n\n");

        if (!reason.isEmpty()) {
            sb.append("Reason:\n").append(reason).append("\n\n");
        }

        if (!remarks.isEmpty() && !"null".equalsIgnoreCase(remarks)) {
            sb.append("Admin Remarks:\n").append(remarks).append("\n\n");
        }

        boolean isPending = "PENDING".equalsIgnoreCase(status);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(type + " Details")
                .setMessage(sb.toString().trim())
                .setNegativeButton("Close", null);

        if (isPending) {
            builder.setPositiveButton("Approve", (dialog, which) -> confirmApprove(item))
                   .setNeutralButton("Reject", (dialog, which) -> promptReject(item));
        }

        builder.show();
    }

    private void confirmApprove(Map<String, Object> item) {
        String name = String.valueOf(item.get("student_name"));
        String type = String.valueOf(item.get("request_type_label"));

        new MaterialAlertDialogBuilder(this)
                .setTitle("Approve " + type)
                .setMessage("Are you sure you want to approve this " + type.toLowerCase() + " for " + name + "?")
                .setPositiveButton("Approve", (dialog, which) -> executeReview(item, "APPROVE", null))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void promptReject(Map<String, Object> item) {
        String name = String.valueOf(item.get("student_name"));
        String type = String.valueOf(item.get("request_type_label"));

        final EditText etReason = new EditText(this);
        etReason.setHint("Rejection reason (required)");
        etReason.setMinLines(2);

        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padding, padding / 2, padding, 0);
        container.addView(etReason);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject " + type)
                .setMessage("Provide a reason for rejecting " + name + "'s " + type.toLowerCase() + ":")
                .setView(container)
                .setPositiveButton("Reject", (dialog, which) -> {
                    String reason = etReason.getText() != null ? etReason.getText().toString().trim() : "";
                    if (reason.isEmpty()) {
                        Toast.makeText(AdminRequestsActivity.this, "Rejection reason is required.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    executeReview(item, "REJECT", reason);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeReview(Map<String, Object> item, String action, String remarks) {
        int id = 0;
        if (item.get("id") instanceof Number) {
            id = ((Number) item.get("id")).intValue();
        }
        String type = item.get("request_type") != null ? String.valueOf(item.get("request_type")) : "PROFILE_CHANGE";

        binding.pbRequestsLoading.setVisibility(View.VISIBLE);

        adminRepository.reviewAdminRequest(id, type, action, remarks, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminRequestsActivity.this, message != null ? message : "Request updated.", Toast.LENGTH_SHORT).show();
                loadRequests();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbRequestsLoading.setVisibility(View.GONE);
                Toast.makeText(AdminRequestsActivity.this, "Error: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class RequestsAdapter extends RecyclerView.Adapter<RequestsAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAdminRequestBinding itemBinding = ItemAdminRequestBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = requestsList.get(position);

            String name = String.valueOf(item.get("student_name"));
            String email = String.valueOf(item.get("student_email"));
            String currentClass = item.get("current_class") != null ? String.valueOf(item.get("current_class")) : "";
            String type = item.get("request_type_label") != null ? String.valueOf(item.get("request_type_label")) : "Request";
            String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";
            String status = item.get("status") != null ? String.valueOf(item.get("status")) : "PENDING";
            String summary = item.get("summary") != null ? String.valueOf(item.get("summary")) : "";
            String reason = item.get("reason") != null ? String.valueOf(item.get("reason")) : "";
            String remarks = item.get("admin_remarks") != null ? String.valueOf(item.get("admin_remarks")) : "";

            holder.binding.tvReqStudentName.setText(name);
            holder.binding.tvReqStudentEmail.setText(email + (!currentClass.isEmpty() ? " • " + currentClass : ""));
            holder.binding.tvReqTypeBadge.setText(type);
            holder.binding.tvReqSubmittedDate.setText("Submitted: " + date);
            holder.binding.tvReqSummary.setText(summary);

            if (!reason.isEmpty()) {
                holder.binding.tvReqReason.setText("Note: " + reason);
                holder.binding.tvReqReason.setVisibility(View.VISIBLE);
            } else {
                holder.binding.tvReqReason.setVisibility(View.GONE);
            }

            // Status badge styling
            holder.binding.tvReqStatusBadge.setText(status);
            if ("APPROVED".equalsIgnoreCase(status)) {
                holder.binding.tvReqStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                holder.binding.tvReqStatusBadge.setTextColor(getResources().getColor(R.color.status_success));
            } else if ("REJECTED".equalsIgnoreCase(status)) {
                holder.binding.tvReqStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                holder.binding.tvReqStatusBadge.setTextColor(getResources().getColor(R.color.status_danger));
            } else {
                holder.binding.tvReqStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                holder.binding.tvReqStatusBadge.setTextColor(getResources().getColor(R.color.status_warning));
            }

            if ("REJECTED".equalsIgnoreCase(status) && !remarks.isEmpty() && !"null".equalsIgnoreCase(remarks)) {
                holder.binding.tvReqAdminNotes.setVisibility(View.VISIBLE);
                holder.binding.tvReqAdminNotes.setText("Rejection Reason: " + remarks);
            } else {
                holder.binding.tvReqAdminNotes.setVisibility(View.GONE);
            }

            boolean isPending = "PENDING".equalsIgnoreCase(status);
            holder.binding.layoutReqActions.setVisibility(isPending ? View.VISIBLE : View.GONE);

            holder.binding.btnApproveRequest.setOnClickListener(v -> confirmApprove(item));
            holder.binding.btnRejectRequest.setOnClickListener(v -> promptReject(item));

            holder.itemView.setOnClickListener(v -> showRequestDetails(item));
        }

        @Override
        public int getItemCount() {
            return requestsList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminRequestBinding binding;

            ViewHolder(ItemAdminRequestBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
