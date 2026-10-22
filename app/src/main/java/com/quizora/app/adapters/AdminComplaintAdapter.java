package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.databinding.ItemAdminComplaintBinding;
import com.quizora.app.models.ComplaintModel;

import java.util.ArrayList;
import java.util.List;

public class AdminComplaintAdapter extends RecyclerView.Adapter<AdminComplaintAdapter.ViewHolder> {

    public interface OnComplaintClickListener {
        void onComplaintClick(ComplaintModel complaint);
    }

    private final List<ComplaintModel> complaints = new ArrayList<>();
    private final OnComplaintClickListener listener;

    public AdminComplaintAdapter(OnComplaintClickListener listener) {
        this.listener = listener;
    }

    public void setComplaints(List<ComplaintModel> list) {
        this.complaints.clear();
        if (list != null) {
            this.complaints.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminComplaintBinding binding = ItemAdminComplaintBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ComplaintModel item = complaints.get(position);

        String studentName = item.getStudentFullName();
        if (studentName.isEmpty()) {
            studentName = "Student #" + item.getId();
        }
        holder.binding.tvAdminStudentName.setText(studentName);

        String classStr = item.getClassName();
        if (classStr.isEmpty()) classStr = "No Class";
        holder.binding.tvAdminStudentClass.setText(classStr + " • " + item.getComplaintCode());

        holder.binding.tvAdminComplaintTitle.setText(item.getTitle());
        holder.binding.tvAdminComplaintDescription.setText(item.getDescription());
        holder.binding.tvAdminComplaintCategory.setText(item.getCategory().replace('_', ' '));

        String dateStr = item.getCreatedAt();
        if (dateStr.length() >= 10) {
            dateStr = dateStr.substring(0, 10);
        }
        holder.binding.tvAdminComplaintDate.setText(dateStr);

        int msgCount = item.getMessageCount();
        holder.binding.tvAdminComplaintMessagesCount.setText(msgCount > 1 ? msgCount + " messages" : "1 message");

        String status = item.getStatus();
        holder.binding.tvAdminComplaintStatus.setText(status);

        if ("OPEN".equalsIgnoreCase(status) || "PENDING".equalsIgnoreCase(status) || "IN_REVIEW".equalsIgnoreCase(status)) {
            holder.binding.tvAdminComplaintStatus.setText("OPEN");
            holder.binding.tvAdminComplaintStatus.getBackground().setTint(Color.parseColor("#F59E0B")); // Amber
            holder.binding.tvAdminComplaintStatus.setTextColor(Color.WHITE);
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            holder.binding.tvAdminComplaintStatus.setText("RESOLVED");
            holder.binding.tvAdminComplaintStatus.getBackground().setTint(Color.parseColor("#10B981")); // Green
            holder.binding.tvAdminComplaintStatus.setTextColor(Color.WHITE);
        } else {
            holder.binding.tvAdminComplaintStatus.setText("CLOSED");
            holder.binding.tvAdminComplaintStatus.getBackground().setTint(Color.parseColor("#64748B")); // Slate
            holder.binding.tvAdminComplaintStatus.setTextColor(Color.WHITE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onComplaintClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return complaints.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemAdminComplaintBinding binding;
        ViewHolder(ItemAdminComplaintBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
