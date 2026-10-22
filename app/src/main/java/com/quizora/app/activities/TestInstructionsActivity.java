package com.quizora.app.activities;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.quizora.app.R;
import com.quizora.app.databinding.ActivityTestInstructionsBinding;
import com.quizora.app.models.TestAttemptPayload;
import com.quizora.app.models.TestDetailsResponse;
import com.quizora.app.models.TestModel;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.utils.StudentDialogHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TestInstructionsActivity extends AppCompatActivity {
    public static final String EXTRA_TEST_ID = "extra_test_id";

    private ActivityTestInstructionsBinding binding;
    private StudentRepository studentRepository;
    private int testId;
    private String testTitle = "";

    private CountDownTimer countdownTimer;
    private AnimatorSet highlightAnimator;
    private boolean isStartingAttempt = false;
    private boolean isFirstResume = true;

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
        if (countdownTimer != null) {
            countdownTimer.cancel();
            countdownTimer = null;
        }

        this.binding.pbInstructionsLoading.setVisibility(View.VISIBLE);
        this.binding.errorViewInstructions.setVisibility(View.GONE);
        this.binding.contentLayoutInstructions.setVisibility(View.GONE);

        this.studentRepository.getTestDetails(this.testId, new StudentRepository.ApiCallback<TestDetailsResponse>() {
            @Override
            public void onSuccess(TestDetailsResponse data, String message) {
                if (isFinishing() || isDestroyed()) return;

                binding.pbInstructionsLoading.setVisibility(View.GONE);
                binding.errorViewInstructions.setVisibility(View.GONE);
                binding.contentLayoutInstructions.setVisibility(View.VISIBLE);

                TestModel test = data != null ? data.getTest() : null;
                if (test != null) {
                    testTitle = test.getTitle();
                    binding.tvTestTitle.setText(test.getTitle());

                    if (test.getSubject() != null && !test.getSubject().trim().isEmpty()) {
                        binding.tvTestSubject.setText(test.getSubject().trim());
                        binding.tvTestSubject.setVisibility(View.VISIBLE);
                    } else if (test.getDescription() != null && !test.getDescription().trim().isEmpty()) {
                        binding.tvTestSubject.setText(test.getDescription().trim());
                        binding.tvTestSubject.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvTestSubject.setVisibility(View.GONE);
                    }

                    binding.tvDuration.setText("Duration: " + test.getDurationMinutes() + " minutes");
                    binding.tvTotalMarks.setText("Total Marks: " + test.getTotalMarks());
                    binding.tvNegativeMark.setText("Negative Marking: " + test.getNegativeMarkPerQuestion() + " marks per wrong answer");

                    // Scheduled Start Date & Time
                    if (test.getStartTime() != null && !test.getStartTime().trim().isEmpty()) {
                        binding.tvScheduleWindow.setText("Starts: " + test.getStartTime().trim());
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
                            "• Server-Authoritative Timer: The timer runs continuously on the server once started and cannot be paused.\n\n" +
                            "• Autosave: Your answers are saved immediately on selection to prevent any loss of progress.\n\n" +
                            "• Anti-Cheating & Integrity: Window switching or navigating away during an active exam is recorded.\n\n" +
                            "• Navigation: Use the Question Palette icon to jump across questions or review marked items.\n\n" +
                            "• Timed Submission: Upon expiration of the allotted duration, answers are submitted automatically.\n\n" +
                            "• Stable Connection: Ensure your device has battery and an active internet connection before proceeding."
                    );

                    boolean isInProgress = test.isCanResume() ||
                            (test.isHasAttempt() && "IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus()));
                    boolean isCompleted = test.isHasAttempt() && !"IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus());

                    binding.tvTestStatusBadge.setVisibility(View.VISIBLE);

                    // Compute server authoritative time offset
                    long startTimeMs = parseDateToMillis(test.getStartTime());
                    long serverTimeMs = parseDateToMillis(test.getServerTime());
                    long deviceTimeMs = System.currentTimeMillis();
                    long serverOffset = (serverTimeMs > 0) ? (serverTimeMs - deviceTimeMs) : 0;
                    long currentAuthServerTime = System.currentTimeMillis() + serverOffset;
                    long remainingToStart = startTimeMs - currentAuthServerTime;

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
                    } else if (test.isUpcoming() || (remainingToStart > 0 && !test.isCanStart())) {
                        // Future scheduled assessment with live countdown
                        startUpcomingCountdown(remainingToStart);
                    } else if (test.isCanStart() || (!test.isUpcoming() && !test.isExpired() && !isCompleted)) {
                        // Assessment is available to start
                        binding.tvTestStatusBadge.setText("AVAILABLE");
                        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_available);
                        binding.tvTestStatusBadge.setTextColor(Color.parseColor("#2563EB"));

                        binding.cardResumeAlert.setVisibility(View.GONE);
                        binding.btnStartTest.setEnabled(true);
                        binding.btnStartTest.setText("Start Assessment");
                        binding.btnStartTest.setOnClickListener(v -> showStartConfirmationDialog());
                        playStartHighlightAnimation();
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
                if (isFinishing() || isDestroyed()) return;
                binding.pbInstructionsLoading.setVisibility(View.GONE);
                binding.contentLayoutInstructions.setVisibility(View.GONE);
                binding.errorViewInstructions.setVisibility(View.VISIBLE);
                binding.tvInstructionsError.setText(message != null ? message : "Failed to load assessment details.");
            }
        });
    }

    private void startUpcomingCountdown(long remainingMillis) {
        if (countdownTimer != null) {
            countdownTimer.cancel();
        }

        binding.tvTestStatusBadge.setText("UPCOMING");
        binding.tvTestStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
        binding.tvTestStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_info));
        binding.cardResumeAlert.setVisibility(View.GONE);
        binding.btnStartTest.setEnabled(false);

        countdownTimer = new CountDownTimer(remainingMillis, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalSecs = Math.max(0, millisUntilFinished / 1000);
                long hours = totalSecs / 3600;
                long mins = (totalSecs % 3600) / 60;
                long secs = totalSecs % 60;
                binding.btnStartTest.setText(String.format(Locale.US, "Starts in %02d:%02d:%02d", hours, mins, secs));
            }

            @Override
            public void onFinish() {
                binding.btnStartTest.setText("Revalidating with server...");
                binding.btnStartTest.setEnabled(false);
                loadTestDetails();
            }
        }.start();
    }

    private void playStartHighlightAnimation() {
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
        }
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(binding.btnStartTest, "scaleX", 1.0f, 1.025f, 1.0f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(binding.btnStartTest, "scaleY", 1.0f, 1.025f, 1.0f);
        scaleX.setRepeatCount(2);
        scaleY.setRepeatCount(2);
        scaleX.setDuration(350);
        scaleY.setDuration(350);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(scaleX, scaleY);
        highlightAnimator = set;
        set.start();
    }

    private void showStartConfirmationDialog() {
        StudentDialogHelper.showStartAssessmentDialog(
                this,
                testTitle,
                dialog -> {
                    dialog.dismiss();
                    startAssessmentAttempt();
                }
        );
    }

    private void startAssessmentAttempt() {
        if (isStartingAttempt) return;
        isStartingAttempt = true;

        binding.btnStartTest.setEnabled(false);
        binding.btnStartTest.setText("Starting Assessment...");

        studentRepository.startAttempt(testId, new StudentRepository.ApiCallback<TestAttemptPayload>() {
            @Override
            public void onSuccess(TestAttemptPayload data, String message) {
                isStartingAttempt = false;
                Intent intent = new Intent(TestInstructionsActivity.this, TestAttemptActivity.class);
                intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, testId);
                intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, testTitle);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                isStartingAttempt = false;
                binding.btnStartTest.setEnabled(true);
                binding.btnStartTest.setText("Start Assessment");

                if ("ATTEMPT_ALREADY_EXISTS".equals(errorCode) || "ATTEMPT_ALREADY_SUBMITTED".equals(errorCode)) {
                    Intent intent = new Intent(TestInstructionsActivity.this, TestAttemptActivity.class);
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, testId);
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, testTitle);
                    startActivity(intent);
                    finish();
                    return;
                }

                String err = (message != null && !message.trim().isEmpty()) ? message : "Unable to start assessment. Please try again.";
                Toast.makeText(TestInstructionsActivity.this, err, Toast.LENGTH_LONG).show();
            }
        });
    }

    private long parseDateToMillis(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return 0;
        }
        String[] patterns = new String[]{
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern, Locale.US);
                Date d = sdf.parse(dateStr.trim());
                if (d != null) {
                    return d.getTime();
                }
            } catch (Exception ignored) {}
        }
        return 0;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadTestDetails();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (countdownTimer != null) {
            countdownTimer.cancel();
        }
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
            binding.btnStartTest.setScaleX(1.0f);
            binding.btnStartTest.setScaleY(1.0f);
        }
    }

    @Override
    protected void onDestroy() {
        if (countdownTimer != null) {
            countdownTimer.cancel();
            countdownTimer = null;
        }
        if (highlightAnimator != null) {
            highlightAnimator.cancel();
            highlightAnimator = null;
        }
        super.onDestroy();
    }
}
