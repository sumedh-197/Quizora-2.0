package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.StudentDashboardModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class RecentAttemptsAdapter extends RecyclerView.Adapter<RecentAttemptsAdapter.ViewHolder> {
    private final List<StudentDashboardModel.RecentAttempt> items = new ArrayList();
    private final OnItemClickListener listener;

    /* loaded from: classes7.dex */
    public interface OnItemClickListener {
        void onItemClick(StudentDashboardModel.RecentAttempt item);
    }

    public RecentAttemptsAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<StudentDashboardModel.RecentAttempt> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_attempt, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final StudentDashboardModel.RecentAttempt item = this.items.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvSubject.setText(item.getSubject());
        holder.tvSubmissionDate.setText("Submitted: " + item.getSubmissionTime());
        if (item.isResultPublished()) {
            if (item.getScore() != null && item.getTotalMarks() != null) {
                holder.tvScore.setText("Score: " + item.getScore() + " / " + item.getTotalMarks());
            } else {
                holder.tvScore.setText("Score: Evaluated");
            }
            holder.tvScore.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.brand_primary));
            holder.tvScore.setVisibility(0);
        } else {
            holder.tvScore.setText("Results Pending Release");
            holder.tvScore.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.text_secondary));
            holder.tvScore.setVisibility(0);
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.RecentAttemptsAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RecentAttemptsAdapter.this.m7517xa9b39760(item, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7517xa9b39760(StudentDashboardModel.RecentAttempt item, View v) {
        if (this.listener != null) {
            this.listener.onItemClick(item);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvScore;
        TextView tvSubject;
        TextView tvSubmissionDate;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = (TextView) itemView.findViewById(R.id.tvRecentTitle);
            this.tvSubject = (TextView) itemView.findViewById(R.id.tvRecentSubject);
            this.tvSubmissionDate = (TextView) itemView.findViewById(R.id.tvRecentDate);
            this.tvScore = (TextView) itemView.findViewById(R.id.tvRecentScore);
        }
    }
}
