package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.quizora.app.R;
import com.quizora.app.models.NotificationModel;

import java.util.ArrayList;
import java.util.List;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.ViewHolder> {
    private final List<NotificationModel> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationModel notification);
    }

    public NotificationsAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<NotificationModel> newItems) {
        this.items.clear();
        if (newItems != null) {
            this.items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final NotificationModel item = this.items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());
        holder.tvDate.setText(item.getCreatedAt());

        MaterialCardView card = (MaterialCardView) holder.itemView;
        if (item.isRead()) {
            holder.unreadIndicator.setVisibility(View.GONE);
            holder.tvTitle.setTypeface(null, Typeface.NORMAL);
            holder.tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.bg_card));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.border_light));
        } else {
            holder.unreadIndicator.setVisibility(View.VISIBLE);
            holder.tvTitle.setTypeface(null, Typeface.BOLD);
            holder.tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.bg_surface));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.brand_primary));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return this.items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate;
        TextView tvMessage;
        TextView tvTitle;
        View unreadIndicator;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            this.tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            this.tvDate = itemView.findViewById(R.id.tvNotifDate);
            this.unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
        }
    }
}
