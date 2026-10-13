package com.quizora.app.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityStudentFeedbackBinding;
import com.quizora.app.repository.StudentRepository;

import java.util.Map;

public class StudentFeedbackActivity extends AppCompatActivity {

    private ActivityStudentFeedbackBinding binding;
    private StudentRepository studentRepository;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentFeedbackBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        studentRepository = new StudentRepository(this);

        binding.toolbarFeedback.setNavigationOnClickListener(v -> finish());

        setupRatingChangeListener();
        setupCharacterCounter();

        binding.btnSubmitFeedbackForm.setOnClickListener(v -> handleSubmit());
    }

    private void setupRatingChangeListener() {
        binding.rgStarRating.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbStar1) {
                binding.tvRatingLabel.setText("1 Star • Poor");
            } else if (checkedId == R.id.rbStar2) {
                binding.tvRatingLabel.setText("2 Stars • Fair");
            } else if (checkedId == R.id.rbStar3) {
                binding.tvRatingLabel.setText("3 Stars • Good");
            } else if (checkedId == R.id.rbStar4) {
                binding.tvRatingLabel.setText("4 Stars • Very Good");
            } else {
                binding.tvRatingLabel.setText("5 Stars • Excellent");
            }
        });
    }

    private void setupCharacterCounter() {
        binding.etFeedbackMsg.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int len = s != null ? s.length() : 0;
                binding.tvCharCount.setText(len + " / 500");
                binding.tilFeedbackMsg.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void handleSubmit() {
        if (isSubmitting) return;

        String msg = binding.etFeedbackMsg.getText() != null ? binding.etFeedbackMsg.getText().toString().trim() : "";

        if (msg.isEmpty()) {
            binding.tilFeedbackMsg.setError("Please enter your feedback message");
            return;
        }

        if (msg.length() < 5) {
            binding.tilFeedbackMsg.setError("Feedback message must be at least 5 characters");
            return;
        }
        binding.tilFeedbackMsg.setError(null);

        String category = "GENERAL";
        int checkedCatId = binding.rgFeedbackCategory.getCheckedRadioButtonId();
        if (checkedCatId == R.id.rbCatTest) {
            category = "TEST_EXPERIENCE";
        } else if (checkedCatId == R.id.rbCatPerf) {
            category = "APP_PERFORMANCE";
        } else if (checkedCatId == R.id.rbCatError) {
            category = "QUESTION_ERROR";
        }

        int rating = 5;
        int checkedRatingId = binding.rgStarRating.getCheckedRadioButtonId();
        if (checkedRatingId == R.id.rbStar1) rating = 1;
        else if (checkedRatingId == R.id.rbStar2) rating = 2;
        else if (checkedRatingId == R.id.rbStar3) rating = 3;
        else if (checkedRatingId == R.id.rbStar4) rating = 4;
        else if (checkedRatingId == R.id.rbStar5) rating = 5;

        isSubmitting = true;
        setLoading(true);
        binding.tvFeedbackError.setVisibility(View.GONE);

        studentRepository.submitFeedback(category, rating, msg, new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                isSubmitting = false;
                setLoading(false);

                new MaterialAlertDialogBuilder(StudentFeedbackActivity.this)
                        .setTitle("Thank You!")
                        .setMessage("Your feedback and suggestions have been recorded successfully. Our administrative team reviews all student submissions to improve Quizora.")
                        .setPositiveButton("Close", (dialog, which) -> finish())
                        .setCancelable(false)
                        .show();
            }

            @Override
            public void onError(String errorCode, String message) {
                isSubmitting = false;
                setLoading(false);

                // Preserve form text on error!
                binding.tvFeedbackError.setText(message != null ? message : "Failed to submit feedback. Please check your connection and try again.");
                binding.tvFeedbackError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.pbFeedbackLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitFeedbackForm.setEnabled(!loading);
    }
}
