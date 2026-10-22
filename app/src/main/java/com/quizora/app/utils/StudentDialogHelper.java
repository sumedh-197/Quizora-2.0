package com.quizora.app.utils;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.quizora.app.R;

public final class StudentDialogHelper {

    private StudentDialogHelper() {
        // Utility class
    }

    public interface OnStartConfirmedListener {
        void onStartConfirmed(Dialog dialog);
    }

    public interface OnSubmitConfirmedListener {
        void onSubmitConfirmed(Dialog dialog);
    }

    /**
     * Shows the premium, compact Start Assessment dialog matching Phase 1 specs.
     */
    public static Dialog showStartAssessmentDialog(
            @NonNull Activity activity,
            @Nullable String testTitle,
            @NonNull OnStartConfirmedListener listener) {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return null;
        }

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_start_test, null);
        dialog.setContentView(dialogView);

        configureDialogWindow(activity, dialog);

        TextView tvTitle = dialogView.findViewById(R.id.tvStartDialogTestTitle);
        if (testTitle != null && !testTitle.trim().isEmpty()) {
            tvTitle.setText(testTitle.trim());
        }

        ImageButton btnClose = dialogView.findViewById(R.id.btnStartDialogClose);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnStartDialogCancel);
        MaterialButton btnConfirm = dialogView.findViewById(R.id.btnStartDialogConfirm);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            btnConfirm.setEnabled(false);
            listener.onStartConfirmed(dialog);
        });

        dialog.show();
        return dialog;
    }

    /**
     * Shows the premium Submit Test dialog matching Phase 4 specs.
     */
    public static Dialog showSubmitTestDialog(
            @NonNull Activity activity,
            @Nullable String testTitle,
            int answered,
            int unanswered,
            int review,
            @NonNull OnSubmitConfirmedListener listener) {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return null;
        }

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_submit_test, null);
        dialog.setContentView(dialogView);

        configureDialogWindow(activity, dialog);

        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTestName);
        if (testTitle != null && !testTitle.trim().isEmpty()) {
            tvTitle.setText(testTitle.trim());
        }

        TextView tvAnswered = dialogView.findViewById(R.id.tvDialogAnswered);
        TextView tvUnanswered = dialogView.findViewById(R.id.tvDialogUnanswered);
        TextView tvReview = dialogView.findViewById(R.id.tvDialogReview);

        tvAnswered.setText(answered + " Answered");
        tvUnanswered.setText(unanswered + " Unanswered");
        tvReview.setText(review + " Review");

        ImageButton btnClose = dialogView.findViewById(R.id.btnDialogClose);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnDialogCancel);
        MaterialButton btnSubmit = dialogView.findViewById(R.id.btnDialogSubmit);

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSubmit.setOnClickListener(v -> {
            btnSubmit.setEnabled(false);
            dialog.dismiss();
            listener.onSubmitConfirmed(dialog);
        });

        dialog.show();
        return dialog;
    }

    /**
     * Shows a consistent Confirmation Dialog (for Logout, Exit Test, etc.).
     */
    public static Dialog showConfirmationDialog(
            @NonNull Activity activity,
            @NonNull String title,
            @NonNull String message,
            @NonNull String positiveLabel,
            @NonNull String negativeLabel,
            int iconResId,
            boolean isDestructive,
            @NonNull Runnable onPositive) {

        if (activity.isFinishing() || activity.isDestroyed()) {
            return null;
        }

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_student_confirmation, null);
        dialog.setContentView(dialogView);

        configureDialogWindow(activity, dialog);

        TextView tvTitle = dialogView.findViewById(R.id.tvConfirmDialogTitle);
        TextView tvMessage = dialogView.findViewById(R.id.tvConfirmDialogMessage);
        ImageView ivIcon = dialogView.findViewById(R.id.ivDialogIcon);
        View iconContainer = dialogView.findViewById(R.id.layoutDialogIconContainer);
        ImageButton btnClose = dialogView.findViewById(R.id.btnConfirmDialogClose);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnConfirmDialogCancel);
        MaterialButton btnAction = dialogView.findViewById(R.id.btnConfirmDialogAction);

        tvTitle.setText(title);
        tvMessage.setText(message);
        btnAction.setText(positiveLabel);
        btnCancel.setText(negativeLabel);

        if (iconResId != 0) {
            ivIcon.setImageResource(iconResId);
        }

        if (isDestructive) {
            int dangerColor = ContextCompat.getColor(activity, R.color.status_danger);
            ivIcon.setColorFilter(dangerColor);
            iconContainer.setBackgroundResource(R.drawable.bg_icon_container_danger);
            btnAction.setBackgroundTintList(ColorStateList.valueOf(dangerColor));
        } else {
            int primaryColor = ContextCompat.getColor(activity, R.color.brand_primary);
            ivIcon.setColorFilter(primaryColor);
            iconContainer.setBackgroundResource(R.drawable.bg_circle_icon_submit);
            btnAction.setBackgroundTintList(ColorStateList.valueOf(primaryColor));
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnAction.setOnClickListener(v -> {
            btnAction.setEnabled(false);
            dialog.dismiss();
            onPositive.run();
        });

        dialog.show();
        return dialog;
    }

    private static void configureDialogWindow(@NonNull Activity activity, @NonNull Dialog dialog) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            int screenWidth = activity.getResources().getDisplayMetrics().widthPixels;
            float density = activity.getResources().getDisplayMetrics().density;
            int targetWidth = (int) (screenWidth * 0.90f);
            int maxWidth = (int) (390 * density);
            int finalWidth = Math.min(targetWidth, maxWidth);

            window.setLayout(finalWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
