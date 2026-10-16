package com.quizora.app.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.HistoryAttemptModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentHistoryAdapter extends RecyclerView.Adapter<StudentHistoryAdapter.ViewHolder> {
    private final List<HistoryAttemptModel> items = new ArrayList<>();
    private final OnHistoryClickListener listener;

    public interface OnHistoryClickListener {
        void onHistoryClick(HistoryAttemptModel item);
    }

    public StudentHistoryAdapter(OnHistoryClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<HistoryAttemptModel> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_history, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final HistoryAttemptModel item = this.items.get(position);

        // Title
        holder.tvTitle.setText(item.getTitle());

        // Subject
        String subject = item.getSubject();
        if (subject != null && !subject.trim().isEmpty()) {
            holder.tvSubject.setText(subject);
            holder.tvSubject.setVisibility(View.VISIBLE);
        } else {
            holder.tvSubject.setVisibility(View.GONE);
        }

        // Category Icon & Container Tint matching Image 1
        if (item.isResultPublished()) {
            holder.iconContainer.setBackgroundResource(R.drawable.bg_card_icon_blue);
            holder.ivHistoryIcon.setImageResource(R.drawable.ic_assignment);
            holder.ivHistoryIcon.setColorFilter(Color.parseColor("#2563EB"));

            // Status Badge: Published (Light green pill with green text)
            holder.tvStatusBadge.setText("✔ Published");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#059669"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_published);
        } else {
            holder.iconContainer.setBackgroundResource(R.drawable.bg_card_icon_purple);
            holder.ivHistoryIcon.setImageResource(R.drawable.ic_quiz);
            holder.ivHistoryIcon.setColorFilter(Color.parseColor("#7C3AED"));

            // Status Badge: Unpublished (Light blue/purple pill with blue text)
            holder.tvStatusBadge.setText("🕒 Unpublished");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#2563EB"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_unpublished);
        }

        // Metadata: Duration
        int duration = item.getDurationMinutes();
        holder.tvDuration.setText(duration > 0 ? duration + " mins" : "0 mins");

        // Metadata: Total Marks
        Double marks = item.getTotalMarks();
        if (marks != null && marks > 0) {
            if (marks == marks.longValue()) {
                holder.tvMarks.setText(String.format(Locale.US, "%.1f Marks", marks));
            } else {
                holder.tvMarks.setText(marks + " Marks");
            }
        } else {
            holder.tvMarks.setText("0.0 Marks");
        }

        // Metadata: Question Count (e.g. 10 Qs)
        int qCount = item.getTotalQuestions();
        holder.tvQuestions.setText(qCount > 0 ? qCount + " Qs" : "0 Qs");

        // Bottom Result Panel: Published vs Unpublished
        if (item.isResultPublished()) {
            holder.panelPublished.setVisibility(View.VISIBLE);
            holder.panelUnpublished.setVisibility(View.GONE);

            // Score: score / totalMarks
            Double score = item.getScore();
            String scoreFormatted = score != null ? (score == score.longValue() ? String.format(Locale.US, "%.1f", score) : String.valueOf(score)) : "0.0";
            String maxMarksFormatted = marks != null ? (marks == marks.longValue() ? String.format(Locale.US, "%.1f", marks) : String.valueOf(marks)) : "0.0";
            holder.tvScoreValue.setText(scoreFormatted + " / " + maxMarksFormatted);

            // Submitted On
            String subTime = item.getSubmissionTime();
            holder.tvSubmittedDate.setText(subTime != null && !subTime.trim().isEmpty() ? subTime : "Completed");
        } else {
            // Unpublished: Strictly confidential - suppress score and answers
            holder.panelPublished.setVisibility(View.GONE);
            holder.panelUnpublished.setVisibility(View.VISIBLE);
        }

        // Card Click Listener (No visible > arrow)
        holder.itemView.setOnClickListener(view -> {
            if (listener != null) {
                listener.onHistoryClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        FrameLayout iconContainer;
        ImageView ivHistoryIcon;
        TextView tvTitle;
        TextView tvSubject;
        TextView tvStatusBadge;

        TextView tvDuration;
        TextView tvMarks;
        TextView tvQuestions;

        View panelPublished;
        TextView tvScoreValue;
        TextView tvSubmittedDate;

        View panelUnpublished;

        ViewHolder(View itemView) {
            super(itemView);
            this.iconContainer = itemView.findViewById(R.id.iconHistoryContainer);
            this.ivHistoryIcon = itemView.findViewById(R.id.ivHistoryIcon);
            this.tvTitle = itemView.findViewById(R.id.tvHistoryTitle);
            this.tvSubject = itemView.findViewById(R.id.tvHistorySubject);
            this.tvStatusBadge = itemView.findViewById(R.id.tvHistoryStatusBadge);

            this.tvDuration = itemView.findViewById(R.id.tvHistoryDuration);
            this.tvMarks = itemView.findViewById(R.id.tvHistoryMarks);
            this.tvQuestions = itemView.findViewById(R.id.tvHistoryQuestions);

            this.panelPublished = itemView.findViewById(R.id.panelPublished);
            this.tvScoreValue = itemView.findViewById(R.id.tvHistoryScoreValue);
            this.tvSubmittedDate = itemView.findViewById(R.id.tvHistorySubmittedDate);

            this.panelUnpublished = itemView.findViewById(R.id.panelUnpublished);
        }
    }
}
