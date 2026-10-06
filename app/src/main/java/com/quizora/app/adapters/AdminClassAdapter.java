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

    public interface OnClassClickListener {
        void onClassClick(ClassModel classModel);
        default void onDeleteClick(ClassModel classModel) {}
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
            holder.tvDept.setVisibility(View.VISIBLE);
        } else {
            holder.tvDept.setVisibility(View.GONE);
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
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClassClick(cm);
            }
        });
        if (holder.btnDelete != null) {
            holder.btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(cm);
                }
            });
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvBadge;
        TextView tvCount;
        TextView tvDept;
        TextView tvName;
        TextView tvYear;
        android.widget.ImageButton btnDelete;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvName = (TextView) itemView.findViewById(R.id.tvClassName);
            this.tvYear = (TextView) itemView.findViewById(R.id.tvClassAcademicYear);
            this.tvCount = (TextView) itemView.findViewById(R.id.tvClassStudentCount);
            this.tvDept = (TextView) itemView.findViewById(R.id.tvClassDepartment);
            this.tvBadge = (TextView) itemView.findViewById(R.id.tvClassStatusBadge);
            this.btnDelete = (android.widget.ImageButton) itemView.findViewById(R.id.btnDeleteClass);
        }
    }
}
