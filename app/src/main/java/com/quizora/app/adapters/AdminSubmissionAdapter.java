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
import android.widget.Toast;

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
            String status = attempt.getStatus() != null ? attempt.getStatus().toUpperCase(Locale.getDefault()) : "NOT_ATTEMPTED";
            
            // Publication Status Badge
            if (this.b.tvSubmissionPublicationBadge != null) {
                if (attempt.isResultPublished()) {
                    this.b.tvSubmissionPublicationBadge.setText("PUBLISHED");
                    this.b.tvSubmissionPublicationBadge.setBackgroundResource(R.drawable.bg_badge_success);
                    this.b.tvSubmissionPublicationBadge.setTextColor(ctx.getResources().getColor(R.color.status_success));
                } else {
                    this.b.tvSubmissionPublicationBadge.setText("UNPUBLISHED");
                    this.b.tvSubmissionPublicationBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                    this.b.tvSubmissionPublicationBadge.setTextColor(ctx.getResources().getColor(R.color.brand_primary));
                }
            }

            // Rank Badge handling
            if (this.b.tvSubmissionRankBadge != null) {
                if (attempt.getRank() != null && attempt.getRank() > 0) {
                    this.b.tvSubmissionRankBadge.setVisibility(View.VISIBLE);
                    int rk = attempt.getRank();
                    this.b.tvSubmissionRankBadge.setText("Rank #" + rk);
                    if (rk == 1) {
                        this.b.tvSubmissionRankBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                        this.b.tvSubmissionRankBadge.setTextColor(ctx.getResources().getColor(R.color.brand_primary));
                    } else if (rk <= 3) {
                        this.b.tvSubmissionRankBadge.setBackgroundResource(R.drawable.bg_badge_primary);
                        this.b.tvSubmissionRankBadge.setTextColor(ctx.getResources().getColor(R.color.white));
                    } else {
                        this.b.tvSubmissionRankBadge.setBackgroundResource(R.drawable.bg_badge_info);
                        this.b.tvSubmissionRankBadge.setTextColor(ctx.getResources().getColor(R.color.brand_primary));
                    }
                } else {
                    this.b.tvSubmissionRankBadge.setVisibility(View.GONE);
                }
            }

            // Attempt Status Badge
            if ("NOT_ATTEMPTED".equalsIgnoreCase(status)) {
                if (this.b.tvSubmissionRankBadge != null) {
                    this.b.tvSubmissionRankBadge.setVisibility(View.GONE);
                }
                this.b.tvSubmissionStatusBadge.setText("NOT ATTEMPTED");
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.text_secondary));
                this.b.tvSubmissionDuration.setText("Time: -");
                this.b.tvSubmissionSubmittedTime.setText("Not started");
                this.b.tvSubmissionScore.setText("No attempt recorded");
                this.b.tvSubmissionScore.setTextColor(ctx.getResources().getColor(R.color.text_secondary));
                this.b.tvSubmissionCorrectCount.setVisibility(View.GONE);
                this.b.tvSubmissionWrongCount.setVisibility(View.GONE);
                this.b.tvSubmissionUnansweredCount.setVisibility(View.GONE);
                this.b.btnReviewSubmission.setVisibility(View.GONE);
                this.itemView.setOnClickListener(v -> Toast.makeText(ctx, "Student has not attempted this test yet.", Toast.LENGTH_SHORT).show());
                return;
            }

            if ("SUBMITTED".equalsIgnoreCase(status)) {
                this.b.tvSubmissionStatusBadge.setText("SUBMITTED");
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.status_success));
            } else if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                this.b.tvSubmissionStatusBadge.setText("IN PROGRESS");
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.brand_primary));
            } else if ("TIMED_OUT".equalsIgnoreCase(status)) {
                this.b.tvSubmissionStatusBadge.setText("TIMED OUT");
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.status_danger));
            } else {
                this.b.tvSubmissionStatusBadge.setText(status);
                this.b.tvSubmissionStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                this.b.tvSubmissionStatusBadge.setTextColor(ctx.getResources().getColor(R.color.text_secondary));
            }

            this.b.tvSubmissionDuration.setText("Time: " + attempt.getFormattedDuration());
            if (!attempt.getSubmissionTime().isEmpty()) {
                this.b.tvSubmissionSubmittedTime.setText("Attempted: " + attempt.getSubmissionTime());
            } else if (!attempt.getServerStartTime().isEmpty()) {
                this.b.tvSubmissionSubmittedTime.setText("Started: " + attempt.getServerStartTime());
            } else {
                this.b.tvSubmissionSubmittedTime.setText("");
            }

            if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                if (this.b.tvSubmissionRankBadge != null) {
                    this.b.tvSubmissionRankBadge.setVisibility(View.GONE);
                }
                this.b.tvSubmissionScore.setText("Assessment in progress");
                this.b.tvSubmissionScore.setTextColor(ctx.getResources().getColor(R.color.text_primary));
                this.b.tvSubmissionCorrectCount.setVisibility(View.GONE);
                this.b.tvSubmissionWrongCount.setVisibility(View.GONE);
                this.b.tvSubmissionUnansweredCount.setVisibility(View.GONE);
                this.b.btnReviewSubmission.setVisibility(View.GONE);
                this.itemView.setOnClickListener(v -> Toast.makeText(ctx, "Assessment is currently in progress.", Toast.LENGTH_SHORT).show());
            } else {
                // Evaluation / Result exists: Never show "Evaluation pending"
                double scoreVal = attempt.getScore() != null ? attempt.getScore() : 0.0;
                double totalMarksVal = attempt.getTotalMarks() != null ? attempt.getTotalMarks() : 0.0;
                double pctVal = attempt.getPercentage() != null ? attempt.getPercentage() : (totalMarksVal > 0 ? (scoreVal / totalMarksVal) * 100.0 : 0.0);
                String scoreText = String.format(Locale.getDefault(), "Score: %.1f / %.1f (%.1f%%)", scoreVal, totalMarksVal, pctVal);
                this.b.tvSubmissionScore.setText(scoreText);
                this.b.tvSubmissionScore.setTextColor(ctx.getResources().getColor(R.color.text_primary));

                this.b.tvSubmissionCorrectCount.setVisibility(View.VISIBLE);
                this.b.tvSubmissionWrongCount.setVisibility(View.VISIBLE);
                this.b.tvSubmissionUnansweredCount.setVisibility(View.VISIBLE);
                this.b.tvSubmissionCorrectCount.setText("✓ " + attempt.getCorrectCount() + " Correct");
                this.b.tvSubmissionWrongCount.setText("✗ " + attempt.getWrongCount() + " Wrong");
                this.b.tvSubmissionUnansweredCount.setText("○ " + attempt.getUnansweredCount() + " Unanswered");
                this.b.btnReviewSubmission.setVisibility(View.VISIBLE);
                this.b.btnReviewSubmission.setText("Review Details");

                View.OnClickListener openReviewListener = v -> {
                    if (AdminSubmissionAdapter.this.listener != null) {
                        AdminSubmissionAdapter.this.listener.onAttemptClick(attempt);
                    }
                };
                this.b.btnReviewSubmission.setOnClickListener(openReviewListener);
                this.itemView.setOnClickListener(openReviewListener);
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
