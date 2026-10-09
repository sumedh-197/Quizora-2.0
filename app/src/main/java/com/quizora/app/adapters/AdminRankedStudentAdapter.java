package com.quizora.app.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemRankedStudentBinding;
import com.quizora.app.models.AdminAttemptModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AdminRankedStudentAdapter extends RecyclerView.Adapter<AdminRankedStudentAdapter.ViewHolder> {

    public interface OnStudentClickListener {
        void onStudentClick(AdminAttemptModel attempt);
    }

    private final List<AdminAttemptModel> allAttempts = new ArrayList<>();
    private final List<AdminAttemptModel> filteredAttempts = new ArrayList<>();
    private final OnStudentClickListener listener;
    private double testTotalMarks = 100.0;

    public AdminRankedStudentAdapter(OnStudentClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<AdminAttemptModel> attempts, double totalMarks) {
        this.testTotalMarks = totalMarks > 0 ? totalMarks : 100.0;
        allAttempts.clear();
        if (attempts != null) {
            allAttempts.addAll(attempts);
        }
        applyFilter("", "ALL");
    }

    public void applyFilter(String query, String statusFilter) {
        filteredAttempts.clear();
        String q = query != null ? query.trim().toLowerCase() : "";
        String filter = statusFilter != null ? statusFilter.toUpperCase() : "ALL";

        for (AdminAttemptModel a : allAttempts) {
            String name = a.getFullName() != null ? a.getFullName().toLowerCase() : "";
            String email = a.getEmail() != null ? a.getEmail().toLowerCase() : "";
            String className = a.getClassName() != null ? a.getClassName().toLowerCase() : "";

            boolean matchesSearch = q.isEmpty()
                    || name.contains(q)
                    || email.contains(q)
                    || className.contains(q);

            boolean matchesStatus = "ALL".equals(filter);
            if (!matchesStatus) {
                String st = a.getStatus();
                if ("COMPLETED".equals(filter)) {
                    matchesStatus = "SUBMITTED".equalsIgnoreCase(st) || "TIMED_OUT".equalsIgnoreCase(st) || "COMPLETED".equalsIgnoreCase(st);
                } else if ("IN_PROGRESS".equals(filter)) {
                    matchesStatus = "IN_PROGRESS".equalsIgnoreCase(st);
                } else if ("TIMED_OUT".equals(filter)) {
                    matchesStatus = "TIMED_OUT".equalsIgnoreCase(st);
                } else if ("NOT_ATTEMPTED".equals(filter)) {
                    matchesStatus = "NOT_ATTEMPTED".equalsIgnoreCase(st) || st == null || st.isEmpty();
                }
            }

            if (matchesSearch && matchesStatus) {
                filteredAttempts.add(a);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRankedStudentBinding binding = ItemRankedStudentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AdminAttemptModel attempt = filteredAttempts.get(position);
        holder.bind(attempt, testTotalMarks, listener);
    }

    @Override
    public int getItemCount() {
        return filteredAttempts.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemRankedStudentBinding binding;

        public ViewHolder(ItemRankedStudentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(AdminAttemptModel attempt, double testTotalMarks, OnStudentClickListener listener) {
            Context context = itemView.getContext();

            binding.tvStudentRankName.setText(
                    attempt.getFullName() != null && !attempt.getFullName().isEmpty()
                            ? attempt.getFullName() : "Student"
            );
            binding.tvStudentRankEmail.setText(
                    attempt.getEmail() != null ? attempt.getEmail() : ""
            );
            binding.tvStudentRankClass.setText(
                    attempt.getClassName() != null && !attempt.getClassName().isEmpty()
                            ? attempt.getClassName() : "General"
            );

            String status = attempt.getStatus();
            boolean isCompleted = "SUBMITTED".equalsIgnoreCase(status)
                    || "TIMED_OUT".equalsIgnoreCase(status)
                    || "COMPLETED".equalsIgnoreCase(status);

            // Status Badge
            if ("SUBMITTED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)) {
                binding.tvStudentRankStatusBadge.setText("COMPLETED");
                binding.tvStudentRankStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                binding.tvStudentRankStatusBadge.setTextColor(context.getResources().getColor(R.color.status_success));
            } else if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                binding.tvStudentRankStatusBadge.setText("IN PROGRESS");
                binding.tvStudentRankStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                binding.tvStudentRankStatusBadge.setTextColor(context.getResources().getColor(R.color.status_warning));
            } else if ("TIMED_OUT".equalsIgnoreCase(status)) {
                binding.tvStudentRankStatusBadge.setText("TIMED OUT");
                binding.tvStudentRankStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                binding.tvStudentRankStatusBadge.setTextColor(context.getResources().getColor(R.color.status_danger));
            } else {
                binding.tvStudentRankStatusBadge.setText("NOT ATTEMPTED");
                binding.tvStudentRankStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                binding.tvStudentRankStatusBadge.setTextColor(context.getResources().getColor(R.color.text_secondary));
            }

            // Official Rank calculation display
            Integer rank = attempt.getRank();
            if (isCompleted && rank != null && rank > 0) {
                binding.layoutRankBadge.setVisibility(View.VISIBLE);
                if (rank == 1) {
                    binding.ivRankTrophy.setVisibility(View.VISIBLE);
                    binding.ivRankTrophy.setImageTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_gold)));
                    binding.tvRankNumber.setVisibility(View.VISIBLE);
                    binding.tvRankNumber.setText("1");
                    binding.tvRankNumber.setTextColor(context.getResources().getColor(R.color.rank_gold));
                    binding.layoutRankBadge.setBackgroundTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_gold_bg)));
                } else if (rank == 2) {
                    binding.ivRankTrophy.setVisibility(View.VISIBLE);
                    binding.ivRankTrophy.setImageTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_silver)));
                    binding.tvRankNumber.setVisibility(View.VISIBLE);
                    binding.tvRankNumber.setText("2");
                    binding.tvRankNumber.setTextColor(context.getResources().getColor(R.color.rank_silver));
                    binding.layoutRankBadge.setBackgroundTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_silver_bg)));
                } else if (rank == 3) {
                    binding.ivRankTrophy.setVisibility(View.VISIBLE);
                    binding.ivRankTrophy.setImageTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_bronze)));
                    binding.tvRankNumber.setVisibility(View.VISIBLE);
                    binding.tvRankNumber.setText("3");
                    binding.tvRankNumber.setTextColor(context.getResources().getColor(R.color.rank_bronze));
                    binding.layoutRankBadge.setBackgroundTintList(ColorStateList.valueOf(context.getResources().getColor(R.color.rank_bronze_bg)));
                } else {
                    binding.ivRankTrophy.setVisibility(View.GONE);
                    binding.tvRankNumber.setVisibility(View.VISIBLE);
                    binding.tvRankNumber.setText(String.valueOf(rank));
                    binding.tvRankNumber.setTextColor(context.getResources().getColor(R.color.brand_primary));
                    binding.layoutRankBadge.setBackgroundTintList(null);
                    binding.layoutRankBadge.setBackgroundResource(R.drawable.bg_icon_container);
                }
            } else {
                // Non-completed students do NOT receive a rank badge
                binding.ivRankTrophy.setVisibility(View.GONE);
                binding.tvRankNumber.setVisibility(View.VISIBLE);
                binding.tvRankNumber.setText("—");
                binding.tvRankNumber.setTextColor(context.getResources().getColor(R.color.text_tertiary));
                binding.layoutRankBadge.setBackgroundTintList(null);
                binding.layoutRankBadge.setBackgroundResource(R.drawable.bg_icon_container);
            }

            // Score and Percentage display
            if (isCompleted && attempt.getScore() != null) {
                binding.layoutScoreColumn.setVisibility(View.VISIBLE);
                double score = attempt.getScore();
                double maxMarks = (attempt.getTotalMarks() != null && attempt.getTotalMarks() > 0)
                        ? attempt.getTotalMarks() : testTotalMarks;
                binding.tvStudentRankScore.setText(String.format(Locale.getDefault(), "%.1f / %.0f", score, maxMarks));
                binding.tvStudentRankScore.setTextColor(context.getResources().getColor(R.color.brand_primary));

                Double pct = attempt.getPercentage();
                if (pct == null && maxMarks > 0) {
                    pct = (score / maxMarks) * 100.0;
                }
                if (pct != null) {
                    binding.tvStudentRankPercentage.setVisibility(View.VISIBLE);
                    binding.tvStudentRankPercentage.setText(String.format(Locale.getDefault(), "(%.1f%%)", pct));
                } else {
                    binding.tvStudentRankPercentage.setVisibility(View.GONE);
                }
            } else if ("IN_PROGRESS".equalsIgnoreCase(status)) {
                binding.layoutScoreColumn.setVisibility(View.VISIBLE);
                binding.tvStudentRankScore.setText("Exam In Progress");
                binding.tvStudentRankScore.setTextColor(context.getResources().getColor(R.color.status_warning));
                binding.tvStudentRankPercentage.setVisibility(View.GONE);
            } else {
                binding.layoutScoreColumn.setVisibility(View.VISIBLE);
                binding.tvStudentRankScore.setText("No attempt submitted");
                binding.tvStudentRankScore.setTextColor(context.getResources().getColor(R.color.text_tertiary));
                binding.tvStudentRankPercentage.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onStudentClick(attempt);
                }
            });
        }
    }
}
