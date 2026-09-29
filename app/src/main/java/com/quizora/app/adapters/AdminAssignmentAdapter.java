package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.AdminAssignmentModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class AdminAssignmentAdapter extends RecyclerView.Adapter<AdminAssignmentAdapter.ViewHolder> {
    private final List<AdminAssignmentModel> allItems = new ArrayList();
    private final List<AdminAssignmentModel> filteredItems = new ArrayList();

    private String currentStatusFilter = "ALL";
    private String currentQuery = "";

    public void setData(List<AdminAssignmentModel> assignments) {
        this.allItems.clear();
        if (assignments != null) {
            this.allItems.addAll(assignments);
        }
        applyFilters();
    }

    public void applyFilter(String query) {
        this.currentQuery = query != null ? query.trim().toLowerCase() : "";
        applyFilters();
    }

    public void filter(String statusFilter, String query) {
        this.currentStatusFilter = statusFilter != null ? statusFilter.trim().toUpperCase() : "ALL";
        this.currentQuery = query != null ? query.trim().toLowerCase() : "";
        applyFilters();
    }

    private void applyFilters() {
        this.filteredItems.clear();
        for (AdminAssignmentModel item : this.allItems) {
            String status = item.getAttemptStatus();
            if (status == null || status.isEmpty()) {
                status = "NOT_ATTEMPTED";
            } else {
                status = status.toUpperCase();
            }

            boolean matchesStatus = "ALL".equalsIgnoreCase(this.currentStatusFilter);
            if (!matchesStatus) {
                if ("COMPLETED".equalsIgnoreCase(this.currentStatusFilter)) {
                    matchesStatus = "SUBMITTED".equals(status) || "EVALUATED".equals(status) || "COMPLETED".equals(status);
                } else if ("NOT_ATTEMPTED".equalsIgnoreCase(this.currentStatusFilter)) {
                    matchesStatus = "NOT_ATTEMPTED".equals(status) || "NOT STARTED".equals(status);
                } else if ("IN_PROGRESS".equalsIgnoreCase(this.currentStatusFilter)) {
                    matchesStatus = "IN_PROGRESS".equals(status);
                } else {
                    matchesStatus = status.contains(this.currentStatusFilter);
                }
            }

            boolean matchesQuery = this.currentQuery.isEmpty() 
                    || item.getFullName().toLowerCase().contains(this.currentQuery) 
                    || item.getEmail().toLowerCase().contains(this.currentQuery) 
                    || item.getClassName().toLowerCase().contains(this.currentQuery)
                    || item.getMobileNumber().contains(this.currentQuery);

            if (matchesStatus && matchesQuery) {
                this.filteredItems.add(item);
            }
        }
        notifyDataSetChanged();
    }

    public int getFilteredCount() {
        return this.filteredItems.size();
    }

    public int getTotalCount() {
        return this.allItems.size();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_assignment, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        String classInfo;
        AdminAssignmentModel item = this.filteredItems.get(position);
        holder.tvName.setText(item.getFullName());
        
        String contactInfo = item.getEmail();
        if (!item.getMobileNumber().isEmpty()) {
            contactInfo = contactInfo.isEmpty() ? item.getMobileNumber() : contactInfo + " • " + item.getMobileNumber();
        }
        holder.tvEmail.setText(contactInfo);
        
        String classInfo2 = "Class: " + item.getClassName();
        String source = item.getAssignmentSource();
        if ("GROUP".equalsIgnoreCase(source)) {
            String gName = item.getSourceGroupName();
            classInfo = classInfo2 + " • Group" + (!gName.isEmpty() ? " (" + gName + ")" : "");
        } else if ("CLASS".equalsIgnoreCase(source)) {
            classInfo = classInfo2 + " • Class Assignment";
        } else {
            classInfo = classInfo2 + " • Direct";
        }
        holder.tvClass.setText(classInfo);
        
        String rawStatus = item.getAttemptStatus();
        if (rawStatus == null || rawStatus.isEmpty() || "NOT_ATTEMPTED".equalsIgnoreCase(rawStatus)) {
            holder.tvAttemptStatus.setText("NOT ATTEMPTED");
            holder.tvAttemptStatus.setBackgroundResource(R.drawable.bg_badge_warning);
            holder.tvAttemptStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.text_secondary));
            holder.tvScoreInfo.setVisibility(8);
            return;
        }
        
        if ("SUBMITTED".equalsIgnoreCase(rawStatus) || "EVALUATED".equalsIgnoreCase(rawStatus)) {
            holder.tvAttemptStatus.setText("COMPLETED");
            holder.tvAttemptStatus.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvAttemptStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_success));
            
            StringBuilder sb = new StringBuilder();
            if (item.getScore() != null) {
                sb.append("Score: ").append(item.getScore());
                if (item.getPercentage() != null) {
                    sb.append(" (").append(String.format("%.1f", item.getPercentage())).append("%)");
                }
            }
            if (!item.getSubmissionTime().isEmpty()) {
                if (sb.length() > 0) sb.append(" • ");
                sb.append("Submitted: ").append(item.getSubmissionTime());
            }
            if (sb.length() > 0) {
                holder.tvScoreInfo.setText(sb.toString());
                holder.tvScoreInfo.setVisibility(0);
            } else {
                holder.tvScoreInfo.setVisibility(8);
            }
            return;
        }
        
        if ("IN_PROGRESS".equalsIgnoreCase(rawStatus)) {
            holder.tvAttemptStatus.setText("IN PROGRESS");
            holder.tvAttemptStatus.setBackgroundResource(R.drawable.bg_badge_info);
            holder.tvAttemptStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.brand_primary));
            holder.tvScoreInfo.setVisibility(8);
            return;
        }
        
        // TIMED_OUT or other
        holder.tvAttemptStatus.setText(rawStatus.toUpperCase());
        holder.tvAttemptStatus.setBackgroundResource(R.drawable.bg_badge_danger);
        holder.tvAttemptStatus.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_danger));
        if (item.getScore() != null) {
            holder.tvScoreInfo.setText("Score: " + item.getScore() + (item.getPercentage() != null ? " (" + String.format("%.1f", item.getPercentage()) + "%)" : ""));
            holder.tvScoreInfo.setVisibility(0);
        } else {
            holder.tvScoreInfo.setVisibility(8);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.filteredItems.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAttemptStatus;
        TextView tvClass;
        TextView tvEmail;
        TextView tvName;
        TextView tvScoreInfo;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = (TextView) itemView.findViewById(R.id.tvAssignStudentName);
            this.tvEmail = (TextView) itemView.findViewById(R.id.tvAssignStudentEmail);
            this.tvClass = (TextView) itemView.findViewById(R.id.tvAssignClassName);
            this.tvAttemptStatus = (TextView) itemView.findViewById(R.id.tvAssignAttemptStatus);
            this.tvScoreInfo = (TextView) itemView.findViewById(R.id.tvAssignScoreInfo);
        }
    }
}
