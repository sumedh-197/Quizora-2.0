package com.quizora.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.quizora.app.R;
import com.quizora.app.models.NotificationModel;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes7.dex */
public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.ViewHolder> {
    private final List<NotificationModel> items = new ArrayList();
    private final OnNotificationClickListener listener;

    /* loaded from: classes7.dex */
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

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(v);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public void onBindViewHolder(ViewHolder holder, int position) {
        final NotificationModel item = this.items.get(position);
        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());
        holder.tvDate.setText(item.getCreatedAt());
        if (item.isRead()) {
            holder.unreadIndicator.setVisibility(8);
            androidx.core.widget.TextViewCompat.setTextAppearance(holder.tvTitle, android.R.style.TextAppearance_Material_Body1);
        } else {
            holder.unreadIndicator.setVisibility(0);
        }
        holder.itemView.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.adapters.NotificationsAdapter$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NotificationsAdapter.this.m7515x6ab7d8f5(item, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7515x6ab7d8f5(NotificationModel item, View v) {
        if (this.listener != null) {
            this.listener.onNotificationClick(item);
        }
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* loaded from: classes7.dex */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate;
        TextView tvMessage;
        TextView tvTitle;
        View unreadIndicator;

        ViewHolder(View itemView) {
            super(itemView);
            this.tvTitle = (TextView) itemView.findViewById(R.id.tvNotifTitle);
            this.tvMessage = (TextView) itemView.findViewById(R.id.tvNotifMessage);
            this.tvDate = (TextView) itemView.findViewById(R.id.tvNotifDate);
            this.unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
        }
    }
}
