package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.TestAttemptPayload;
import java.util.List;

/* loaded from: classes7.dex */
public class QuestionGridAdapter extends RecyclerView.Adapter<QuestionGridAdapter.ViewHolder> {
    private int currentIndex;
    private final OnQuestionSelectedListener listener;
    private final List<TestAttemptPayload.AttemptQuestion> questions;

    /* loaded from: classes7.dex */
    public interface OnQuestionSelectedListener {
        void onQuestionSelected(int index);
    }

    public QuestionGridAdapter(List<TestAttemptPayload.AttemptQuestion> questions, int currentIndex, OnQuestionSelectedListener listener) {
        this.currentIndex = 0;
        this.questions = questions;
        this.currentIndex = currentIndex;
        this.listener = listener;
    }

    public void setCurrentIndex(int index) {
        this.currentIndex = index;
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question_grid, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, final int position) {
        TestAttemptPayload.AttemptQuestion q = this.questions.get(position);
        holder.tvNumber.setText(String.valueOf(position + 1));
        boolean isAnswered = false;
        boolean isCurrent = position == this.currentIndex;
        if (q.getSelectedOptionIds() != null && !q.getSelectedOptionIds().isEmpty()) {
            isAnswered = true;
        }
        boolean isMarked = q.isMarkedForReview();
        if (isCurrent) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_current);
            holder.tvNumber.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.white));
        } else if (isMarked) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_review);
            holder.tvNumber.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.white));
        } else if (isAnswered) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_answered);
            holder.tvNumber.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.white));
        } else {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_unanswered);
            holder.tvNumber.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.text_primary));
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.QuestionGridAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                QuestionGridAdapter.this.m7516x8365fff5(position, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7516x8365fff5(int position, View v) {
        if (this.listener != null) {
            this.listener.onQuestionSelected(position);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        if (this.questions != null) {
            return this.questions.size();
        }
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNumber;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvNumber = (TextView) itemView.findViewById(R.id.tvGridNumber);
        }
    }
}
