package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemComplaintThreadMessageBinding;
import com.quizora.app.models.ComplaintMessageModel;

import java.util.ArrayList;
import java.util.List;

public class ComplaintThreadAdapter extends RecyclerView.Adapter<ComplaintThreadAdapter.MessageViewHolder> {

    public interface OnAttachmentClickListener {
        void onAttachmentClick(String imageUrl);
    }

    private final List<ComplaintMessageModel> messages = new ArrayList<>();
    private OnAttachmentClickListener attachmentClickListener;

    public void setOnAttachmentClickListener(OnAttachmentClickListener listener) {
        this.attachmentClickListener = listener;
    }

    public void setMessages(List<ComplaintMessageModel> list) {
        this.messages.clear();
        if (list != null) {
            this.messages.addAll(list);
        }
        notifyDataSetChanged();
    }

    public void addMessage(ComplaintMessageModel msg) {
        if (msg != null) {
            this.messages.add(msg);
            notifyItemInserted(messages.size() - 1);
        }
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemComplaintThreadMessageBinding binding = ItemComplaintThreadMessageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new MessageViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ComplaintMessageModel item = messages.get(position);
        Context context = holder.itemView.getContext();

        boolean isAdmin = item.isAdmin();

        String msgText = item.getMessage();
        if (msgText != null && !msgText.trim().isEmpty()) {
            holder.binding.tvMessageContent.setVisibility(android.view.View.VISIBLE);
            holder.binding.tvMessageContent.setText(msgText);
        } else {
            holder.binding.tvMessageContent.setVisibility(android.view.View.GONE);
        }
        holder.binding.tvMessageTime.setText(item.getCreatedAt());

        if (isAdmin) {
            holder.binding.tvMessageSender.setText("Support Team (Admin)");
            holder.binding.tvMessageSender.setTextColor(Color.parseColor("#4338CA"));
            holder.binding.layoutMessageRoot.setGravity(Gravity.START);
            holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#EEF2FF"));
            holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#C7D2FE"));
        } else {
            holder.binding.tvMessageSender.setText("You");
            holder.binding.tvMessageSender.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            holder.binding.layoutMessageRoot.setGravity(Gravity.END);
            holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#F5F3FF"));
            holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#DDD6FE"));
        }

        List<String> rawUrls = item.getAttachmentUrls();
        List<String> urls = new ArrayList<>();
        if (rawUrls != null) {
            for (String u : rawUrls) {
                if (u != null && !u.trim().isEmpty() && !"null".equalsIgnoreCase(u.trim())) {
                    urls.add(u.trim());
                }
            }
        }

        if (urls.size() > 1) {
            holder.binding.cardMessageAttachment.setVisibility(android.view.View.GONE);
            holder.binding.containerMultipleAttachments.setVisibility(android.view.View.VISIBLE);

            if (urls.size() > 0) {
                holder.binding.cardAttachmentThumb1.setVisibility(android.view.View.VISIBLE);
                String u1 = resolveUrl(urls.get(0));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u1, holder.binding.ivAttachmentThumb1, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb1.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u1);
                });
            } else {
                holder.binding.cardAttachmentThumb1.setVisibility(android.view.View.GONE);
            }

            if (urls.size() > 1) {
                holder.binding.cardAttachmentThumb2.setVisibility(android.view.View.VISIBLE);
                String u2 = resolveUrl(urls.get(1));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u2, holder.binding.ivAttachmentThumb2, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb2.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u2);
                });
            } else {
                holder.binding.cardAttachmentThumb2.setVisibility(android.view.View.GONE);
            }

            if (urls.size() > 2) {
                holder.binding.cardAttachmentThumb3.setVisibility(android.view.View.VISIBLE);
                String u3 = resolveUrl(urls.get(2));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u3, holder.binding.ivAttachmentThumb3, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb3.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u3);
                });
            } else {
                holder.binding.cardAttachmentThumb3.setVisibility(android.view.View.GONE);
            }

        } else if (urls.size() == 1) {
            holder.binding.containerMultipleAttachments.setVisibility(android.view.View.GONE);
            holder.binding.cardMessageAttachment.setVisibility(android.view.View.VISIBLE);
            String fullUrl = resolveUrl(urls.get(0));
            com.quizora.app.utils.ImageLoaderHelper.loadImage(context, fullUrl, holder.binding.ivMessageAttachment, R.drawable.ic_image_placeholder);
            holder.binding.cardMessageAttachment.setOnClickListener(v -> {
                if (attachmentClickListener != null) {
                    attachmentClickListener.onAttachmentClick(fullUrl);
                }
            });
        } else {
            holder.binding.cardMessageAttachment.setVisibility(android.view.View.GONE);
            holder.binding.containerMultipleAttachments.setVisibility(android.view.View.GONE);
        }
    }

    private String resolveUrl(String url) {
        if (url == null || url.trim().isEmpty()) return "";
        String trimmed = url.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed;
        }
        String base = com.quizora.app.api.ApiClient.getBaseUrl();
        if (base == null || base.isEmpty()) {
            base = com.quizora.app.api.ApiClient.DEFAULT_BASE_URL;
        }
        if (!base.endsWith("/")) base += "/";
        return base + trimmed.replaceFirst("^/", "");
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final ItemComplaintThreadMessageBinding binding;
        MessageViewHolder(ItemComplaintThreadMessageBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
