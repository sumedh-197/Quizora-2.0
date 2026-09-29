package com.quizora.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.adapters.AdminSubmissionAdapter;
import com.quizora.app.databinding.ItemAdminSubmissionBinding;
import com.quizora.app.models.AdminAttemptModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* loaded from: classes7.dex */
public class AdminSubmissionAdapter extends RecyclerView.Adapter<AdminSubmissionAdapter.ViewHolder> {
    private final OnAttemptClickListener listener;
    private final List<AdminAttemptModel> originalList = new ArrayList();
    private final List<AdminAttemptModel> filteredList = new ArrayList();
    private String currentStatusFilter = "ALL";
    private String currentSearchQuery = "";

    /* loaded from: classes7.dex */
    public interface OnAttemptClickListener {
        void onAttemptClick(AdminAttemptModel attempt);
    }

    public AdminSubmissionAdapter(OnAttemptClickListener listener) {
        this.listener = listener;
    }

    public void setAttempts(List<AdminAttemptModel> attempts) {
        this.originalList.clear();
        if (attempts != null) {
            this.originalList.addAll(attempts);
        }
        applyFilters();
    }

    public void filter(String status, String query) {
        this.currentStatusFilter = status != null ? status : "ALL";
        this.currentSearchQuery = query != null ? query.trim().toLowerCase(Locale.getDefault()) : "";
        applyFilters();
    }

    private void applyFilters() {
        this.filteredList.clear();
        for (AdminAttemptModel a : this.originalList) {
            boolean matchesStatus = "ALL".equalsIgnoreCase(this.currentStatusFilter) || a.getStatus().equalsIgnoreCase(this.currentStatusFilter);
            boolean matchesQuery = this.currentSearchQuery.isEmpty() || a.getFullName().toLowerCase(Locale.getDefault()).contains(this.currentSearchQuery) || a.getEmail().toLowerCase(Locale.getDefault()).contains(this.currentSearchQuery) || a.getClassName().toLowerCase(Locale.getDefault()).contains(this.currentSearchQuery);
            if (matchesStatus && matchesQuery) {
                this.filteredList.add(a);
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return this.filteredList.size();
    }

    public int getTotalCount() {
        return this.originalList.size();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ItemAdminSubmissionBinding binding = ItemAdminSubmissionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        holder.bind(this.filteredList.get(position));
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.filteredList.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminSubmissionBinding b;

        ViewHolder(ItemAdminSubmissionBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(final AdminAttemptModel attempt) {
            Context ctx = this.itemView.getContext();
            this.b.tvSubmissionStudentName.setText(attempt.getFullName());
            this.b.tvSubmissionStudentEmail.setText(attempt.getEmail());
            this.b.tvSubmissionClassName.setText(attempt.getClassName());
            String status = attempt.getStatus().toUpperCase(Locale.getDefault());
            this.b.tvSubmissionStatusBadge.setText(status);
            if ("SUBMITTED".equalsIgnoreCase(status)) {
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.status_success));
            } else if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.brand_primary));
            } else {
                boolean equalsIgnoreCase = "TIMED_OUT".equalsIgnoreCase(status);
                ItemAdminSubmissionBinding itemAdminSubmissionBinding = this.b;
                if (equalsIgnoreCase) {
                    itemAdminSubmissionBinding.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                    this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.status_danger));
                } else {
                    itemAdminSubmissionBinding.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                    this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.text_secondary));
                }
            }
            this.b.tvSubmissionDuration.setText("Time: " + attempt.getFormattedDuration());
            if (!attempt.getSubmissionTime().isEmpty()) {
                this.b.tvSubmissionSubmittedTime.setText("Submitted: " + attempt.getSubmissionTime());
            } else {
                boolean isEmpty = attempt.getServerStartTime().isEmpty();
                ItemAdminSubmissionBinding itemAdminSubmissionBinding2 = this.b;
                if (!isEmpty) {
                    itemAdminSubmissionBinding2.tvSubmissionSubmittedTime.setText("Started: " + attempt.getServerStartTime());
                } else {
                    itemAdminSubmissionBinding2.tvSubmissionSubmittedTime.setText("");
                }
            }
            if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                this.b.tvSubmissionScore.setText("Assessment in progress");
                this.b.tvSubmissionCorrectCount.setVisibility(8);
                this.b.tvSubmissionWrongCount.setVisibility(8);
                this.b.tvSubmissionUnansweredCount.setVisibility(8);
                this.b.btnReviewSubmission.setVisibility(8);
            } else {
                if (attempt.getScore() != null && attempt.getTotalMarks() != null) {
                    String scoreText = "Score: " + attempt.getScore() + " / " + attempt.getTotalMarks();
                    if (attempt.getPercentage() != null) {
                        scoreText = scoreText + String.format(Locale.getDefault(), " (%.1f%%)", attempt.getPercentage());
                    }
                    this.b.tvSubmissionScore.setText(scoreText);
                } else {
                    this.b.tvSubmissionScore.setText("Evaluation pending");
                }
                this.b.tvSubmissionCorrectCount.setVisibility(0);
                this.b.tvSubmissionWrongCount.setVisibility(0);
                this.b.tvSubmissionUnansweredCount.setVisibility(0);
                this.b.tvSubmissionCorrectCount.setText("✓ " + attempt.getCorrectCount() + " Correct");
                this.b.tvSubmissionWrongCount.setText("✗ " + attempt.getWrongCount() + " Wrong");
                this.b.tvSubmissionUnansweredCount.setText("○ " + attempt.getUnansweredCount() + " Skipped");
                this.b.btnReviewSubmission.setVisibility(0);
            }
            boolean isReviewable = attempt.isReviewable();
            ItemAdminSubmissionBinding itemAdminSubmissionBinding3 = this.b;
            if (isReviewable) {
                itemAdminSubmissionBinding3.btnReviewSubmission.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminSubmissionAdapter$ViewHolder$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AdminSubmissionAdapter.ViewHolder.this.m7512x4d36d6e3(attempt, view);
                    }
                });
                this.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminSubmissionAdapter$ViewHolder$$ExternalSyntheticLambda1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AdminSubmissionAdapter.ViewHolder.this.m7513x40c65b24(attempt, view);
                    }
                });
            } else {
                itemAdminSubmissionBinding3.btnReviewSubmission.setOnClickListener(null);
                this.itemView.setOnClickListener(null);
            }
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7512x4d36d6e3(AdminAttemptModel attempt, View v) {
            if (AdminSubmissionAdapter.this.listener != null) {
                AdminSubmissionAdapter.this.listener.onAttemptClick(attempt);
            }
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7513x40c65b24(AdminAttemptModel attempt, View v) {
            if (AdminSubmissionAdapter.this.listener != null) {
                AdminSubmissionAdapter.this.listener.onAttemptClick(attempt);
            }
        }
    }
}
