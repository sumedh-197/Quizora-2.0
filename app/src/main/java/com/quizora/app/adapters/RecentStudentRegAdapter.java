package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.AdminDashboardModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class RecentStudentRegAdapter extends RecyclerView.Adapter<RecentStudentRegAdapter.ViewHolder> {
    private final List<AdminDashboardModel.RecentStudent> items = new ArrayList();
    private final OnStudentClickListener listener;

    /* loaded from: classes7.dex */
    public interface OnStudentClickListener {
        void onStudentClick(AdminDashboardModel.RecentStudent student);
    }

    public RecentStudentRegAdapter(OnStudentClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AdminDashboardModel.RecentStudent> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_student_reg, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final AdminDashboardModel.RecentStudent student = this.items.get(position);
        holder.tvName.setText(student.getFullName());
        holder.tvEmail.setText(student.getEmail());
        String classStr = student.getClassName();
        if (classStr != null && !classStr.isEmpty()) {
            holder.tvClass.setText("Class: " + classStr);
            holder.tvClass.setVisibility(0);
        } else {
            holder.tvClass.setVisibility(8);
        }
        String status = student.getApprovalStatus();
        if ("APPROVED".equalsIgnoreCase(status)) {
            holder.tvBadge.setText("APPROVED");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_success));
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            holder.tvBadge.setText("REJECTED");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_danger);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_danger));
        } else {
            holder.tvBadge.setText("PENDING");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_warning));
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.RecentStudentRegAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RecentStudentRegAdapter.this.m7518x8d22512d(student, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7518x8d22512d(AdminDashboardModel.RecentStudent student, View v) {
        if (this.listener != null) {
            this.listener.onStudentClick(student);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvBadge;
        TextView tvClass;
        TextView tvEmail;
        TextView tvName;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = (TextView) itemView.findViewById(R.id.tvRecentStudentName);
            this.tvEmail = (TextView) itemView.findViewById(R.id.tvRecentStudentEmail);
            this.tvClass = (TextView) itemView.findViewById(R.id.tvRecentStudentClass);
            this.tvBadge = (TextView) itemView.findViewById(R.id.tvRecentStudentStatusBadge);
        }
    }
}
