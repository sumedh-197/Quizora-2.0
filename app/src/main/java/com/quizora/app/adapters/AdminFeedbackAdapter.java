package com.quizora.app.adapters;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.quizora.app.R;
import com.quizora.app.databinding.ItemAdminFeedbackBinding;
import com.quizora.app.models.AdminFeedbackModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminFeedbackAdapter extends RecyclerView.Adapter<AdminFeedbackAdapter.ViewHolder> {

    public interface OnFeedbackClickListener {
        void onFeedbackClick(AdminFeedbackModel item);
    }

    private final List<AdminFeedbackModel> items = new ArrayList<>();
    private OnFeedbackClickListener listener;

    public void setListener(OnFeedbackClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<AdminFeedbackModel> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminFeedbackBinding binding = ItemAdminFeedbackBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminFeedbackBinding binding;

        ViewHolder(ItemAdminFeedbackBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(AdminFeedbackModel item) {
            Context context = itemView.getContext();

            // Avatar & Student Info
            binding.tvStudentAvatar.setText(item.getInitials());
            applyAvatarStyle(binding.tvStudentAvatar, item.getStudentId(), context);

            binding.tvFeedbackStudentName.setText(item.getFullName());

            String email = item.getEmail();
            String className = item.getClassName();
            StringBuilder studentMeta = new StringBuilder();
            if (!email.isEmpty()) {
                studentMeta.append(email);
            }
            if (!className.isEmpty()) {
                if (studentMeta.length() > 0) {
                    studentMeta.append(" • ");
                }
                studentMeta.append(className);
            }
            binding.tvFeedbackStudentEmail.setText(studentMeta.length() > 0 ? studentMeta.toString() : "Student");

            // Rating
            int rating = Math.max(1, Math.min(5, item.getRating()));
            binding.tvFeedbackRating.setText("★ " + rating + ".0");

            // Category badge
            binding.tvFeedbackCategory.setText(item.getCategoryDisplay());
            applyCategoryBadgeStyle(binding.tvFeedbackCategory, item.getCategory(), context);

            // Submission Date
            binding.tvFeedbackDate.setText(formatDate(item.getCreatedAt()));

            // Message preview
            binding.tvFeedbackMessagePreview.setText(item.getMessage());

            // Click listener
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onFeedbackClick(item);
                }
            });
        }
    }

    private static void applyAvatarStyle(android.widget.TextView tvAvatar, long studentId, Context context) {
        int[] bgColors = {
                R.color.avatar_bg_1,
                R.color.avatar_bg_2,
                R.color.avatar_bg_3,
                R.color.avatar_bg_4
        };
        int[] textColors = {
                R.color.avatar_text_1,
                R.color.avatar_text_2,
                R.color.avatar_text_3,
                R.color.avatar_text_4
        };

        int idx = (int) (Math.abs(studentId) % bgColors.length);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(ContextCompat.getColor(context, bgColors[idx]));
        tvAvatar.setBackground(shape);
        tvAvatar.setTextColor(ContextCompat.getColor(context, textColors[idx]));
    }

    private static void applyCategoryBadgeStyle(android.widget.TextView tvBadge, String rawCategory, Context context) {
        String cat = rawCategory != null ? rawCategory.toUpperCase(Locale.US) : "GENERAL";
        int bgRes;
        int textRes;

        switch (cat) {
            case "TEST_EXPERIENCE":
                bgRes = R.color.cat_test_bg;
                textRes = R.color.cat_test_text;
                break;
            case "APP_PERFORMANCE":
                bgRes = R.color.cat_app_bg;
                textRes = R.color.cat_app_text;
                break;
            case "QUESTION_ERROR":
                bgRes = R.color.cat_question_bg;
                textRes = R.color.cat_question_text;
                break;
            case "GENERAL":
            default:
                bgRes = R.color.cat_general_bg;
                textRes = R.color.cat_general_text;
                break;
        }

        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setCornerRadius(dpToPx(12, context));
        shape.setColor(ContextCompat.getColor(context, bgRes));
        tvBadge.setBackground(shape);
        tvBadge.setTextColor(ContextCompat.getColor(context, textRes));
    }

    private static String formatDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return "";
        }
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            Date date = inputFormat.parse(rawDate);
            if (date != null) {
                SimpleDateFormat outputFormat = new SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US);
                return outputFormat.format(date);
            }
        } catch (ParseException ignored) {
        }
        return rawDate;
    }

    private static float dpToPx(int dp, Context context) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
