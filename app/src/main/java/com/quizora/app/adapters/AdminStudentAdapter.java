package com.quizora.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.quizora.app.R;
import com.quizora.app.models.UserModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/* loaded from: classes7.dex */
public class AdminStudentAdapter extends RecyclerView.Adapter<AdminStudentAdapter.ViewHolder> {
    private final OnStudentActionListener listener;
    private final List<UserModel> originalList = new ArrayList();
    private final List<UserModel> filteredList = new ArrayList();
    private SortOption currentSort = SortOption.NAME_ASC;

    /* loaded from: classes7.dex */
    public interface OnStudentActionListener {
        void onApprove(UserModel student);

        void onReject(UserModel student);

        void onStudentClick(UserModel student);
    }

    /* loaded from: classes7.dex */
    public enum SortOption {
        NAME_ASC,
        NAME_DESC,
        CLASS_NAME,
        STATUS
    }

    public AdminStudentAdapter(OnStudentActionListener listener) {
        this.listener = listener;
    }

    public void setData(List<UserModel> list) {
        this.originalList.clear();
        if (list != null) {
            this.originalList.addAll(list);
        }
        applyFilter("", "ALL");
    }

    public void setSortOption(SortOption sortOption) {
        this.currentSort = sortOption;
        sortList(this.filteredList);
        notifyDataSetChanged();
    }

    public SortOption getCurrentSort() {
        return this.currentSort;
    }

    public void applyFilter(String query, String statusFilter) {
        applyFilter(query, statusFilter, null);
    }

    public void applyFilter(String query, String statusFilter, Integer classIdFilter) {
        this.filteredList.clear();
        String q = query != null ? query.toLowerCase().trim() : "";
        for (UserModel user : this.originalList) {
            boolean matchesQuery = true;
            if (!q.isEmpty()) {
                String fullName = user.getFullName() != null ? user.getFullName().toLowerCase() : "";
                String email = user.getEmail() != null ? user.getEmail().toLowerCase() : "";
                String className = user.getClassName() != null ? user.getClassName().toLowerCase() : "";
                String mobile = user.getMobileNumber() != null ? user.getMobileNumber().toLowerCase() : "";
                matchesQuery = fullName.contains(q) || email.contains(q) || className.contains(q) || mobile.contains(q);
            }
            boolean matchesStatus = true;
            if (statusFilter != null && !statusFilter.isEmpty() && !"ALL".equalsIgnoreCase(statusFilter)) {
                String approval = user.getApprovalStatus() != null ? user.getApprovalStatus().toUpperCase() : "";
                String status = user.getStatus() != null ? user.getStatus().toUpperCase() : "ACTIVE";
                if ("ACTIVE".equalsIgnoreCase(statusFilter)) {
                    matchesStatus = "ACTIVE".equals(status) && "APPROVED".equals(approval);
                } else if ("INACTIVE".equalsIgnoreCase(statusFilter)) {
                    matchesStatus = !"ACTIVE".equals(status) || "REJECTED".equals(approval);
                } else if ("PENDING".equalsIgnoreCase(statusFilter)) {
                    matchesStatus = "PENDING".equals(approval);
                } else if ("APPROVED".equalsIgnoreCase(statusFilter)) {
                    matchesStatus = "APPROVED".equals(approval);
                }
            }
            boolean matchesClass = true;
            if (classIdFilter != null && classIdFilter > 0) {
                matchesClass = user.getClassId() != null && user.getClassId().intValue() == classIdFilter.intValue();
            }
            if (matchesQuery && matchesStatus && matchesClass) {
                this.filteredList.add(user);
            }
        }
        sortList(this.filteredList);
        notifyDataSetChanged();
    }

