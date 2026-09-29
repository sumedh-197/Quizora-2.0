package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.AdminTestModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class AdminTestAdapter extends RecyclerView.Adapter<AdminTestAdapter.ViewHolder> {
    private final List<AdminTestModel> allItems = new ArrayList();
    private final List<AdminTestModel> filteredItems = new ArrayList();
    private final OnTestClickListener listener;

    /* loaded from: classes7.dex */
    public interface OnTestClickListener {
        void onTestClick(AdminTestModel test);
    }

    public AdminTestAdapter(OnTestClickListener listener) {
        this.listener = listener;
    }

    public void setData(List<AdminTestModel> tests) {
        this.allItems.clear();
        if (tests != null) {
            this.allItems.addAll(tests);
        }
        this.filteredItems.clear();
        this.filteredItems.addAll(this.allItems);
        notifyDataSetChanged();
    }

    public void applyFilter(String query, String statusFilter) {
        this.filteredItems.clear();
        String q = query != null ? query.trim().toLowerCase() : "";
        for (AdminTestModel t : this.allItems) {
            boolean matchesStatus = "ALL".equalsIgnoreCase(statusFilter) || t.getStatus().equalsIgnoreCase(statusFilter);
            boolean matchesQuery = q.isEmpty() || t.getTitle().toLowerCase().contains(q) || t.getSubject().toLowerCase().contains(q);
            if (matchesStatus && matchesQuery) {
                this.filteredItems.add(t);
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return this.filteredItems.size();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_test, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final AdminTestModel item = this.filteredItems.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvSubject.setText(item.getSubject());
        holder.tvScheduleMode.setText(item.getScheduleMode() + " (" + item.getDurationMinutes() + " mins)");
        holder.tvQuestionsCount.setText(item.getQuestionCount() + " Qs (" + item.getTotalMarks() + " Marks)");
        holder.tvAssignedCount.setText(item.getAssignedStudentCount() + " Assigned");
        holder.tvAttemptsCount.setText(item.getAttemptCount() + " Submissions");
        String schedDates = "Starts: " + item.getStartTime() + " | Ends: " + item.getEndTime();
        holder.tvScheduleDates.setText(schedDates);
        String status = item.getStatus() != null ? item.getStatus().toUpperCase() : "DRAFT";
        holder.tvStatusBadge.setText(status);
        if ("LIVE".equals(status)) {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvStatusBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_success));
        } else if ("PUBLISHED".equals(status)) {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
            holder.tvStatusBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.brand_primary));
        } else if ("DRAFT".equals(status)) {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            holder.tvStatusBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_warning));
        } else {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            holder.tvStatusBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.text_secondary));
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminTestAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminTestAdapter.this.m7514xafb5ea3c(item, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7514xafb5ea3c(AdminTestModel item, View v) {
        if (this.listener != null) {
            this.listener.onTestClick(item);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.filteredItems.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAssignedCount;
        TextView tvAttemptsCount;
        TextView tvQuestionsCount;
        TextView tvScheduleDates;
        TextView tvScheduleMode;
        TextView tvStatusBadge;
        TextView tvSubject;
        TextView tvTitle;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = (TextView) itemView.findViewById(R.id.tvAdminTestTitle);
            this.tvSubject = (TextView) itemView.findViewById(R.id.tvAdminTestSubject);
            this.tvScheduleMode = (TextView) itemView.findViewById(R.id.tvAdminTestScheduleMode);
            this.tvStatusBadge = (TextView) itemView.findViewById(R.id.tvAdminTestStatusBadge);
            this.tvQuestionsCount = (TextView) itemView.findViewById(R.id.tvAdminTestQuestionsCount);
            this.tvAssignedCount = (TextView) itemView.findViewById(R.id.tvAdminTestAssignedCount);
            this.tvAttemptsCount = (TextView) itemView.findViewById(R.id.tvAdminTestAttemptsCount);
            this.tvScheduleDates = (TextView) itemView.findViewById(R.id.tvAdminTestScheduleDates);
        }
    }
}
