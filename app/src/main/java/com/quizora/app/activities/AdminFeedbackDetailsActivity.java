package com.quizora.app.activities;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.gson.Gson;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminFeedbackDetailsBinding;
import com.quizora.app.models.AdminFeedbackModel;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * AdminFeedbackDetailsActivity
 *
 * Dedicated full-screen activity for inspecting a student's feedback, rating,
 * category, and complete message in full detail.
 * Replaces any bottom sheet, dialog, or popup modal.
 */
public class AdminFeedbackDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_FEEDBACK_MODEL = "extra_feedback_model";
    public static final String EXTRA_FEEDBACK_JSON = "extra_feedback_json";
    public static final String EXTRA_FEEDBACK_ID = "extra_feedback_id";

    public static Intent createIntent(Context context, AdminFeedbackModel model) {
        Intent intent = new Intent(context, AdminFeedbackDetailsActivity.class);
        intent.putExtra(EXTRA_FEEDBACK_MODEL, model);
        if (model != null) {
            intent.putExtra(EXTRA_FEEDBACK_ID, model.getId());
            intent.putExtra(EXTRA_FEEDBACK_JSON, new Gson().toJson(model));
        }
        return intent;
    }

    private ActivityAdminFeedbackDetailsBinding binding;
    private AdminFeedbackModel feedbackItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminFeedbackDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarFeedbackDetails.setNavigationOnClickListener(v -> finish());

        parseIntentData();
        bindFeedbackDetails();
    }

    private void parseIntentData() {
        Intent intent = getIntent();
        if (intent == null) return;

        if (intent.hasExtra(EXTRA_FEEDBACK_MODEL)) {
            Object obj = intent.getSerializableExtra(EXTRA_FEEDBACK_MODEL);
            if (obj instanceof AdminFeedbackModel) {
                feedbackItem = (AdminFeedbackModel) obj;
            }
        }

        if (feedbackItem == null && intent.hasExtra(EXTRA_FEEDBACK_JSON)) {
            String json = intent.getStringExtra(EXTRA_FEEDBACK_JSON);
            if (json != null && !json.trim().isEmpty()) {
                try {
                    feedbackItem = new Gson().fromJson(json, AdminFeedbackModel.class);
                } catch (Exception ignored) {}
            }
        }
    }

    private void bindFeedbackDetails() {
        if (feedbackItem == null) {
            binding.tvDetailStudentName.setText("Feedback Record");
            binding.tvDetailMessage.setText("No feedback details available.");
            return;
        }

        // Student Profile
        binding.tvDetailStudentAvatar.setText(feedbackItem.getInitials());
        applyAvatarStyle(binding.tvDetailStudentAvatar, feedbackItem.getStudentId(), this);

        binding.tvDetailStudentName.setText(feedbackItem.getFullName());

        String email = feedbackItem.getEmail();
        binding.tvDetailStudentEmail.setText(!email.isEmpty() ? email : "No email registered");

        String className = feedbackItem.getClassName();
        binding.tvDetailStudentClass.setText(!className.isEmpty() ? className : "Unassigned Class");

        // Star Rating & Score
        int rating = Math.max(1, Math.min(5, feedbackItem.getRating()));
        binding.tvDetailRatingBadge.setText("★ " + rating + ".0 / 5.0");
        updateStarIcons(rating);

        // Category Badge
        binding.tvDetailCategory.setText(feedbackItem.getCategoryDisplay());
        applyCategoryBadgeStyle(binding.tvDetailCategory, feedbackItem.getCategory(), this);

        // Timestamp
        binding.tvDetailDate.setText(formatDate(feedbackItem.getCreatedAt()));

        // Full Message Content (preserving line breaks and full length)
        binding.tvDetailMessage.setText(feedbackItem.getMessage());
    }

    private void updateStarIcons(int rating) {
        ImageView[] stars = {
                binding.ivStar1,
                binding.ivStar2,
                binding.ivStar3,
                binding.ivStar4,
                binding.ivStar5
        };

        int goldColor = ContextCompat.getColor(this, R.color.star_gold);
        int mutedColor = ContextCompat.getColor(this, R.color.border_light);

        for (int i = 0; i < stars.length; i++) {
            if (i < rating) {
                stars[i].setColorFilter(goldColor);
            } else {
                stars[i].setColorFilter(mutedColor);
            }
        }
    }

    private static void applyAvatarStyle(TextView tvAvatar, long studentId, Context context) {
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

    private static void applyCategoryBadgeStyle(TextView tvBadge, String rawCategory, Context context) {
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
        shape.setCornerRadius(12 * context.getResources().getDisplayMetrics().density);
        shape.setColor(ContextCompat.getColor(context, bgRes));
        tvBadge.setBackground(shape);
        tvBadge.setTextColor(ContextCompat.getColor(context, textRes));
    }

    private static String formatDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            return "N/A";
        }
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            Date date = inputFormat.parse(rawDate);
            if (date != null) {
                SimpleDateFormat outputFormat = new SimpleDateFormat("MMMM d, yyyy • h:mm a", Locale.US);
                return outputFormat.format(date);
            }
        } catch (ParseException ignored) {
        }
        return rawDate;
    }
}
