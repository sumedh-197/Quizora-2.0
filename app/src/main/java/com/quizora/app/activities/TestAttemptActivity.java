package com.quizora.app.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.adapters.QuestionGridAdapter;
import com.quizora.app.databinding.ActivityTestAttemptBinding;
import com.quizora.app.models.TestAttemptPayload;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.utils.StudentDialogHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TestAttemptActivity extends AppCompatActivity {
    public static final String EXTRA_TEST_ID = "extra_test_id";
    public static final String EXTRA_TEST_TITLE = "extra_test_title";

    private TestAttemptPayload attemptPayload;
    private ActivityTestAttemptBinding binding;
    private CountDownTimer countDownTimer;
    private QuestionGridAdapter gridAdapter;
    private StudentRepository studentRepository;
    private int testId;
    private String testTitle = "";
    private int currentQuestionIndex = 0;
    private boolean isSubmitting = false;
    private boolean hasLostFocusDuringAttempt = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Enforce anti-screen capture / screen recording
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);

        this.binding = ActivityTestAttemptBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.studentRepository = new StudentRepository(this);
        this.testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);
        this.testTitle = getIntent().getStringExtra(EXTRA_TEST_TITLE);

        if (this.testTitle != null && !this.testTitle.isEmpty()) {
            this.binding.tvAttemptTitle.setText(this.testTitle);
        }

        // Disable question text selection & long-press copy
        this.binding.tvQuestionText.setTextIsSelectable(false);
        this.binding.tvQuestionText.setOnLongClickListener(v -> true);

        if (savedInstanceState != null) {
            this.currentQuestionIndex = savedInstanceState.getInt("saved_q_index", 0);
        }

        this.binding.btnRetryAttempt.setOnClickListener(v -> startOrResumeAttempt());
        this.binding.ivGridToggle.setOnClickListener(v -> togglePalette());
        this.binding.layoutPaletteHeader.setOnClickListener(v -> togglePalette());

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });

        this.binding.btnPreviousQuestion.setOnClickListener(v -> {
            if (currentQuestionIndex > 0) {
                currentQuestionIndex--;
                displayQuestion(currentQuestionIndex);
            }
        });

        this.binding.btnNextQuestion.setOnClickListener(v -> {
            if (attemptPayload != null && attemptPayload.getQuestions() != null) {
                int total = attemptPayload.getQuestions().size();
                if (currentQuestionIndex < total - 1) {
                    currentQuestionIndex++;
                    displayQuestion(currentQuestionIndex);
                } else if (currentQuestionIndex == total - 1) {
                    confirmSubmit();
                }
            }
        });

        this.binding.layoutMarkForReview.setOnClickListener(v -> {
            if (attemptPayload != null && attemptPayload.getQuestions() != null && currentQuestionIndex < attemptPayload.getQuestions().size()) {
                TestAttemptPayload.AttemptQuestion q = attemptPayload.getQuestions().get(currentQuestionIndex);
                boolean newMarked = !q.isMarkedForReview();
                q.setMarkedForReview(newMarked);
                updateMarkForReviewUi(q);
                if (gridAdapter != null) {
                    gridAdapter.notifyDataSetChanged();
                }
                saveCurrentAnswer(q);
            }
        });

        this.binding.btnSubmitTest.setOnClickListener(v -> confirmSubmit());

        startOrResumeAttempt();
    }

    private void togglePalette() {
        int visibility = binding.layoutPalette.getVisibility();
        if (visibility == View.VISIBLE) {
            binding.layoutPalette.setVisibility(View.GONE);
            binding.ivPaletteChevron.setImageResource(R.drawable.ic_chevron_down);
        } else {
            binding.layoutPalette.setVisibility(View.VISIBLE);
            binding.ivPaletteChevron.setImageResource(R.drawable.ic_chevron_up);
        }
    }

    private void startOrResumeAttempt() {
        binding.pbAttemptLoading.setVisibility(View.VISIBLE);
        binding.errorViewAttempt.setVisibility(View.GONE);
        binding.layoutActiveTest.setVisibility(View.GONE);

        studentRepository.startAttempt(testId, new StudentRepository.ApiCallback<TestAttemptPayload>() {
            @Override
            public void onSuccess(TestAttemptPayload data, String message) {
                attemptPayload = data;
                binding.pbAttemptLoading.setVisibility(View.GONE);
                binding.errorViewAttempt.setVisibility(View.GONE);
                binding.layoutActiveTest.setVisibility(View.VISIBLE);

                if (attemptPayload.getTitle() != null && !attemptPayload.getTitle().isEmpty()) {
                    binding.tvAttemptTitle.setText(attemptPayload.getTitle());
                }

                setupTimer(attemptPayload.getServerDeadline(), attemptPayload.getDurationMinutes(), attemptPayload.getRemainingSeconds());
                setupQuestionGrid();

                int initialIdx = 0;
                if (attemptPayload.getQuestions() != null && currentQuestionIndex >= 0 && currentQuestionIndex < attemptPayload.getQuestions().size()) {
                    initialIdx = currentQuestionIndex;
                }
                displayQuestion(initialIdx);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAttemptLoading.setVisibility(View.GONE);
                binding.layoutActiveTest.setVisibility(View.GONE);
                binding.errorViewAttempt.setVisibility(View.VISIBLE);
                binding.tvAttemptErrorMessage.setText(message != null ? message : "Failed to load assessment.");

                if ("ATTEMPT_ALREADY_EXISTS".equals(errorCode) || "ATTEMPT_ALREADY_SUBMITTED".equals(errorCode)) {
                    binding.btnRetryAttempt.setText("View Results / History");
                    binding.btnRetryAttempt.setOnClickListener(v -> finish());
                } else {
                    binding.btnRetryAttempt.setText("Retry");
                    binding.btnRetryAttempt.setOnClickListener(v -> startOrResumeAttempt());
                }
            }
        });
    }

    private void setupTimer(String serverDeadline, int durationMinutes, long serverRemainingSecs) {
        long remainingMillis = durationMinutes * 60 * 1000L;
        if (serverRemainingSecs > 0) {
            remainingMillis = serverRemainingSecs * 1000L;
        } else if (serverDeadline != null && !serverDeadline.isEmpty()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
                Date deadlineDate = sdf.parse(serverDeadline);
                if (deadlineDate != null) {
                    long diff = deadlineDate.getTime() - System.currentTimeMillis();
                    if (diff > 0) {
                        remainingMillis = diff;
                    }
                }
            } catch (Exception ignored) {}
        }

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        countDownTimer = new CountDownTimer(remainingMillis, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalSecs = millisUntilFinished / 1000;
                long hours = totalSecs / 3600;
                long minutes = (totalSecs % 3600) / 60;
                long seconds = totalSecs % 60;

                binding.tvServerTimer.setText(String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds));

                if (totalSecs < 60) {
                    binding.tvServerTimer.setTextColor(ContextCompat.getColor(TestAttemptActivity.this, R.color.status_danger));
                } else if (totalSecs < 300) {
                    binding.tvServerTimer.setTextColor(ContextCompat.getColor(TestAttemptActivity.this, R.color.status_warning));
                } else {
                    binding.tvServerTimer.setTextColor(ContextCompat.getColor(TestAttemptActivity.this, R.color.brand_primary));
                }
            }

            @Override
            public void onFinish() {
                binding.tvServerTimer.setText("00:00:00");
                Toast.makeText(TestAttemptActivity.this, "Time expired. Submitting assessment...", Toast.LENGTH_SHORT).show();
                performSubmit();
            }
        }.start();
    }

    private void setupQuestionGrid() {
        if (attemptPayload == null || attemptPayload.getQuestions() == null) return;
        gridAdapter = new QuestionGridAdapter(attemptPayload.getQuestions(), currentQuestionIndex, index -> {
            currentQuestionIndex = index;
            displayQuestion(currentQuestionIndex);
            binding.layoutPalette.setVisibility(View.GONE);
            binding.ivPaletteChevron.setImageResource(R.drawable.ic_chevron_down);
        });
        binding.rvQuestionGrid.setLayoutManager(new GridLayoutManager(this, 8));
        binding.rvQuestionGrid.setAdapter(gridAdapter);
    }

    private void displayQuestion(int index) {
        if (attemptPayload == null || attemptPayload.getQuestions() == null || index < 0 || index >= attemptPayload.getQuestions().size()) {
            return;
        }
        currentQuestionIndex = index;
        if (gridAdapter != null) {
            gridAdapter.setCurrentIndex(index);
        }

        TestAttemptPayload.AttemptQuestion q = attemptPayload.getQuestions().get(index);
        int total = attemptPayload.getQuestions().size();
        binding.tvQuestionNumber.setText("Question " + (index + 1) + " of " + total);
        binding.tvQuestionMarks.setText(q.getMarks() + " Marks");
        binding.tvQuestionText.setText(q.getQuestionText());

        updateMarkForReviewUi(q);

        binding.btnPreviousQuestion.setEnabled(index > 0);
        binding.btnNextQuestion.setEnabled(true);

        renderOptions(q);
    }

    private void updateMarkForReviewUi(TestAttemptPayload.AttemptQuestion q) {
        boolean isMarked = q.isMarkedForReview();
        binding.cbMarkForReview.setChecked(isMarked);
        if (isMarked) {
            binding.ivMarkBookmark.setColorFilter(Color.parseColor("#F59E0B"));
            binding.tvMarkForReviewText.setText("Marked for Review");
            binding.tvMarkForReviewText.setTextColor(Color.parseColor("#D97706"));
        } else {
            binding.ivMarkBookmark.setColorFilter(ContextCompat.getColor(this, R.color.text_tertiary));
            binding.tvMarkForReviewText.setText("Mark for Review");
            binding.tvMarkForReviewText.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    private void renderOptions(final TestAttemptPayload.AttemptQuestion q) {
        binding.optionsContainer.removeAllViews();
        List<Integer> selected = q.getSelectedOptionIds();
        if (selected == null) {
            selected = new ArrayList<>();
            q.setSelectedOptionIds(selected);
        }

        String type = q.getQuestionType();
        final boolean isMulti = "MULTI_MCQ".equalsIgnoreCase(type);

        if (q.getOptions() == null) return;

        LayoutInflater inflater = LayoutInflater.from(this);

        for (final TestAttemptPayload.QuestionOption opt : q.getOptions()) {
            View optView = inflater.inflate(R.layout.item_attempt_option, binding.optionsContainer, false);
            final MaterialCardView cardOption = optView.findViewById(R.id.cardOption);
            final ImageView ivRadio = optView.findViewById(R.id.ivOptionRadio);
            final TextView tvText = optView.findViewById(R.id.tvOptionText);
            final ImageView ivCheck = optView.findViewById(R.id.ivOptionCheck);

            tvText.setText(opt.getOptionText());

            boolean isChecked = selected.contains(opt.getOptionId());
            updateOptionCardVisual(cardOption, ivRadio, ivCheck, isChecked);

            optView.setOnClickListener(v -> {
                List<Integer> currentSel = q.getSelectedOptionIds();
                if (currentSel == null) {
                    currentSel = new ArrayList<>();
                    q.setSelectedOptionIds(currentSel);
                }

                if (isMulti) {
                    if (currentSel.contains(opt.getOptionId())) {
                        currentSel.remove(Integer.valueOf(opt.getOptionId()));
                    } else {
                        currentSel.add(opt.getOptionId());
                    }
                } else {
                    currentSel.clear();
                    currentSel.add(opt.getOptionId());
                }

                renderOptions(q);

                if (gridAdapter != null) {
                    gridAdapter.notifyDataSetChanged();
                }
                saveCurrentAnswer(q);
            });

            binding.optionsContainer.addView(optView);
        }
    }

    private void updateOptionCardVisual(MaterialCardView card, ImageView radio, ImageView check, boolean isChecked) {
        if (isChecked) {
            card.setStrokeColor(ContextCompat.getColor(this, R.color.brand_primary));
            card.setStrokeWidth((int) (2 * getResources().getDisplayMetrics().density));
            card.setCardBackgroundColor(Color.parseColor("#EFF6FF"));
            if (radio != null) {
                radio.setImageResource(R.drawable.ic_radio_checked);
            }
            if (check != null) {
                check.setVisibility(View.VISIBLE);
            }
        } else {
            card.setStrokeColor(ContextCompat.getColor(this, R.color.border_light));
            card.setStrokeWidth((int) (1.5f * getResources().getDisplayMetrics().density));
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.bg_surface));
            if (radio != null) {
                radio.setImageResource(R.drawable.ic_radio_unchecked);
            }
            if (check != null) {
                check.setVisibility(View.INVISIBLE);
            }
        }
    }

    private void saveCurrentAnswer(TestAttemptPayload.AttemptQuestion q) {
        if (attemptPayload == null) return;
        List<Integer> sel = q.getSelectedOptionIds() != null ? q.getSelectedOptionIds() : new ArrayList<>();
        binding.tvSaveStatus.setVisibility(View.VISIBLE);
        binding.tvSaveStatus.setText("Saving...");
        binding.tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

        studentRepository.saveAnswer(attemptPayload.getAttemptId(), q.getQuestionId(), sel, q.isMarkedForReview(), new StudentRepository.ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data, String message) {
                binding.tvSaveStatus.setText("Saved ✓");
                binding.tvSaveStatus.setTextColor(ContextCompat.getColor(TestAttemptActivity.this, R.color.status_success));
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.tvSaveStatus.setText("Save pending");
                binding.tvSaveStatus.setTextColor(ContextCompat.getColor(TestAttemptActivity.this, R.color.status_warning));
            }
        });
    }

    private void confirmSubmit() {
        if (attemptPayload == null || attemptPayload.getQuestions() == null) return;

        int answered = 0;
        int review = 0;
        for (TestAttemptPayload.AttemptQuestion q : attemptPayload.getQuestions()) {
            if (q.getSelectedOptionIds() != null && !q.getSelectedOptionIds().isEmpty()) {
                answered++;
            }
            if (q.isMarkedForReview()) {
                review++;
            }
        }
        int total = attemptPayload.getQuestions().size();
        int unanswered = total - answered;

        String name = (testTitle != null && !testTitle.trim().isEmpty())
                ? testTitle.trim()
                : (attemptPayload.getTitle() != null ? attemptPayload.getTitle().trim() : "Assessment");

        StudentDialogHelper.showSubmitTestDialog(
                this,
                name,
                answered,
                unanswered,
                review,
                dialog -> performSubmit()
        );
    }

    private void performSubmit() {
        if (isSubmitting || attemptPayload == null) return;
        isSubmitting = true;

        if (countDownTimer != null) {
            countDownTimer.cancel();
        }

        binding.btnSubmitTest.setEnabled(false);
        Toast.makeText(this, "Submitting assessment to server...", Toast.LENGTH_SHORT).show();

        studentRepository.submitAttempt(attemptPayload.getAttemptId(), new StudentRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                Intent intent = new Intent(TestAttemptActivity.this, TestResultActivity.class);
                intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, attemptPayload.getAttemptId());
                intent.putExtra(TestResultActivity.EXTRA_TEST_ID, testId);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                isSubmitting = false;
                binding.btnSubmitTest.setEnabled(true);

                if ("ATTEMPT_ALREADY_SUBMITTED".equals(errorCode) || (message != null && message.toLowerCase(Locale.US).contains("already"))) {
                    Intent intent = new Intent(TestAttemptActivity.this, TestResultActivity.class);
                    intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, attemptPayload.getAttemptId());
                    intent.putExtra(TestResultActivity.EXTRA_TEST_ID, testId);
                    startActivity(intent);
                    finish();
                    return;
                }
                Toast.makeText(TestAttemptActivity.this, "Submission error: " + (message != null ? message : "Please try again."), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("saved_q_index", currentQuestionIndex);
    }

    private void showExitConfirmationDialog() {
        StudentDialogHelper.showConfirmationDialog(
                this,
                "Exit Assessment?",
                "Your timer is running on the server and cannot be paused. Would you like to submit your answers before leaving?",
                "Submit & Leave",
                "Stay in Test",
                R.drawable.ic_error,
                true,
                () -> performSubmit()
        );
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (attemptPayload != null && !isSubmitting) {
            hasLostFocusDuringAttempt = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasLostFocusDuringAttempt && attemptPayload != null && !isSubmitting) {
            hasLostFocusDuringAttempt = false;
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Assessment Integrity Reminder")
                    .setMessage("Switching away from Quizora during an active assessment is recorded. Please remain in the assessment window until you complete your submission.")
                    .setPositiveButton("Continue Assessment", null)
                    .setCancelable(false)
                    .show();
        }
    }

    @Override
    protected void onDestroy() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        super.onDestroy();
    }
}
