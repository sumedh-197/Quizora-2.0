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

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminFeedbackBinding;
import com.quizora.app.databinding.ItemAdminFeedbackBinding;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AdminFeedbackActivity extends AppCompatActivity {

    private ActivityAdminFeedbackBinding binding;
    private AdminRepository adminRepository;
    private final List<Map<String, Object>> feedbackList = new ArrayList<>();
    private FeedbackAdapter adapter;
    private String currentFilter = null; // null for All

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminFeedbackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        binding.toolbarFeedback.setNavigationOnClickListener(v -> finish());

        adapter = new FeedbackAdapter();
        binding.rvFeedback.setLayoutManager(new LinearLayoutManager(this));
        binding.rvFeedback.setAdapter(adapter);

        binding.btnFeedbackFilterAll.setOnClickListener(v -> setFilter(null));
        binding.btnFeedbackFilterNew.setOnClickListener(v -> setFilter("NEW"));
        binding.btnFeedbackFilterReviewed.setOnClickListener(v -> setFilter("REVIEWED"));
        binding.btnFeedbackFilterResolved.setOnClickListener(v -> setFilter("RESOLVED"));

        updateFilterButtons();
        loadFeedback();
    }

    private void setFilter(String filter) {
        currentFilter = filter;
        updateFilterButtons();
        loadFeedback();
    }

    private void updateFilterButtons() {
        binding.btnFeedbackFilterAll.setStrokeColorResource(currentFilter == null ? R.color.brand_primary : R.color.border_light);
        binding.btnFeedbackFilterNew.setStrokeColorResource("NEW".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnFeedbackFilterReviewed.setStrokeColorResource("REVIEWED".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
        binding.btnFeedbackFilterResolved.setStrokeColorResource("RESOLVED".equals(currentFilter) ? R.color.brand_primary : R.color.border_light);
    }

    private void loadFeedback() {
        binding.pbFeedbackLoading.setVisibility(View.VISIBLE);
        binding.layoutEmptyFeedback.setVisibility(View.GONE);
        binding.rvFeedback.setVisibility(View.GONE);

        adminRepository.getFeedback(currentFilter, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                feedbackList.clear();

                if (data != null && data.containsKey("feedbacks")) {
                    Object obj = data.get("feedbacks");
                    if (obj instanceof List) {
                        for (Object o : (List<?>) obj) {
                            if (o instanceof Map) {
                                feedbackList.add((Map<String, Object>) o);
                            }
                        }
                    }
                }

                adapter.notifyDataSetChanged();

                if (feedbackList.isEmpty()) {
                    binding.layoutEmptyFeedback.setVisibility(View.VISIBLE);
                    binding.rvFeedback.setVisibility(View.GONE);
                } else {
                    binding.layoutEmptyFeedback.setVisibility(View.GONE);
                    binding.rvFeedback.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                if (feedbackList.isEmpty()) {
                    binding.layoutEmptyFeedback.setVisibility(View.VISIBLE);
                    binding.tvEmptyFeedbackSubtitle.setText(message != null ? message : "Failed to load feedback.");
                }
                Toast.makeText(AdminFeedbackActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFeedbackDetail(Map<String, Object> item) {
        String firstName = item.get("first_name") != null ? String.valueOf(item.get("first_name")) : "";
        String lastName = item.get("last_name") != null ? String.valueOf(item.get("last_name")) : "";
        String name = (firstName + " " + lastName).trim();
        if (name.isEmpty()) name = "Student";

        String email = item.get("email") != null ? String.valueOf(item.get("email")) : "N/A";
        String className = item.get("class_name") != null ? String.valueOf(item.get("class_name")) : "Unassigned Class";
        String category = item.get("category") != null ? String.valueOf(item.get("category")) : "General";
        String message = item.get("message") != null ? String.valueOf(item.get("message")) : "";
        String status = item.get("status") != null ? String.valueOf(item.get("status")) : "NEW";
        String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";
        String resolvedDate = item.get("resolved_at") != null ? String.valueOf(item.get("resolved_at")) : "";
        String reply = item.get("admin_reply") != null ? String.valueOf(item.get("admin_reply")) : "";

        int rating = 0;
        if (item.get("rating") instanceof Number) {
            rating = ((Number) item.get("rating")).intValue();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Student: ").append(name).append("\n");
        sb.append("Email: ").append(email).append("\n");
        sb.append("Class: ").append(className).append("\n");
        sb.append("Category: ").append(category).append("\n");
        if (rating > 0) {
            sb.append("Rating: ").append(rating).append("/5 ★\n");
        }
        sb.append("Status: ").append(status).append("\n");
        sb.append("Submitted: ").append(date).append("\n");
        if (!resolvedDate.isEmpty() && !"null".equalsIgnoreCase(resolvedDate)) {
            sb.append("Resolved: ").append(resolvedDate).append("\n");
        }
        sb.append("\nFeedback Message:\n").append(message).append("\n");

        if (!reply.isEmpty() && !"null".equalsIgnoreCase(reply)) {
            sb.append("\nAdmin Reply:\n").append(reply).append("\n");
        }

        boolean isResolved = "RESOLVED".equalsIgnoreCase(status);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle("Feedback Details")
                .setMessage(sb.toString().trim())
                .setNegativeButton("Close", null);

        if (!isResolved) {
            builder.setPositiveButton("Reply & Resolve", (dialog, which) -> promptResolve(item));
        }

        builder.show();
    }

    private void promptResolve(Map<String, Object> item) {
        int feedbackId = 0;
        if (item.get("id") instanceof Number) {
            feedbackId = ((Number) item.get("id")).intValue();
        }

        final EditText etReply = new EditText(this);
        etReply.setHint("Admin response / resolution notes (optional)");
        etReply.setMinLines(3);

        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(padding, padding / 2, padding, 0);
        container.addView(etReply);

        final int finalFeedbackId = feedbackId;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Resolve Feedback")
                .setMessage("Mark this feedback as resolved and optionally send a response:")
                .setView(container)
                .setPositiveButton("Resolve", (dialog, which) -> {
                    String reply = etReply.getText() != null ? etReply.getText().toString().trim() : "";
                    executeResolve(finalFeedbackId, reply);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executeResolve(int feedbackId, String reply) {
        binding.pbFeedbackLoading.setVisibility(View.VISIBLE);
        adminRepository.resolveFeedback(feedbackId, reply, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                Toast.makeText(AdminFeedbackActivity.this, "Feedback resolved successfully.", Toast.LENGTH_SHORT).show();
                loadFeedback();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbFeedbackLoading.setVisibility(View.GONE);
                Toast.makeText(AdminFeedbackActivity.this, "Failed to resolve: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private class FeedbackAdapter extends RecyclerView.Adapter<FeedbackAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemAdminFeedbackBinding itemBinding = ItemAdminFeedbackBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolder(itemBinding);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Map<String, Object> item = feedbackList.get(position);

            String firstName = item.get("first_name") != null ? String.valueOf(item.get("first_name")) : "";
            String lastName = item.get("last_name") != null ? String.valueOf(item.get("last_name")) : "";
            String name = (firstName + " " + lastName).trim();
            if (name.isEmpty()) name = "Student";

            String email = item.get("email") != null ? String.valueOf(item.get("email")) : "";
            String className = item.get("class_name") != null ? String.valueOf(item.get("class_name")) : "";
            String category = item.get("category") != null ? String.valueOf(item.get("category")) : "General";
            String message = item.get("message") != null ? String.valueOf(item.get("message")) : "";
            String status = item.get("status") != null ? String.valueOf(item.get("status")) : "NEW";
            String date = item.get("created_at") != null ? String.valueOf(item.get("created_at")) : "";
            String reply = item.get("admin_reply") != null ? String.valueOf(item.get("admin_reply")) : "";

            int rating = 0;
            if (item.get("rating") instanceof Number) {
                rating = ((Number) item.get("rating")).intValue();
            }

            holder.binding.tvFeedbackStudentName.setText(name);
            holder.binding.tvFeedbackStudentEmail.setText(email + (!className.isEmpty() ? " • " + className : ""));
            holder.binding.tvFeedbackCategory.setText(category);

            if (rating > 0) {
                holder.binding.tvFeedbackRating.setText(rating + "/5 ★");
                holder.binding.tvFeedbackRating.setVisibility(View.VISIBLE);
            } else {
                holder.binding.tvFeedbackRating.setVisibility(View.GONE);
            }

            holder.binding.tvFeedbackDate.setText(date);
            holder.binding.tvFeedbackMessagePreview.setText(message);

            // Status badge
            holder.binding.tvFeedbackStatusBadge.setText(status);
            if ("RESOLVED".equalsIgnoreCase(status)) {
                holder.binding.tvFeedbackStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                holder.binding.tvFeedbackStatusBadge.setTextColor(getResources().getColor(R.color.status_success));
            } else if ("REVIEWED".equalsIgnoreCase(status)) {
                holder.binding.tvFeedbackStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
                holder.binding.tvFeedbackStatusBadge.setTextColor(getResources().getColor(R.color.brand_primary));
            } else {
                holder.binding.tvFeedbackStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                holder.binding.tvFeedbackStatusBadge.setTextColor(getResources().getColor(R.color.status_warning));
            }

            if (!reply.isEmpty() && !"null".equalsIgnoreCase(reply)) {
                holder.binding.tvFeedbackAdminReply.setVisibility(View.VISIBLE);
                holder.binding.tvFeedbackAdminReply.setText("Reply: " + reply);
            } else {
                holder.binding.tvFeedbackAdminReply.setVisibility(View.GONE);
            }

            holder.itemView.setOnClickListener(v -> showFeedbackDetail(item));
        }

        @Override
        public int getItemCount() {
            return feedbackList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final ItemAdminFeedbackBinding binding;

            ViewHolder(ItemAdminFeedbackBinding binding) {
                super(binding.getRoot());
                this.binding = binding;
            }
        }
    }
}
