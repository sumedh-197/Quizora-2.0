package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.models.TestResultModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class QuestionReviewAdapter extends RecyclerView.Adapter<QuestionReviewAdapter.ViewHolder> {
    private final List<TestResultModel.ReviewQuestion> items = new ArrayList<>();

    public void setItems(List<TestResultModel.ReviewQuestion> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question_review, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Context context = holder.itemView.getContext();
        TestResultModel.ReviewQuestion q = this.items.get(position);

        holder.tvNumber.setText("Question " + (position + 1));
        holder.tvText.setText(q.getQuestionText());

        if (holder.tvTypeBadge != null) {
            String type = q.getQuestionType();
            if (type != null && !type.isEmpty()) {
                holder.tvTypeBadge.setText(type.toUpperCase(Locale.US));
                holder.tvTypeBadge.setVisibility(View.VISIBLE);
            } else {
                holder.tvTypeBadge.setVisibility(View.GONE);
            }
        }

        // Result Status: Correct, Incorrect, or Not answered
        if (q.isAnswered()) {
            if (q.isCorrect()) {
                holder.tvStatus.setText("Correct");
                holder.tvStatus.setTextColor(Color.parseColor("#059669"));
            } else {
                holder.tvStatus.setText("Incorrect");
                holder.tvStatus.setTextColor(Color.parseColor("#DC2626"));
            }
        } else {
            holder.tvStatus.setText("Not answered");
            holder.tvStatus.setTextColor(Color.parseColor("#64748B"));
        }

        // Marks line (e.g., "0.00 / 1.00 marks" or "1.00 / 1.00 marks")
        if (holder.tvMarksInfo != null) {
            double awarded = q.getMarksAwarded();
            double totalQMarks = q.getMarks();
            double neg = q.getNegativeMarks();

            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.US, "%.2f / %.2f marks", awarded, totalQMarks));
            if (!q.isCorrect() && q.isAnswered() && neg > 0) {
                sb.append(String.format(Locale.US, " (-%.2f neg)", neg));
            }
            holder.tvMarksInfo.setText(sb.toString());
            holder.tvMarksInfo.setVisibility(View.VISIBLE);
        }

        // Render each option as a clean, rounded row
        holder.optionsContainer.removeAllViews();
        if (q.getOptions() != null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            for (TestResultModel.ReviewOption opt : q.getOptions()) {
                View optView = inflater.inflate(R.layout.item_review_option, holder.optionsContainer, false);
                ImageView ivIcon = optView.findViewById(R.id.ivOptionStatusIcon);
                TextView tvText = optView.findViewById(R.id.tvReviewOptionText);
                TextView tvBadge = optView.findViewById(R.id.tvOptionBadge);

                boolean isSelected = q.getSelectedOptionIds() != null && q.getSelectedOptionIds().contains(opt.getOptionId());
                boolean isCorrect = opt.isCorrect();

                tvText.setText(opt.getOptionText());

                if (isCorrect) {
                    optView.setBackgroundResource(R.drawable.bg_option_correct);
                    ivIcon.setImageResource(R.drawable.ic_check);
                    ivIcon.setColorFilter(Color.parseColor("#16A34A"));
                    ivIcon.setVisibility(View.VISIBLE);

                    tvBadge.setVisibility(View.VISIBLE);
                    if (isSelected) {
                        tvBadge.setText("Your Answer");
                        tvBadge.setTextColor(Color.parseColor("#15803D"));
                        tvBadge.setBackgroundResource(R.drawable.bg_badge_published);
                    } else {
                        tvBadge.setText("Correct Answer");
                        tvBadge.setTextColor(Color.parseColor("#15803D"));
                        tvBadge.setBackgroundResource(R.drawable.bg_badge_published);
                    }
                } else if (isSelected) {
                    optView.setBackgroundResource(R.drawable.bg_option_wrong);
                    ivIcon.setImageResource(R.drawable.ic_close);
                    ivIcon.setColorFilter(Color.parseColor("#DC2626"));
                    ivIcon.setVisibility(View.VISIBLE);

                    tvBadge.setText("Your Answer");
                    tvBadge.setTextColor(Color.parseColor("#DC2626"));
                    tvBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                    tvBadge.setVisibility(View.VISIBLE);
                } else {
                    optView.setBackgroundResource(R.drawable.bg_option_neutral);
                    ivIcon.setVisibility(View.GONE);
                    tvBadge.setVisibility(View.GONE);
                }

                holder.optionsContainer.addView(optView);
            }
        }

        // Explanation callout
        if (q.getExplanation() != null && !q.getExplanation().trim().isEmpty()) {
            holder.tvExplanation.setText("Explanation: " + q.getExplanation());
            holder.tvExplanation.setVisibility(View.VISIBLE);
        } else {
            holder.tvExplanation.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout optionsContainer;
        TextView tvExplanation;
        TextView tvNumber;
        TextView tvStatus;
        TextView tvTypeBadge;
        TextView tvText;
        TextView tvMarksInfo;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvNumber = itemView.findViewById(R.id.tvReviewQuestionNumber);
            this.tvStatus = itemView.findViewById(R.id.tvReviewQuestionStatus);
            this.tvTypeBadge = itemView.findViewById(R.id.tvReviewQuestionTypeBadge);
            this.tvMarksInfo = itemView.findViewById(R.id.tvReviewMarksInfo);
            this.tvText = itemView.findViewById(R.id.tvReviewQuestionText);
            this.optionsContainer = itemView.findViewById(R.id.reviewOptionsContainer);
            this.tvExplanation = itemView.findViewById(R.id.tvReviewExplanation);
        }
    }
}
