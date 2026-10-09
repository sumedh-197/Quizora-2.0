package com.quizora.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemAssessmentResultCardBinding;
import com.quizora.app.models.AdminTestModel;

import java.util.ArrayList;
import java.util.List;

public class AdminAssessmentResultAdapter extends RecyclerView.Adapter<AdminAssessmentResultAdapter.ViewHolder> {

    public interface OnTestClickListener {
        void onTestClick(AdminTestModel test);
    }

    private final List<AdminTestModel> allItems = new ArrayList<>();
    private final List<AdminTestModel> filteredItems = new ArrayList<>();
    private final OnTestClickListener listener;

    public AdminAssessmentResultAdapter(OnTestClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AdminTestModel> items) {
        allItems.clear();
        if (items != null) {
            allItems.addAll(items);
        }
        applyFilter("", "ALL");
    }

    public void applyFilter(String query, String statusFilter) {
        filteredItems.clear();
        String q = query != null ? query.trim().toLowerCase() : "";
        String filter = statusFilter != null ? statusFilter.toUpperCase() : "ALL";

        for (AdminTestModel t : allItems) {
            boolean matchesSearch = q.isEmpty()
                    || (t.getTitle() != null && t.getTitle().toLowerCase().contains(q))
                    || (t.getSubject() != null && t.getSubject().toLowerCase().contains(q));

            boolean matchesStatus = "ALL".equals(filter);
            if (!matchesStatus) {
                String testStatus = t.getStatus() != null ? t.getStatus().toUpperCase() : "DRAFT";
                if ("COMPLETED".equals(filter)) {
                    matchesStatus = "COMPLETED".equals(testStatus) || "ARCHIVED".equals(testStatus);
                } else if ("ACTIVE".equals(filter)) {
                    matchesStatus = "LIVE".equals(testStatus) || "ACTIVE".equals(testStatus) || "PUBLISHED".equals(testStatus);
                } else if ("SCHEDULED".equals(filter)) {
                    matchesStatus = "SCHEDULED".equals(testStatus) || ("PUBLISHED".equals(testStatus) && !"LIVE".equals(testStatus) && !"COMPLETED".equals(testStatus));
                } else if ("DRAFT".equals(filter)) {
                    matchesStatus = "DRAFT".equals(testStatus);
                }
            }

            if (matchesSearch && matchesStatus) {
                filteredItems.add(t);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAssessmentResultCardBinding binding = ItemAssessmentResultCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdminTestModel test = filteredItems.get(position);
        holder.bind(test, listener);
    }

    @Override
    public int getItemCount() {
        return filteredItems.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAssessmentResultCardBinding binding;

        public ViewHolder(ItemAssessmentResultCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(AdminTestModel test, OnTestClickListener listener) {
            Context context = itemView.getContext();

            binding.tvTestCardTitle.setText(test.getTitle() != null ? test.getTitle() : "Untitled Assessment");
            binding.tvTestCardSubject.setText(test.getSubject() != null && !test.getSubject().isEmpty() ? test.getSubject() : "General Assessment");

            // Status Badge
            String status = test.getStatus() != null ? test.getStatus().toUpperCase() : "DRAFT";
            binding.tvTestCardStatusBadge.setText(status);
            if ("COMPLETED".equals(status)) {
                binding.tvTestCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                binding.tvTestCardStatusBadge.setTextColor(context.getResources().getColor(R.color.status_success));
            } else if ("LIVE".equals(status) || "ACTIVE".equals(status)) {
                binding.tvTestCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                binding.tvTestCardStatusBadge.setTextColor(context.getResources().getColor(R.color.status_warning));
            } else if ("PUBLISHED".equals(status)) {
                binding.tvTestCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
                binding.tvTestCardStatusBadge.setTextColor(context.getResources().getColor(R.color.brand_primary));
            } else {
                binding.tvTestCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                binding.tvTestCardStatusBadge.setTextColor(context.getResources().getColor(R.color.text_secondary));
            }

            // Results Publication Badge
            if (test.isResultPublished()) {
                binding.tvTestCardPublishBadge.setVisibility(View.VISIBLE);
                binding.tvTestCardPublishBadge.setText("Results Released");
                binding.tvTestCardPublishBadge.setBackgroundResource(R.drawable.bg_badge_success);
                binding.tvTestCardPublishBadge.setTextColor(context.getResources().getColor(R.color.status_success));
            } else {
                binding.tvTestCardPublishBadge.setVisibility(View.VISIBLE);
                binding.tvTestCardPublishBadge.setText("Results Hidden");
                binding.tvTestCardPublishBadge.setBackgroundResource(R.drawable.bg_badge_info);
                binding.tvTestCardPublishBadge.setTextColor(context.getResources().getColor(R.color.brand_primary));
            }

            // Schedule / Date
            String start = test.getStartTime() != null ? test.getStartTime() : "";
            String end = test.getEndTime() != null ? test.getEndTime() : "";
            if (!start.isEmpty() || !end.isEmpty()) {
                binding.layoutTestCardSchedule.setVisibility(View.VISIBLE);
                if (!start.isEmpty() && !end.isEmpty()) {
                    binding.tvTestCardSchedule.setText(start + " — " + end);
                } else if (!start.isEmpty()) {
                    binding.tvTestCardSchedule.setText("Starts: " + start);
                } else {
                    binding.tvTestCardSchedule.setText("Ends: " + end);
                }
            } else {
                binding.layoutTestCardSchedule.setVisibility(View.GONE);
            }

            // Metrics
            int assigned = test.getAssignedStudentCount();
            int completed = test.getCompletedCount();
            int inProgress = test.getInProgressCount();
            int notAttempted = test.getNotAttemptedCount();
            if (notAttempted == 0 && assigned > (completed + inProgress)) {
                notAttempted = assigned - (completed + inProgress);
            }

            binding.tvTestCardAssignedCount.setText(String.valueOf(assigned));
            binding.tvTestCardCompletedCount.setText(String.valueOf(completed));
            binding.tvTestCardInProgressCount.setText(String.valueOf(inProgress));
            binding.tvTestCardNotAttemptedCount.setText(String.valueOf(notAttempted));

            int qCount = test.getQuestionCount();
            double totalMarks = test.getTotalMarks();
            binding.tvTestCardQuestionsMarks.setText(
                    qCount + (qCount == 1 ? " Question" : " Questions") + " • " + (int) totalMarks + " Marks"
            );

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTestClick(test);
                }
            });
        }
    }
}
