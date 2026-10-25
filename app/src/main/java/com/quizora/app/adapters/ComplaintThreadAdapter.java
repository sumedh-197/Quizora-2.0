package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemComplaintThreadMessageBinding;
import com.quizora.app.models.ComplaintMessageModel;
import com.quizora.app.models.ComplaintModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ComplaintThreadAdapter extends RecyclerView.Adapter<ComplaintThreadAdapter.MessageViewHolder> {

    public enum ViewMode {
        STUDENT_VIEW,
        ADMIN_VIEW
    }

    public interface OnAttachmentClickListener {
        void onAttachmentClick(String imageUrl);
    }

    private ViewMode viewMode = ViewMode.STUDENT_VIEW;
    private String studentFirstName = "";
    private ComplaintModel complaint = null;

    private final List<ComplaintMessageModel> messages = new ArrayList<>();
    private OnAttachmentClickListener attachmentClickListener;

    public void setViewMode(ViewMode viewMode) {
        this.viewMode = viewMode;
    }

    public void setComplaint(ComplaintModel complaint) {
        this.complaint = complaint;
        if (complaint != null) {
            String fn = complaint.getStudentFirstName();
            if (fn != null && !fn.trim().isEmpty()) {
                this.studentFirstName = extractFirstName(fn);
            } else if (complaint.getStudentFullName() != null && !complaint.getStudentFullName().trim().isEmpty()) {
                this.studentFirstName = extractFirstName(complaint.getStudentFullName());
            }
        }
    }

    public void setStudentFirstName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            this.studentFirstName = extractFirstName(name);
        }
    }

    public void setOnAttachmentClickListener(OnAttachmentClickListener listener) {
        this.attachmentClickListener = listener;
    }

    public void setMessages(List<ComplaintMessageModel> list) {
        this.messages.clear();
        List<ComplaintMessageModel> prepared = prepareConversationMessages(this.complaint, list);
        if (prepared != null) {
            this.messages.addAll(prepared);
        }
        notifyDataSetChanged();
    }

    public void addMessage(ComplaintMessageModel msg) {
        if (msg != null) {
            this.messages.add(msg);
            notifyItemInserted(messages.size() - 1);
        }
    }

    /**
     * Ensures initial complaint category, title, and description are represented
     * in the conversation thread without duplicating messages.
     */
    public static List<ComplaintMessageModel> prepareConversationMessages(ComplaintModel complaint, List<ComplaintMessageModel> rawMessages) {
        List<ComplaintMessageModel> result = new ArrayList<>();
        if (rawMessages != null && !rawMessages.isEmpty()) {
            result.addAll(rawMessages);
        } else if (complaint != null) {
            // Synthesize initial complaint message if thread is empty in database
            ComplaintMessageModel initialMsg = new ComplaintMessageModel();
            initialMsg.setComplaintId(complaint.getId());
            initialMsg.setSenderRole("STUDENT");
            initialMsg.setSenderFirstName(complaint.getStudentFirstName());
            initialMsg.setSenderLastName(complaint.getStudentLastName());
            initialMsg.setMessage(complaint.getDescription());
            initialMsg.setCreatedAt(complaint.getCreatedAt());
            result.add(initialMsg);
        }
        return result;
    }

    public static String extractFirstName(String fullNameOrFirst) {
        if (fullNameOrFirst == null || fullNameOrFirst.trim().isEmpty()) {
            return "Student";
        }
        String trimmed = fullNameOrFirst.trim();
        if ("You".equalsIgnoreCase(trimmed) || trimmed.toLowerCase(Locale.US).startsWith("support")) {
            return "Student";
        }
        int spaceIndex = trimmed.indexOf(' ');
        if (spaceIndex > 0) {
            return trimmed.substring(0, spaceIndex);
        }
        return trimmed;
    }

    public static String getCategoryLabel(String code) {
        if (code == null || code.trim().isEmpty()) return "General Support";
        switch (code.trim().toUpperCase(Locale.US)) {
            case "LOGIN_OTP": return "Login & OTP";
            case "ASSESSMENT": return "Assessments & Exams";
            case "RESULTS": return "Results & Rankings";
            case "ACCOUNT_PROFILE": return "Account & Profile";
            case "TECHNICAL": return "App & Technical Issues";
            case "OTHER": return "Other Support";
            default: return code.replace('_', ' ');
        }
    }

    public static CharSequence formatInitialComplaint(String category, String title, String description) {
        String cleanCategory = getCategoryLabel(category);
        String cleanTitle = (title != null && !title.trim().isEmpty()) ? title.trim() : "Support Ticket";
        String cleanDesc = (description != null && !description.trim().isEmpty()) ? description.trim() : "No description provided.";

        SpannableStringBuilder ssb = new SpannableStringBuilder();

        int startCat = ssb.length();
        ssb.append("Problem Category: ");
        ssb.setSpan(new StyleSpan(Typeface.BOLD), startCat, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(cleanCategory);
        ssb.append("\n");

        int startTitle = ssb.length();
        ssb.append("Complaint Title: ");
        ssb.setSpan(new StyleSpan(Typeface.BOLD), startTitle, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(cleanTitle);
        ssb.append("\n\n");

        int startDesc = ssb.length();
        ssb.append("Description:\n");
        ssb.setSpan(new StyleSpan(Typeface.BOLD), startDesc, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(cleanDesc);

        return ssb;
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

        boolean isMessageFromAdmin = item.isAdmin();

        // 1. Resolve Sender Display Name
        String senderDisplayName;
        if (isMessageFromAdmin) {
            senderDisplayName = "Support Team";
        } else {
            // Must display the student's real first name, NEVER "You" and NEVER "Support Team"
            String rawFirst = item.getSenderFirstName();
            if (rawFirst == null || rawFirst.trim().isEmpty()) {
                rawFirst = this.studentFirstName;
            }
            if (rawFirst == null || rawFirst.trim().isEmpty()) {
                if (complaint != null) {
                    rawFirst = complaint.getStudentFirstName();
                    if (rawFirst == null || rawFirst.trim().isEmpty()) {
                        rawFirst = complaint.getStudentFullName();
                    }
                }
            }
            if (rawFirst == null || rawFirst.trim().isEmpty()) {
                rawFirst = item.getSenderName();
            }
            senderDisplayName = extractFirstName(rawFirst);
        }
        holder.binding.tvMessageSender.setText(senderDisplayName);

        // 2. Format Message Content
        // The very first message represents the initial complaint with Problem Category, Title, and Description
        if (position == 0) {
            String existingText = item.getMessage();
            if (existingText != null && existingText.startsWith("Problem Category:")) {
                holder.binding.tvMessageContent.setVisibility(View.VISIBLE);
                holder.binding.tvMessageContent.setText(existingText);
            } else if (complaint != null) {
                String descToUse = (existingText != null && !existingText.trim().isEmpty())
                        ? existingText
                        : complaint.getDescription();
                CharSequence formatted = formatInitialComplaint(complaint.getCategory(), complaint.getTitle(), descToUse);
                holder.binding.tvMessageContent.setVisibility(View.VISIBLE);
                holder.binding.tvMessageContent.setText(formatted);
            } else {
                holder.binding.tvMessageContent.setVisibility(View.VISIBLE);
                holder.binding.tvMessageContent.setText(existingText != null ? existingText : "");
            }
        } else {
            String msgText = item.getMessage();
            if (msgText != null && !msgText.trim().isEmpty()) {
                holder.binding.tvMessageContent.setVisibility(View.VISIBLE);
                holder.binding.tvMessageContent.setText(msgText);
            } else {
                holder.binding.tvMessageContent.setVisibility(View.GONE);
            }
        }

        holder.binding.tvMessageTime.setText(item.getCreatedAt());

        // 3. Alignments & WhatsApp-Style Chat Layout
        // STUDENT VIEW: Student on RIGHT, Support Team on LEFT
        // ADMIN VIEW: Student on LEFT, Support Team on RIGHT
        boolean alignRight;
        if (viewMode == ViewMode.STUDENT_VIEW) {
            alignRight = !isMessageFromAdmin; // Student's own message on right
        } else {
            alignRight = isMessageFromAdmin;  // Admin's own message on right
        }

        float density = context.getResources().getDisplayMetrics().density;
        int sideMargin = (int) (52 * density);

        LinearLayout.LayoutParams bubbleLp = (LinearLayout.LayoutParams) holder.binding.cardMessageBubble.getLayoutParams();
        LinearLayout.LayoutParams timeLp = (LinearLayout.LayoutParams) holder.binding.tvMessageTime.getLayoutParams();

        if (alignRight) {
            holder.binding.layoutMessageRoot.setGravity(Gravity.END);
            bubbleLp.gravity = Gravity.END;
            bubbleLp.setMarginStart(sideMargin);
            bubbleLp.setMarginEnd(0);

            timeLp.gravity = Gravity.END;
            holder.binding.tvMessageTime.setGravity(Gravity.END);

            if (isMessageFromAdmin) {
                // Support Team in Admin View (Right)
                holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#EEF2FF"));
                holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#C7D2FE"));
                holder.binding.tvMessageSender.setTextColor(Color.parseColor("#4338CA"));
            } else {
                // Student in Student View (Right)
                holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#F5F3FF"));
                holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#DDD6FE"));
                holder.binding.tvMessageSender.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            }
        } else {
            holder.binding.layoutMessageRoot.setGravity(Gravity.START);
            bubbleLp.gravity = Gravity.START;
            bubbleLp.setMarginStart(0);
            bubbleLp.setMarginEnd(sideMargin);

            timeLp.gravity = Gravity.START;
            holder.binding.tvMessageTime.setGravity(Gravity.START);

            if (isMessageFromAdmin) {
                // Support Team in Student View (Left)
                holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#EEF2FF"));
                holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#C7D2FE"));
                holder.binding.tvMessageSender.setTextColor(Color.parseColor("#4338CA"));
            } else {
                // Student in Admin View (Left)
                holder.binding.cardMessageBubble.setCardBackgroundColor(Color.parseColor("#F8FAFC"));
                holder.binding.cardMessageBubble.setStrokeColor(Color.parseColor("#E2E8F0"));
                holder.binding.tvMessageSender.setTextColor(ContextCompat.getColor(context, R.color.brand_primary));
            }
        }
        holder.binding.cardMessageBubble.setLayoutParams(bubbleLp);
        holder.binding.tvMessageTime.setLayoutParams(timeLp);

        // 4. Attachments (Thumbnails or Single Preview, hidden if none)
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
            holder.binding.cardMessageAttachment.setVisibility(View.GONE);
            holder.binding.containerMultipleAttachments.setVisibility(View.VISIBLE);

            if (urls.size() > 0) {
                holder.binding.cardAttachmentThumb1.setVisibility(View.VISIBLE);
                String u1 = resolveUrl(urls.get(0));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u1, holder.binding.ivAttachmentThumb1, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb1.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u1);
                });
            } else {
                holder.binding.cardAttachmentThumb1.setVisibility(View.GONE);
            }

            if (urls.size() > 1) {
                holder.binding.cardAttachmentThumb2.setVisibility(View.VISIBLE);
                String u2 = resolveUrl(urls.get(1));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u2, holder.binding.ivAttachmentThumb2, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb2.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u2);
                });
            } else {
                holder.binding.cardAttachmentThumb2.setVisibility(View.GONE);
            }

            if (urls.size() > 2) {
                holder.binding.cardAttachmentThumb3.setVisibility(View.VISIBLE);
                String u3 = resolveUrl(urls.get(2));
                com.quizora.app.utils.ImageLoaderHelper.loadImage(context, u3, holder.binding.ivAttachmentThumb3, R.drawable.ic_image_placeholder);
                holder.binding.cardAttachmentThumb3.setOnClickListener(v -> {
                    if (attachmentClickListener != null) attachmentClickListener.onAttachmentClick(u3);
                });
            } else {
                holder.binding.cardAttachmentThumb3.setVisibility(View.GONE);
            }

        } else if (urls.size() == 1) {
            holder.binding.containerMultipleAttachments.setVisibility(View.GONE);
            holder.binding.cardMessageAttachment.setVisibility(View.VISIBLE);
            String fullUrl = resolveUrl(urls.get(0));
            com.quizora.app.utils.ImageLoaderHelper.loadImage(context, fullUrl, holder.binding.ivMessageAttachment, R.drawable.ic_image_placeholder);
            holder.binding.cardMessageAttachment.setOnClickListener(v -> {
                if (attachmentClickListener != null) {
                    attachmentClickListener.onAttachmentClick(fullUrl);
                }
            });
        } else {
            // No attachments: absolutely no blank image boxes or placeholders shown
            holder.binding.cardMessageAttachment.setVisibility(View.GONE);
            holder.binding.containerMultipleAttachments.setVisibility(View.GONE);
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