    private void sortList(List<UserModel> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Collections.sort(list, new Comparator() { // from class: com.quizora.app.adapters.AdminStudentAdapter$$ExternalSyntheticLambda3
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return AdminStudentAdapter.this.m7510x92908664((UserModel) obj, (UserModel) obj2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ int m7510x92908664(UserModel u1, UserModel u2) {
        String c2;
        switch (this.currentSort.ordinal()) {
            case 1:
                String c1 = u2.getFullName();
                return c1.compareToIgnoreCase(u1.getFullName());
            case 2:
                String s1 = u1.getClassName();
                String c12 = s1 != null ? u1.getClassName() : "";
                c2 = u2.getClassName() != null ? u2.getClassName() : "";
                int classCompare = c12.compareToIgnoreCase(c2);
                return classCompare != 0 ? classCompare : u1.getFullName().compareToIgnoreCase(u2.getFullName());
            case 3:
                String s12 = (u1.getApprovalStatus() != null ? u1.getApprovalStatus() : "") + (u1.getStatus() != null ? u1.getStatus() : "");
                StringBuilder append = new StringBuilder().append(u2.getApprovalStatus() != null ? u2.getApprovalStatus() : "");
                c2 = u2.getStatus() != null ? u2.getStatus() : "";
                String s2 = append.append(c2).toString();
                int statusCompare = s12.compareToIgnoreCase(s2);
                return statusCompare != 0 ? statusCompare : u1.getFullName().compareToIgnoreCase(u2.getFullName());
            default:
                return u1.getFullName().compareToIgnoreCase(u2.getFullName());
        }
    }

    public int getFilteredCount() {
        return this.filteredList.size();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_student, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final UserModel student = this.filteredList.get(position);
        Context ctx = holder.itemView.getContext();
        holder.tvName.setText(student.getFullName());
        holder.tvEmail.setText(student.getEmail());
        String classStr = student.getClassName();
        if (classStr != null && !classStr.isEmpty()) {
            holder.tvClass.setText(classStr + ((student.getAcademicYear() == null || student.getAcademicYear().isEmpty()) ? "" : " (" + student.getAcademicYear() + ")"));
            holder.tvClass.setVisibility(0);
        } else {
            holder.tvClass.setText("Unassigned Class");
            holder.tvClass.setVisibility(0);
        }
        holder.tvStatus.setText("Status: " + student.getStatus());
        String approval = student.getApprovalStatus();
        if ("APPROVED".equalsIgnoreCase(approval)) {
            holder.tvBadge.setText("APPROVED");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvBadge.setTextColor(ctx.getResources().getColor(R.color.status_success));
            holder.layoutPendingActions.setVisibility(8);
        } else if ("REJECTED".equalsIgnoreCase(approval)) {
            holder.tvBadge.setText("REJECTED");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_danger);
            holder.tvBadge.setTextColor(ctx.getResources().getColor(R.color.status_danger));
            holder.layoutPendingActions.setVisibility(8);
        } else {
            holder.tvBadge.setText("PENDING");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            holder.tvBadge.setTextColor(ctx.getResources().getColor(R.color.status_warning));
            holder.layoutPendingActions.setVisibility(0);
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminStudentAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminStudentAdapter.this.m7507x84030e56(student, view);
            }
        });
        holder.btnQuickApprove.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminStudentAdapter$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminStudentAdapter.this.m7508x838ca857(student, view);
            }
        });
        holder.btnQuickReject.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminStudentAdapter$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminStudentAdapter.this.m7509x83164258(student, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7507x84030e56(UserModel student, View v) {
        if (this.listener != null) {
            this.listener.onStudentClick(student);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7508x838ca857(UserModel student, View v) {
        if (this.listener != null) {
            this.listener.onApprove(student);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7509x83164258(UserModel student, View v) {
        if (this.listener != null) {
            this.listener.onReject(student);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.filteredList.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialButton btnQuickApprove;
        MaterialButton btnQuickReject;
        View layoutPendingActions;
        TextView tvBadge;
        TextView tvClass;
        TextView tvEmail;
        TextView tvName;
        TextView tvStatus;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = (TextView) itemView.findViewById(R.id.tvStudentItemName);
            this.tvEmail = (TextView) itemView.findViewById(R.id.tvStudentItemEmail);
            this.tvClass = (TextView) itemView.findViewById(R.id.tvStudentItemClass);
            this.tvStatus = (TextView) itemView.findViewById(R.id.tvStudentItemStatus);
            this.tvBadge = (TextView) itemView.findViewById(R.id.tvStudentItemApprovalBadge);
            this.layoutPendingActions = itemView.findViewById(R.id.layoutPendingActions);
            this.btnQuickApprove = (MaterialButton) itemView.findViewById(R.id.btnQuickApprove);
            this.btnQuickReject = (MaterialButton) itemView.findViewById(R.id.btnQuickReject);
        }
    }
}
