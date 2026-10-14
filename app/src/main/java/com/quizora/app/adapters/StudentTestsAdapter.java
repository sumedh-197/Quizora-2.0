package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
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
        holder.tvSubject.setText(item.getSubject());
        holder.tvDuration.setText(item.getDurationMinutes() + " mins");

        if (item.getQuestionCount() != null && item.getQuestionCount() > 0) {
            holder.tvQuestions.setText(item.getQuestionCount() + " Questions");
            holder.tvQuestions.setVisibility(View.VISIBLE);
        } else {
            holder.tvQuestions.setVisibility(View.GONE);
        }

        holder.tvMarks.setText(item.getTotalMarks() + " Marks");

        // Schedule Line handling
        if (item.getStartTime() != null && !item.getStartTime().isEmpty()) {
            holder.tvScheduleTime.setText("Schedule: " + item.getStartTime() + (item.getEndTime() != null ? " to " + item.getEndTime() : ""));
            holder.tvScheduleTime.setVisibility(View.VISIBLE);
        } else {
            holder.tvScheduleTime.setVisibility(View.GONE);
        }

        // State Badge and CTA Button determination
        if (item.isHasAttempt()) {
            String attemptStatus = item.getAttemptStatus();
            if ("IN_PROGRESS".equalsIgnoreCase(attemptStatus) || item.isCanResume()) {
                holder.tvStatusBadge.setText("In Progress");
                holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_warning));
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);

                holder.btnAction.setText("Resume Assessment");
                holder.btnAction.setEnabled(true);
            } else {
                holder.tvStatusBadge.setText(attemptStatus != null ? attemptStatus : "Completed");
                holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_success));
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);

                holder.btnAction.setText("View Result");
                holder.btnAction.setEnabled(true);
            }
        } else if (item.isCanStart() || (!item.isUpcoming() && !item.isExpired())) {
            holder.tvStatusBadge.setText("Available");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_primary);

            holder.btnAction.setText("Start Assessment");
            holder.btnAction.setEnabled(true);
        } else if (item.isUpcoming()) {
            holder.tvStatusBadge.setText("Upcoming");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_info));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);

            holder.btnAction.setText("Upcoming");
            holder.btnAction.setEnabled(false);
        } else if (item.isExpired()) {
            holder.tvStatusBadge.setText("Expired");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_danger));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);

            holder.btnAction.setText("Expired");
            holder.btnAction.setEnabled(false);
        } else {
            holder.tvStatusBadge.setText("Unavailable");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);

            holder.btnAction.setText("Unavailable");
            holder.btnAction.setEnabled(false);
        }

        View.OnClickListener clickListener = v -> {
            if (listener != null) {
                listener.onTestClick(item);
            }
        };

        holder.itemView.setOnClickListener(clickListener);
        holder.btnAction.setOnClickListener(clickListener);
    }

    @Override
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvSubject;
        TextView tvDuration;
        TextView tvQuestions;
        TextView tvMarks;
        TextView tvScheduleTime;
        TextView tvStatusBadge;
        MaterialButton btnAction;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = itemView.findViewById(R.id.tvTestTitle);
            this.tvSubject = itemView.findViewById(R.id.tvTestSubject);
            this.tvDuration = itemView.findViewById(R.id.tvTestDuration);
            this.tvQuestions = itemView.findViewById(R.id.tvTestQuestions);
            this.tvMarks = itemView.findViewById(R.id.tvTestMarks);
            this.tvScheduleTime = itemView.findViewById(R.id.tvScheduleTime);
            this.tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            this.btnAction = itemView.findViewById(R.id.btnActionTest);
        }
    }
}
