package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
                    binding.tvTestSubject.setText("Subject: " + test.getSubject());
                    binding.tvDuration.setText("Duration: " + test.getDurationMinutes() + " minutes");
                    binding.tvTotalMarks.setText("Total Marks: " + test.getTotalMarks());
                    binding.tvNegativeMark.setText("Negative Marking: " + test.getNegativeMarkPerQuestion() + " marks per wrong answer");

                    Integer questionCount = test.getQuestionCount();
                    if (questionCount != null) {
                        binding.tvQuestionCount.setText("Total Questions: " + questionCount);
                        binding.tvQuestionCount.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvQuestionCount.setVisibility(View.GONE);
                    }

                    binding.tvInstructionsRules.setText("• The timer runs continuously on the server once the test starts.\n• Answers are autosaved automatically when selected.\n• Single choice questions have round selectors; multiple choice questions allow multiple selections.\n• You can mark questions for review and jump across questions via the question grid.\n• When time expires, answers are submitted automatically.\n• Do not close the app or navigate away during an active assessment.");

                    if (test.isCanStart()) {
                        binding.btnStartTest.setEnabled(true);
                        binding.btnStartTest.setText("Start Assessment");
                        binding.btnStartTest.setOnClickListener(v -> showStartConfirmationDialog());
                    } else {
                        binding.btnStartTest.setEnabled(false);
                        if (test.isUpcoming()) {
                            binding.btnStartTest.setText("Assessment Not Started Yet (" + test.getStartTime() + ")");
                        } else if (test.isExpired()) {
                            binding.btnStartTest.setText("Assessment Window Closed");
                        } else if (test.isHasAttempt()) {
                            binding.btnStartTest.setText("Assessment Already Completed");
                        } else {
                            binding.btnStartTest.setText("Assessment Unavailable");
                        }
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
