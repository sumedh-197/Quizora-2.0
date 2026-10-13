package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.models.ProfileRequestModel;

import java.util.ArrayList;
import java.util.List;

public class StudentRequestsAdapter extends RecyclerView.Adapter<StudentRequestsAdapter.ViewHolder> {

    public interface OnRequestClickListener {
        void onRequestClick(ProfileRequestModel item);
    }

    private final List<ProfileRequestModel> items = new ArrayList<>();
    private final OnRequestClickListener listener;

    public StudentRequestsAdapter(OnRequestClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<ProfileRequestModel> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_request, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ProfileRequestModel item = items.get(position);

        holder.tvType.setText("Profile Change Request #" + item.getId());
        holder.tvDate.setText("Submitted: " + (item.getCreatedAt() != null ? item.getCreatedAt() : "N/A"));
        holder.tvChanges.setText(item.getChangesSummary());

        String status = item.getStatus();
        holder.tvStatusBadge.setText(status);

        if ("APPROVED".equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_success));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_danger));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
        } else {
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_warning));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
        }

        if (item.getAdminRemarks() != null && !item.getAdminRemarks().trim().isEmpty()) {
            holder.tvAdminRemarks.setVisibility(View.VISIBLE);
            holder.tvAdminRemarks.setText("Admin Remarks: " + item.getAdminRemarks());
        } else {
            holder.tvAdminRemarks.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRequestClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvType;
        TextView tvDate;
        TextView tvChanges;
        TextView tvStatusBadge;
        TextView tvAdminRemarks;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tvRequestType);
            tvDate = itemView.findViewById(R.id.tvItemSubmittedDate);
            tvChanges = itemView.findViewById(R.id.tvItemChangesSummary);
            tvStatusBadge = itemView.findViewById(R.id.tvItemStatusBadge);
            tvAdminRemarks = itemView.findViewById(R.id.tvItemAdminRemarks);
        }
    }
}
