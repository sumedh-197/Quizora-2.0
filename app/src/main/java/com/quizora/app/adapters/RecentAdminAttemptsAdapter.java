package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.AdminDashboardModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class RecentAdminAttemptsAdapter extends RecyclerView.Adapter<RecentAdminAttemptsAdapter.ViewHolder> {
    private final List<AdminDashboardModel.RecentAttempt> items = new ArrayList();

    public void setItems(List<AdminDashboardModel.RecentAttempt> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_admin_attempt, parent, false);
        return new ViewHolder(v);
    }

    public interface OnAttemptClickListener {
        void onAttemptClick(AdminDashboardModel.RecentAttempt attempt);
    }

    private final OnAttemptClickListener listener;

    public RecentAdminAttemptsAdapter() {
        this.listener = null;
    }

    public RecentAdminAttemptsAdapter(OnAttemptClickListener listener) {
        this.listener = listener;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        AdminDashboardModel.RecentAttempt attempt = this.items.get(position);
        holder.tvTitle.setText(attempt.getTitle());
        holder.tvStudent.setText("Student: " + attempt.getStudentName());
        holder.tvTime.setText("Submitted: " + attempt.getSubmissionTime());
        if (attempt.getScore() != null && attempt.getTotalMarks() != null) {
            holder.tvScore.setText(String.format("%.1f / %.1f", attempt.getScore(), attempt.getTotalMarks()));
        } else {
            holder.tvScore.setText("Recorded");
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAttemptClick(attempt);
            }
        });
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvScore;
        TextView tvStudent;
        TextView tvTime;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = (TextView) itemView.findViewById(R.id.tvRecentAttemptTitle);
            this.tvStudent = (TextView) itemView.findViewById(R.id.tvRecentAttemptStudent);
            this.tvTime = (TextView) itemView.findViewById(R.id.tvRecentAttemptTime);
            this.tvScore = (TextView) itemView.findViewById(R.id.tvRecentAttemptScore);
        }
    }
}
