package com.quizora.app.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.TestAttemptPayload;
import java.util.List;

public class QuestionGridAdapter extends RecyclerView.Adapter<QuestionGridAdapter.ViewHolder> {
    private int currentIndex = 0;
    private final OnQuestionSelectedListener listener;
    private final List<TestAttemptPayload.AttemptQuestion> questions;

    public interface OnQuestionSelectedListener {
        void onQuestionSelected(int index);
    }

    public QuestionGridAdapter(List<TestAttemptPayload.AttemptQuestion> questions, int currentIndex, OnQuestionSelectedListener listener) {
        this.questions = questions;
        this.currentIndex = currentIndex;
        this.listener = listener;
    }

    public void setCurrentIndex(int index) {
        this.currentIndex = index;
        notifyDataSetChanged();
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question_grid, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        TestAttemptPayload.AttemptQuestion q = this.questions.get(position);
        holder.tvNumber.setText(String.valueOf(position + 1));

        boolean isAnswered = q.getSelectedOptionIds() != null && !q.getSelectedOptionIds().isEmpty();
        boolean isCurrent = (position == this.currentIndex);
        boolean isMarked = q.isMarkedForReview();

        if (isCurrent) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_current);
            holder.tvNumber.setTextColor(Color.WHITE);
        } else if (isMarked) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_review);
            holder.tvNumber.setTextColor(Color.parseColor("#B45309")); // Dark amber for readability
        } else if (isAnswered) {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_answered);
            holder.tvNumber.setTextColor(Color.parseColor("#047857")); // Dark emerald for readability
        } else {
            holder.tvNumber.setBackgroundResource(R.drawable.bg_grid_unanswered);
            holder.tvNumber.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
        }

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && this.listener != null) {
                this.listener.onQuestionSelected(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.questions != null ? this.questions.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public final TextView tvNumber;

        public ViewHolder(View itemView) {
            super(itemView);
            this.tvNumber = itemView.findViewById(R.id.tvGridNumber);
        }
    }
}
