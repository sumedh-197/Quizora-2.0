package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.AdminQuestionModel;
import java.util.ArrayList;
import java.util.List;

public class AdminQuestionAdapter extends RecyclerView.Adapter<AdminQuestionAdapter.ViewHolder> {
    private final OnQuestionActionListener listener;
    private final List<AdminQuestionModel> allItems = new ArrayList<>();
    private final List<AdminQuestionModel> filteredItems = new ArrayList<>();
    private boolean canEdit = true;
    private boolean canDelete = true;

    public interface OnQuestionActionListener {
        void onEdit(AdminQuestionModel question);
        void onDuplicate(AdminQuestionModel question);
        void onDelete(AdminQuestionModel question);
        void onView(AdminQuestionModel question);
    }

    public AdminQuestionAdapter(OnQuestionActionListener listener) {
        this.listener = listener;
    }

    public void setPermissions(boolean canEdit, boolean canDelete) {
        this.canEdit = canEdit;
        this.canDelete = canDelete;
        notifyDataSetChanged();
    }

    public void setData(List<AdminQuestionModel> questions) {
        this.allItems.clear();
        if (questions != null) {
            this.allItems.addAll(questions);
        }
        this.filteredItems.clear();
        this.filteredItems.addAll(this.allItems);
        notifyDataSetChanged();
    }

    public void applyFilter(String query) {
        this.filteredItems.clear();
        String q = query != null ? query.trim().toLowerCase() : "";
        for (AdminQuestionModel item : this.allItems) {
            boolean matches = q.isEmpty()
                    || (item.getQuestionText() != null && item.getQuestionText().toLowerCase().contains(q))
                    || (item.getTopic() != null && item.getTopic().toLowerCase().contains(q));
            if (matches) {
                this.filteredItems.add(item);
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return this.filteredItems.size();
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_question, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        final AdminQuestionModel item = this.filteredItems.get(position);
        holder.tvOrderBadge.setText("Q" + item.getQuestionOrder());
        holder.tvType.setText(item.getQuestionType() != null ? item.getQuestionType().replace("_", " ") : "MCQ");
        holder.tvMarks.setText(item.getMarks() + (item.getMarks() == 1.0d ? " Mark" : " Marks"));
        holder.tvText.setText(item.getQuestionText());

        String meta = "";
        if (item.getTopic() != null && !item.getTopic().isEmpty()) {
            meta = "Topic: " + item.getTopic() + "  ";
        }
        if (item.getDifficulty() != null && !item.getDifficulty().isEmpty()) {
            meta = meta + "Level: " + item.getDifficulty();
        }
        holder.tvTopic.setText(meta);
        holder.tvTopic.setVisibility(meta.isEmpty() ? View.GONE : View.VISIBLE);

        holder.layoutOptions.removeAllViews();
        if (item.getOptions() != null) {
            char labelChar = 'A';
            for (AdminQuestionModel.OptionItem opt : item.getOptions()) {
                TextView tvOpt = new TextView(holder.itemView.getContext());
                tvOpt.setTextSize(13.0f);
                String prefix = "(" + labelChar + ") ";
                tvOpt.setText(prefix + opt.getOptionText() + (opt.isCorrect() ? "  ✓" : ""));
                if (opt.isCorrect()) {
                    tvOpt.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_success));
                    tvOpt.setTypeface(null, 1);
                } else {
                    tvOpt.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.text_secondary));
                    tvOpt.setTypeface(null, 0);
                }
                tvOpt.setPadding(0, 2, 0, 2);
                holder.layoutOptions.addView(tvOpt);
                labelChar = (char) (labelChar + 1);
            }
        }

        holder.btnDuplicate.setVisibility(this.canEdit ? View.VISIBLE : View.GONE);
        holder.btnEdit.setVisibility(this.canEdit ? View.VISIBLE : View.GONE);
        holder.btnDelete.setVisibility(this.canDelete ? View.VISIBLE : View.GONE);

        holder.btnDuplicate.setOnClickListener(v -> {
            if (listener != null) listener.onDuplicate(item);
        });

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEdit(item);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(item);
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onView(item);
        });
    }

    @Override
    public int getItemCount() {
        return this.filteredItems.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageButton btnDuplicate;
        ImageButton btnDelete;
        ImageButton btnEdit;
        LinearLayout layoutOptions;
        TextView tvMarks;
        TextView tvOrderBadge;
        TextView tvText;
        TextView tvTopic;
        TextView tvType;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvOrderBadge = itemView.findViewById(R.id.tvQuestionOrderBadge);
            this.tvType = itemView.findViewById(R.id.tvQuestionType);
            this.tvMarks = itemView.findViewById(R.id.tvQuestionMarks);
            this.tvText = itemView.findViewById(R.id.tvQuestionText);
            this.tvTopic = itemView.findViewById(R.id.tvQuestionTopic);
            this.layoutOptions = itemView.findViewById(R.id.layoutOptionsContainer);
            this.btnDuplicate = itemView.findViewById(R.id.btnDuplicateQuestion);
            this.btnEdit = itemView.findViewById(R.id.btnEditQuestion);
            this.btnDelete = itemView.findViewById(R.id.btnDeleteQuestion);
        }
    }
}
