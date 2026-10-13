package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.HistoryAttemptModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class StudentHistoryAdapter extends RecyclerView.Adapter<StudentHistoryAdapter.ViewHolder> {
    private final List<HistoryAttemptModel> items = new ArrayList();
    private final OnHistoryClickListener listener;

    /* loaded from: classes7.dex */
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

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_history, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final HistoryAttemptModel item = this.items.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvSubject.setText(item.getSubject());
        holder.tvDate.setText("Submitted: " + item.getSubmissionTime());
        if (item.isResultPublished()) {
            if (item.getScore() != null && item.getTotalMarks() != null) {
                holder.tvScore.setText("Score: " + item.getScore() + " / " + item.getTotalMarks());
            } else {
                holder.tvScore.setText("Score: Evaluated");
            }
            holder.tvScore.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary));
            holder.tvStatusBadge.setText("Published");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_success));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
        } else {
            holder.tvScore.setText("Results Pending Release");
            holder.tvScore.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.tvStatusBadge.setText("Unpublished");
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_hint));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.StudentHistoryAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                StudentHistoryAdapter.this.m7519x80300148(item, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7519x80300148(HistoryAttemptModel item, View v) {
        if (this.listener != null) {
            this.listener.onHistoryClick(item);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate;
        TextView tvScore;
        TextView tvStatusBadge;
        TextView tvSubject;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = (TextView) itemView.findViewById(R.id.tvHistoryTitle);
            this.tvSubject = (TextView) itemView.findViewById(R.id.tvHistorySubject);
            this.tvDate = (TextView) itemView.findViewById(R.id.tvHistoryDate);
            this.tvScore = (TextView) itemView.findViewById(R.id.tvHistoryScore);
            this.tvStatusBadge = (TextView) itemView.findViewById(R.id.tvHistoryStatusBadge);
        }
    }
}
