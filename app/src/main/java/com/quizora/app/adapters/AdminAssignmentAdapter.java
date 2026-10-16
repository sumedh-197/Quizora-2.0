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

public class AdminAssignmentAdapter extends RecyclerView.Adapter<AdminAssignmentAdapter.ViewHolder> {
    public interface OnUnassignClickListener {
        void onUnassignClick(AdminAssignmentModel assignment);
    }

    private final List<AdminAssignmentModel> allItems = new ArrayList<>();
    private final List<AdminAssignmentModel> filteredItems = new ArrayList<>();

    private String currentStatusFilter = "ALL";
    private String currentQuery = "";
    private OnUnassignClickListener unassignClickListener;
    private boolean isAssignmentEditable = true;

    public void setOnUnassignClickListener(OnUnassignClickListener listener) {
        this.unassignClickListener = listener;
    }

    public void setAssignmentEditable(boolean editable) {
        this.isAssignmentEditable = editable;
        notifyDataSetChanged();
    }

    public void setData(List<AdminAssignmentModel> assignments) {
        this.allItems.clear();
        if (assignments != null) {
            this.allItems.addAll(assignments);
            java.util.Collections.sort(this.allItems, (a1, a2) -> {
                String n1 = a1.getFullName() != null ? a1.getFullName() : "";
                String n2 = a2.getFullName() != null ? a2.getFullName() : "";
                int cmp = n1.compareToIgnoreCase(n2);
                if (cmp != 0) return cmp;
                return Integer.compare(a1.getAssignmentId(), a2.getAssignmentId());
            });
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

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_assignment, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        AdminAssignmentModel item = this.filteredItems.get(position);
        holder.tvName.setText(item.getFullName());
        holder.tvEmail.setText(item.getEmail() != null && !item.getEmail().isEmpty() ? item.getEmail() : "No email");
        
        if (holder.tvMobile != null) {
            String mobile = item.getMobileNumber();
            if (mobile != null && !mobile.trim().isEmpty()) {
                holder.tvMobile.setText("Mobile: " + mobile.trim());
                holder.tvMobile.setVisibility(View.VISIBLE);
            } else {
                holder.tvMobile.setText("Mobile: N/A");
                holder.tvMobile.setVisibility(View.VISIBLE);
            }
        }
        
        String classInfo = item.getClassName() != null && !item.getClassName().isEmpty() ? item.getClassName() : "Unassigned";
        holder.tvClass.setText(classInfo);

        if (holder.tvSourceDetails != null) {
            String source = item.getAssignmentSource();
            if ("GROUP".equalsIgnoreCase(source)) {
                String gName = item.getSourceGroupName();
                holder.tvSourceDetails.setText("Via Group" + (!gName.isEmpty() ? " (" + gName + ")" : ""));
            } else if ("CLASS".equalsIgnoreCase(source)) {
                holder.tvSourceDetails.setText("Via Class Roster");
            } else {
                holder.tvSourceDetails.setText("Direct Individual");
            }
        }

        if (holder.btnUnassign != null) {
            boolean hasAttempts = item.getAttemptId() > 0 || (!"NOT_ATTEMPTED".equalsIgnoreCase(item.getAttemptStatus()) && !item.getAttemptStatus().isEmpty());
            if (this.isAssignmentEditable && !hasAttempts && this.unassignClickListener != null) {
                holder.btnUnassign.setVisibility(View.VISIBLE);
                holder.btnUnassign.setOnClickListener(v -> {
                    if (this.unassignClickListener != null) {
                        this.unassignClickListener.onUnassignClick(item);
                    }
                });
            } else {
                holder.btnUnassign.setVisibility(View.GONE);
            }
        }
        
        // As requested in Requirement 3: Do not display NOT ATTEMPTED, COMPLETED, or IN PROGRESS badge on this card
        if (holder.tvAttemptStatus != null) {
            holder.tvAttemptStatus.setVisibility(View.GONE);
        }
        if (holder.tvScoreInfo != null) {
            holder.tvScoreInfo.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return this.filteredItems.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAttemptStatus;
        TextView tvClass;
        TextView tvEmail;
        TextView tvMobile;
        TextView tvName;
        TextView tvScoreInfo;
        TextView tvSourceDetails;
        View btnUnassign;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = itemView.findViewById(R.id.tvAssignStudentName);
            this.tvEmail = itemView.findViewById(R.id.tvAssignStudentEmail);
            this.tvMobile = itemView.findViewById(R.id.tvAssignStudentMobile);
            this.tvClass = itemView.findViewById(R.id.tvAssignClassName);
            this.tvAttemptStatus = itemView.findViewById(R.id.tvAssignAttemptStatus);
            this.tvScoreInfo = itemView.findViewById(R.id.tvAssignScoreInfo);
            this.tvSourceDetails = itemView.findViewById(R.id.tvAssignSourceDetails);
            this.btnUnassign = itemView.findViewById(R.id.btnUnassignStudent);
        }
    }
}
