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
import com.quizora.app.models.TestModel;
import java.util.ArrayList;
import java.util.List;

public class StudentTestsAdapter extends RecyclerView.Adapter<StudentTestsAdapter.ViewHolder> {
    private final List<TestModel> items = new ArrayList<>();
    private final OnTestClickListener listener;

    public interface OnTestClickListener {
        void onTestClick(TestModel test);
    }

    public StudentTestsAdapter(OnTestClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<TestModel> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_test, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final TestModel item = this.items.get(position);
        holder.tvTitle.setText(item.getTitle());

        String subject = item.getSubject();
        if (subject != null && !subject.trim().isEmpty()) {
            holder.tvSubject.setText(subject);
            holder.tvSubject.setVisibility(View.VISIBLE);
        } else {
            holder.tvSubject.setVisibility(View.GONE);
        }

        // Category Icon and Container Tinting matching Image 2
        String lowerSub = subject != null ? subject.toLowerCase() : "";
        String lowerTitle = item.getTitle() != null ? item.getTitle().toLowerCase() : "";
        if (lowerSub.contains("math") || lowerTitle.contains("math")) {
            holder.iconContainer.setBackgroundResource(R.drawable.bg_card_icon_green);
            holder.ivTestIcon.setImageResource(R.drawable.ic_assignment);
            holder.ivTestIcon.setColorFilter(Color.parseColor("#10B981"));
        } else if (lowerSub.contains("science") || lowerTitle.contains("science")) {
            holder.iconContainer.setBackgroundResource(R.drawable.bg_card_icon_purple);
            holder.ivTestIcon.setImageResource(R.drawable.ic_quiz);
            holder.ivTestIcon.setColorFilter(Color.parseColor("#7C3AED"));
        } else {
            holder.iconContainer.setBackgroundResource(R.drawable.bg_card_icon_blue);
            holder.ivTestIcon.setImageResource(R.drawable.ic_quiz);
            holder.ivTestIcon.setColorFilter(Color.parseColor("#2563EB"));
        }

        // Metadata: Duration
        holder.tvDuration.setText(item.getDurationMinutes() + " mins");

        // Metadata: Marks (e.g. 25.0 Marks)
        double marks = item.getTotalMarks();
        if (marks == (long) marks) {
            holder.tvMarks.setText(String.format(java.util.Locale.US, "%.1f Marks", marks));
        } else {
            holder.tvMarks.setText(marks + " Marks");
        }

        // Metadata: Questions Count (e.g. 10 Qs)
        Integer qCountObj = item.getQuestionCount();
        if (qCountObj != null && qCountObj > 0) {
            holder.tvTestQuestions.setText(qCountObj + " Qs");
            holder.tvTestQuestions.setVisibility(View.VISIBLE);
            holder.ivQuestionsIcon.setVisibility(View.VISIBLE);
            holder.sepQuestions.setVisibility(View.VISIBLE);
        } else if (qCountObj != null && qCountObj == 0) {
            holder.tvTestQuestions.setText("0 Qs");
            holder.tvTestQuestions.setVisibility(View.VISIBLE);
            holder.ivQuestionsIcon.setVisibility(View.VISIBLE);
            holder.sepQuestions.setVisibility(View.VISIBLE);
        } else {
            holder.tvTestQuestions.setVisibility(View.GONE);
            holder.ivQuestionsIcon.setVisibility(View.GONE);
            holder.sepQuestions.setVisibility(View.GONE);
        }

        // Schedule: Starts: [startTime]
        if (item.getStartTime() != null && !item.getStartTime().trim().isEmpty()) {
            holder.tvScheduleTime.setText("Starts:  " + item.getStartTime());
            holder.tvScheduleTime.setVisibility(View.VISIBLE);
            holder.ivScheduleIcon.setVisibility(View.VISIBLE);
        } else {
            holder.tvScheduleTime.setVisibility(View.GONE);
            holder.ivScheduleIcon.setVisibility(View.GONE);
        }

        // Precise Status Badge styling matching Image 2
        if (item.isHasAttempt()) {
            String attemptStatus = item.getAttemptStatus();
            if ("IN_PROGRESS".equalsIgnoreCase(attemptStatus) || item.isCanResume()) {
                holder.tvStatusBadge.setText("● Live");
                holder.tvStatusBadge.setTextColor(Color.parseColor("#2563EB"));
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_primary);
            } else {
                if (item.isResultPublished()) {
                    holder.tvStatusBadge.setText("✔ Completed");
                    holder.tvStatusBadge.setTextColor(Color.parseColor("#475569"));
                    holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
                } else {
                    holder.tvStatusBadge.setText("✔ Completed");
                    holder.tvStatusBadge.setTextColor(Color.parseColor("#475569"));
                    holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
                }
            }
        } else if (item.isUpcoming()) {
            holder.tvStatusBadge.setText("🕒 Upcoming");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#7C3AED"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_purple);
        } else if (item.isCanStart() || (!item.isUpcoming() && !item.isExpired())) {
            holder.tvStatusBadge.setText("● Live");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#2563EB"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_primary);
        } else if (item.isExpired()) {
            holder.tvStatusBadge.setText("🕒 Expired");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#DC2626"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
        } else {
            holder.tvStatusBadge.setText("Unavailable");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#64748B"));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
        }

        // Entire Card is clickable; NO CHEVRON ARROW
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTestClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        FrameLayout iconContainer;
        ImageView ivTestIcon;
        TextView tvTitle;
        TextView tvSubject;
        TextView tvStatusBadge;

        TextView tvDuration;
        View sepMarks;
        ImageView ivMarksIcon;
        TextView tvMarks;
        View sepQuestions;
        ImageView ivQuestionsIcon;
        TextView tvTestQuestions;

        ImageView ivScheduleIcon;
        TextView tvScheduleTime;

        ViewHolder(View itemView) {
            super(itemView);
            this.iconContainer = itemView.findViewById(R.id.iconContainer);
            this.ivTestIcon = itemView.findViewById(R.id.ivTestIcon);
            this.tvTitle = itemView.findViewById(R.id.tvTestTitle);
            this.tvSubject = itemView.findViewById(R.id.tvTestSubject);
            this.tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);

            this.tvDuration = itemView.findViewById(R.id.tvTestDuration);
            this.sepMarks = itemView.findViewById(R.id.sepMarks);
            this.ivMarksIcon = itemView.findViewById(R.id.ivMarksIcon);
            this.tvMarks = itemView.findViewById(R.id.tvTestMarks);
            this.sepQuestions = itemView.findViewById(R.id.sepQuestions);
            this.ivQuestionsIcon = itemView.findViewById(R.id.ivQuestionsIcon);
            this.tvTestQuestions = itemView.findViewById(R.id.tvTestQuestions);

            this.ivScheduleIcon = itemView.findViewById(R.id.ivScheduleIcon);
            this.tvScheduleTime = itemView.findViewById(R.id.tvScheduleTime);
        }
    }
}
