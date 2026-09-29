package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.ClassModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class AdminClassAdapter extends RecyclerView.Adapter<AdminClassAdapter.ViewHolder> {
    private final List<ClassModel> items = new ArrayList();
    private final OnClassClickListener listener;

    /* loaded from: classes7.dex */
    public interface OnClassClickListener {
        void onClassClick(ClassModel classModel);
    }

    public AdminClassAdapter(OnClassClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<ClassModel> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_class, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final ClassModel cm = this.items.get(position);
        holder.tvName.setText(cm.getClassName());
        holder.tvYear.setText("Academic Year: " + cm.getAcademicYear());
        int count = cm.getStudentCount() != null ? cm.getStudentCount().intValue() : 0;
        holder.tvCount.setText(count + (count == 1 ? " Student" : " Students"));
        String dept = cm.getDepartment();
        if (dept != null && !dept.trim().isEmpty()) {
            holder.tvDept.setText("Dept: " + dept.trim());
            holder.tvDept.setVisibility(0);
        } else {
            holder.tvDept.setVisibility(8);
        }
        if (cm.isActive()) {
            holder.tvBadge.setText("ACTIVE");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_success));
        } else {
            holder.tvBadge.setText("INACTIVE");
            holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_danger);
            holder.tvBadge.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.status_danger));
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.AdminClassAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminClassAdapter.this.m7504x27d81ab8(cm, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7504x27d81ab8(ClassModel cm, View v) {
        if (this.listener != null) {
            this.listener.onClassClick(cm);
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
        TextView tvCount;
        TextView tvDept;
        TextView tvName;
        TextView tvYear;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = (TextView) itemView.findViewById(R.id.tvClassName);
            this.tvYear = (TextView) itemView.findViewById(R.id.tvClassAcademicYear);
            this.tvCount = (TextView) itemView.findViewById(R.id.tvClassStudentCount);
            this.tvDept = (TextView) itemView.findViewById(R.id.tvClassDepartment);
            this.tvBadge = (TextView) itemView.findViewById(R.id.tvClassStatusBadge);
        }
    }
}
