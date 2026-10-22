package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemStudentComplaintBinding;
import com.quizora.app.models.ComplaintModel;

import java.util.ArrayList;
import java.util.List;

public class StudentComplaintAdapter extends RecyclerView.Adapter<StudentComplaintAdapter.ComplaintViewHolder> {

    public interface OnComplaintClickListener {
        void onComplaintClick(ComplaintModel complaint);
    }

    private final List<ComplaintModel> complaints = new ArrayList<>();
    private final OnComplaintClickListener listener;

    public StudentComplaintAdapter(OnComplaintClickListener listener) {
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
    public ComplaintViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemStudentComplaintBinding binding = ItemStudentComplaintBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ComplaintViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ComplaintViewHolder holder, int position) {
        ComplaintModel item = complaints.get(position);
        Context context = holder.itemView.getContext();

        holder.binding.tvItemComplaintCode.setText(item.getComplaintCode());
        holder.binding.tvItemComplaintTitle.setText(item.getTitle());
        holder.binding.tvItemComplaintDescription.setText(item.getDescription());
        holder.binding.tvItemComplaintCategory.setText(item.getCategory().replace('_', ' '));

        String dateStr = item.getCreatedAt();
        if (dateStr.length() >= 10) {
            dateStr = dateStr.substring(0, 10);
        }
        holder.binding.tvItemComplaintDate.setText(dateStr);

        int msgCount = item.getMessageCount();
        holder.binding.tvItemComplaintMessagesCount.setText(msgCount > 1 ? msgCount + " messages" : "1 message");

        // Status badge styling
        String status = item.getStatus();
        holder.binding.tvItemComplaintStatus.setText(status);

        if ("OPEN".equalsIgnoreCase(status) || "PENDING".equalsIgnoreCase(status) || "IN_REVIEW".equalsIgnoreCase(status)) {
            holder.binding.tvItemComplaintStatus.setText("OPEN");
            holder.binding.tvItemComplaintStatus.getBackground().setTint(Color.parseColor("#F59E0B")); // Amber
            holder.binding.tvItemComplaintStatus.setTextColor(Color.WHITE);
        } else if ("RESOLVED".equalsIgnoreCase(status)) {
            holder.binding.tvItemComplaintStatus.setText("RESOLVED");
            holder.binding.tvItemComplaintStatus.getBackground().setTint(Color.parseColor("#10B981")); // Green
            holder.binding.tvItemComplaintStatus.setTextColor(Color.WHITE);
        } else {
            holder.binding.tvItemComplaintStatus.setText("CLOSED");
            holder.binding.tvItemComplaintStatus.getBackground().setTint(Color.parseColor("#64748B")); // Slate
            holder.binding.tvItemComplaintStatus.setTextColor(Color.WHITE);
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

    static class ComplaintViewHolder extends RecyclerView.ViewHolder {
        final ItemStudentComplaintBinding binding;
        ComplaintViewHolder(ItemStudentComplaintBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
