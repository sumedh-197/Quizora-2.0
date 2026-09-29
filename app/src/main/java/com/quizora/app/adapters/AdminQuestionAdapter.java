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

/* loaded from: classes7.dex */
public class AdminQuestionAdapter extends RecyclerView.Adapter<AdminQuestionAdapter.ViewHolder> {
    private final OnQuestionActionListener listener;
    private final List<AdminQuestionModel> allItems = new ArrayList();
    private final List<AdminQuestionModel> filteredItems = new ArrayList();
    private boolean canEdit = true;
    private boolean canDelete = true;

    /* loaded from: classes7.dex */
    public interface OnQuestionActionListener {
        void onDelete(AdminQuestionModel question);

        void onEdit(AdminQuestionModel question);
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
            boolean matches = q.isEmpty() || item.getQuestionText().toLowerCase().contains(q) || item.getTopic().toLowerCase().contains(q);
            if (matches) {
                this.filteredItems.add(item);
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return this.filteredItems.size();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_question, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final AdminQuestionModel item = this.filteredItems.get(position);
        holder.tvOrderBadge.setText("Q" + item.getQuestionOrder());
        holder.tvType.setText(item.getQuestionType().replace("_", " "));
        holder.tvMarks.setText(item.getMarks() + (item.getMarks() == 1.0d ? " Mark" : " Marks"));
        holder.tvText.setText(item.getQuestionText());
        String meta = item.getTopic().isEmpty() ? "" : "Topic: " + item.getTopic() + "  ";
        if (!item.getDifficulty().isEmpty()) {
            meta = meta + "Level: " + item.getDifficulty();
        }
        holder.tvTopic.setText(meta);
        holder.tvTopic.setVisibility(meta.isEmpty() ? 8 : 0);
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
        holder.btnEdit.setVisibility(this.canEdit ? 0 : 8);
        holder.btnDelete.setVisibility(this.canDelete ? 0 : 8);
        holder.btnEdit.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminQuestionAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminQuestionAdapter.this.m7505xde19c4e8(item, view);
            }
        });
        holder.btnDelete.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminQuestionAdapter$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminQuestionAdapter.this.m7506xcfc36b07(item, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7505xde19c4e8(AdminQuestionModel item, View v) {
        if (this.listener != null) {
            this.listener.onEdit(item);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7506xcfc36b07(AdminQuestionModel item, View v) {
        if (this.listener != null) {
            this.listener.onDelete(item);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.filteredItems.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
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
            this.tvOrderBadge = (TextView) itemView.findViewById(R.id.tvQuestionOrderBadge);
            this.tvType = (TextView) itemView.findViewById(R.id.tvQuestionType);
            this.tvMarks = (TextView) itemView.findViewById(R.id.tvQuestionMarks);
            this.tvText = (TextView) itemView.findViewById(R.id.tvQuestionText);
            this.tvTopic = (TextView) itemView.findViewById(R.id.tvQuestionTopic);
            this.layoutOptions = (LinearLayout) itemView.findViewById(R.id.layoutOptionsContainer);
            this.btnEdit = (ImageButton) itemView.findViewById(R.id.btnEditQuestion);
            this.btnDelete = (ImageButton) itemView.findViewById(R.id.btnDeleteQuestion);
        }
    }
}
