package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import android.graphics.Color;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityTestInstructionsBinding;
import com.quizora.app.models.TestDetailsResponse;
import com.quizora.app.models.TestModel;
import com.quizora.app.repository.StudentRepository;

public class TestInstructionsActivity extends AppCompatActivity {
    public static final String EXTRA_TEST_ID = "extra_test_id";
    private ActivityTestInstructionsBinding binding;
    private StudentRepository studentRepository;
    private int testId;
    private String testTitle = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityTestInstructionsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.studentRepository = new StudentRepository(this);
        this.testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);

        this.binding.toolbarInstructions.setNavigationOnClickListener(v -> finish());
        this.binding.btnRetryInstructions.setOnClickListener(v -> loadTestDetails());

        loadTestDetails();
    }

    private void loadTestDetails() {
        this.binding.pbInstructionsLoading.setVisibility(View.VISIBLE);
        this.binding.errorViewInstructions.setVisibility(View.GONE);
        this.binding.contentLayoutInstructions.setVisibility(View.GONE);

        this.studentRepository.getTestDetails(this.testId, new StudentRepository.ApiCallback<TestDetailsResponse>() {
            @Override
            public void onSuccess(TestDetailsResponse data, String message) {
                binding.pbInstructionsLoading.setVisibility(View.GONE);
                binding.errorViewInstructions.setVisibility(View.GONE);
                binding.contentLayoutInstructions.setVisibility(View.VISIBLE);

                TestModel test = data != null ? data.getTest() : null;
                if (test != null) {
                    testTitle = test.getTitle();
                    binding.tvTestTitle.setText(test.getTitle());

                    if (test.getSubject() != null && !test.getSubject().trim().isEmpty()) {
                        binding.tvTestSubject.setText(test.getSubject());
                        binding.tvTestSubject.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvTestSubject.setVisibility(View.GONE);
                    }

                    binding.tvDuration.setText("Duration: " + test.getDurationMinutes() + " minutes");
                    binding.tvTotalMarks.setText("Total Marks: " + test.getTotalMarks());
                    binding.tvNegativeMark.setText("Negative Marking: " + test.getNegativeMarkPerQuestion() + " marks per wrong answer");

                    // Schedule Window: Start Date & Time (Duration is already shown above; do not show separate end time)
                    if (test.getStartTime() != null && !test.getStartTime().trim().isEmpty()) {
                        binding.tvScheduleWindow.setText("Starts: " + test.getStartTime());
                        binding.tvScheduleWindow.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvScheduleWindow.setVisibility(View.GONE);
                    }

                    Integer questionCount = test.getQuestionCount();
                    if (questionCount != null && questionCount > 0) {
                        binding.tvQuestionCount.setText("Total Questions: " + questionCount);
                        binding.tvQuestionCount.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvQuestionCount.setVisibility(View.GONE);
                    }

                    binding.tvInstructionsRules.setText(
                            "• Server-Authoritative Timer: The timer runs continuously on the server once started and cannot be paused.\n" +
                            "• Autosave: Your answers are saved immediately on selection to prevent any loss of progress.\n" +
                            "• Anti-Cheating & Integrity: Window switching or navigating away during an active exam is recorded.\n" +
                            "• Navigation: Use the Question Palette icon to jump across questions or review marked items.\n" +
                            "• Timed Submission: Upon expiration of the allotted duration, answers are submitted automatically.\n" +
                            "• Stable Connection: Ensure your device has battery and an active internet connection before proceeding."
                    );

                    boolean isInProgress = test.isCanResume() ||
                            (test.isHasAttempt() && "IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus()));
                    boolean isCompleted = test.isHasAttempt() && !"IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus());

                    binding.tvTestStatusBadge.setVisibility(View.VISIBLE);

                    if (isInProgress) {
                        // In Progress attempt can be resumed
                        binding.tvTestStatusBadge.setText("IN PROGRESS");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(TestInstructionsActivity.this, R.color.status_warning));

                        binding.cardResumeAlert.setVisibility(View.VISIBLE);
                        binding.btnStartTest.setEnabled(true);
                        binding.btnStartTest.setText("Resume Assessment");
                        binding.btnStartTest.setOnClickListener(v -> {
                            Intent intent = new Intent(TestInstructionsActivity.this, TestAttemptActivity.class);
                            intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, testId);
                            intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, testTitle);
                            startActivity(intent);
                            finish();
                        });
                    } else if (test.isCanStart() || (!test.isUpcoming() && !test.isExpired() && !isCompleted)) {
                        // Assessment is available to start
                        binding.tvTestStatusBadge.setText("AVAILABLE");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_primary);
                        binding.tvTestStatusBadge.setTextColor(Color.WHITE);

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(true);
                        binding.btnStartTest.setText("Start Assessment");
                        binding.btnStartTest.setOnClickListener(v -> showStartConfirmationDialog());
                    } else if (test.isUpcoming()) {
                        binding.tvTestStatusBadge.setText("UPCOMING");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
                        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(TestInstructionsActivity.this, R.color.status_info));

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(false);
                        binding.btnStartTest.setText("Assessment Not Started Yet (" + test.getStartTime() + ")");
                    } else if (test.isExpired()) {
                        binding.tvTestStatusBadge.setText("WINDOW CLOSED");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(TestInstructionsActivity.this, R.color.status_danger));

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(false);
                        binding.btnStartTest.setText("Assessment Window Closed");
                    } else if (isCompleted) {
                        binding.tvTestStatusBadge.setText("COMPLETED");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(TestInstructionsActivity.this, R.color.status_success));

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(true);
                        binding.btnStartTest.setText("View Assessment Result");
                        binding.btnStartTest.setOnClickListener(v -> {
                            Intent intent = new Intent(TestInstructionsActivity.this, TestResultActivity.class);
                            if (test.getAttemptId() != null) {
                                intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, test.getAttemptId());
                            }
                            intent.putExtra(TestResultActivity.EXTRA_TEST_ID, testId);
                            startActivity(intent);
                            finish();
                        });
                    } else {
                        binding.tvTestStatusBadge.setText("UNAVAILABLE");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
                        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(TestInstructionsActivity.this, R.color.text_secondary));

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(false);
                        binding.btnStartTest.setText("Assessment Unavailable");
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbInstructionsLoading.setVisibility(View.GONE);
                binding.contentLayoutInstructions.setVisibility(View.GONE);
                binding.errorViewInstructions.setVisibility(View.VISIBLE);
                binding.tvInstructionsError.setText(message != null ? message : "Failed to load assessment details.");
            }
        });
    }

    private void showStartConfirmationDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Start Assessment?")
                .setMessage("Once the assessment starts, your countdown timer will begin immediately on the server.\n\nEnsure you have a stable connection and remain inside the app.")
                .setPositiveButton("Start Assessment", (dialog, which) -> {
                    Intent intent = new Intent(TestInstructionsActivity.this, TestAttemptActivity.class);
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, testId);
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, testTitle);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
