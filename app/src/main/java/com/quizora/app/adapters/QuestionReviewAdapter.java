package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.models.TestResultModel;

import java.util.ArrayList;
import java.util.List;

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
                holder.tvTypeBadge.setText(type.toUpperCase(java.util.Locale.US));
                holder.tvTypeBadge.setVisibility(View.VISIBLE);
            } else {
                holder.tvTypeBadge.setVisibility(View.GONE);
            }
        }

        if (q.isAnswered()) {
            if (q.isCorrect()) {
                holder.tvStatus.setText("✓ Correct (+" + String.format(java.util.Locale.US, "%.1f", q.getMarksAwarded()) + " Marks)");
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
            } else {
                holder.tvStatus.setText("✗ Incorrect (" + String.format(java.util.Locale.US, "%.1f", q.getMarksAwarded()) + " Marks)");
                holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_danger));
            }
        } else {
            holder.tvStatus.setText("○ Unanswered (0 Marks)");
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        }

        if (holder.tvMarksInfo != null) {
            String marksText = String.format(java.util.Locale.US, "Marks obtained: %.2f / %.2f  •  Negative marks: %.2f",
                    q.getMarksAwarded(), q.getMarks(), q.getNegativeMarks());
            holder.tvMarksInfo.setText(marksText);
            holder.tvMarksInfo.setVisibility(View.VISIBLE);
        }

        holder.optionsContainer.removeAllViews();
        if (q.getOptions() != null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            for (TestResultModel.ReviewOption opt : q.getOptions()) {
                TextView tvOpt = (TextView) inflater.inflate(R.layout.item_review_option, holder.optionsContainer, false);
                boolean isSelected = q.getSelectedOptionIds() != null && q.getSelectedOptionIds().contains(opt.getOptionId());
                boolean isCorrect = opt.isCorrect();

                String prefix = "   ";
                if (isCorrect && isSelected) {
                    prefix = "✓ (Student Answer & Correct) ";
                } else if (isCorrect) {
                    prefix = "✓ (Correct Answer) ";
                } else if (isSelected) {
                    prefix = "✗ (Student Answer) ";
                }

                tvOpt.setText(prefix + opt.getOptionText());

                if (isCorrect) {
                    tvOpt.setTextColor(ContextCompat.getColor(context, R.color.status_success));
                    tvOpt.setBackgroundResource(R.drawable.bg_badge_success);
                    tvOpt.setTypeface(null, Typeface.BOLD);
                } else if (isSelected) {
                    tvOpt.setTextColor(ContextCompat.getColor(context, R.color.status_danger));
                    tvOpt.setBackgroundResource(R.drawable.bg_badge_danger);
                    tvOpt.setTypeface(null, Typeface.BOLD);
                } else {
                    tvOpt.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                    tvOpt.setBackground(null);
                    tvOpt.setTypeface(null, Typeface.NORMAL);
                }

                int padH = context.getResources().getDimensionPixelSize(R.dimen.spacing_m);
                int padV = context.getResources().getDimensionPixelSize(R.dimen.spacing_s);
                tvOpt.setPaddingRelative(padH, padV, padH, padV);

                holder.optionsContainer.addView(tvOpt);
            }
        }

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
