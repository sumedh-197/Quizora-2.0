package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.adapters.QuestionReviewAdapter;
import com.quizora.app.databinding.ActivityTestResultBinding;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.repository.StudentRepository;

import java.util.Locale;

public class TestResultActivity extends AppCompatActivity {
    public static final String EXTRA_ATTEMPT_ID = "extra_attempt_id";
    public static final String EXTRA_TEST_ID = "extra_test_id";

    private int attemptId;
    private int testId;
    private ActivityTestResultBinding binding;
    private QuestionReviewAdapter reviewAdapter;
    private StudentRepository studentRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityTestResultBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.studentRepository = new StudentRepository(this);
        this.attemptId = getIntent().getIntExtra(EXTRA_ATTEMPT_ID, 0);
        this.testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);

        this.binding.toolbarResult.setNavigationOnClickListener(v -> finishToMain());
        this.binding.btnRetryResult.setOnClickListener(v -> loadResult());

        this.reviewAdapter = new QuestionReviewAdapter();
        this.binding.rvQuestionReview.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvQuestionReview.setAdapter(this.reviewAdapter);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishToMain();
            }
        });

        loadResult();
    }

    private void loadResult() {
        this.binding.pbResultLoading.setVisibility(View.VISIBLE);
        this.binding.errorViewResult.setVisibility(View.GONE);
        this.binding.contentLayoutResult.setVisibility(View.GONE);

        this.studentRepository.viewResult(this.attemptId, this.testId, new StudentRepository.ApiCallback<TestResultModel>() {
            @Override
            public void onSuccess(TestResultModel data, String message) {
                binding.pbResultLoading.setVisibility(View.GONE);
                binding.errorViewResult.setVisibility(View.GONE);
                binding.contentLayoutResult.setVisibility(View.VISIBLE);

                if (data == null) return;

                // Title
                binding.tvResultTitle.setText(data.getTitle());

                // Subject directly underneath (avoid empty "Subject:" label)
                if (data.getSubject() != null && !data.getSubject().trim().isEmpty()) {
                    binding.tvResultSubject.setText(data.getSubject());
                    binding.tvResultSubject.setVisibility(View.VISIBLE);
                } else {
                    binding.tvResultSubject.setVisibility(View.GONE);
                }

                // Top-Right Status Badge
                if (data.isPublished()) {
                    binding.tvResultStatusBadge.setText("Published");
                    binding.tvResultStatusBadge.setTextColor(android.graphics.Color.parseColor("#059669"));
                    binding.tvResultStatusBadge.setBackgroundResource(R.drawable.bg_badge_published);
                } else {
                    binding.tvResultStatusBadge.setText("Results Pending");
                    binding.tvResultStatusBadge.setTextColor(android.graphics.Color.parseColor("#2563EB"));
                    binding.tvResultStatusBadge.setBackgroundResource(R.drawable.bg_badge_unpublished);
                }

                // Submission Details (at the bottom of result details)
                if (data.getSubmissionTime() != null && !data.getSubmissionTime().trim().isEmpty()) {
                    binding.tvResultSubmissionDate.setText("Submitted: " + data.getSubmissionTime());
                    binding.cardSubmissionDetails.setVisibility(View.VISIBLE);
                } else {
                    binding.cardSubmissionDetails.setVisibility(View.GONE);
                }

                // Performance Section (Published) vs Unpublished Notice
                if (data.isPublished()) {
                    binding.cardUnpublishedBanner.setVisibility(View.GONE);
                    binding.cardScoreSummary.setVisibility(View.VISIBLE);

                    if (data.getScore() != null && data.getTotalMarks() != null) {
                        double sc = data.getScore();
                        double tot = data.getTotalMarks();
                        String scStr = sc == (long) sc ? String.format(Locale.US, "%.1f", sc) : String.valueOf(sc);
                        String totStr = tot == (long) tot ? String.format(Locale.US, "%.1f", tot) : String.valueOf(tot);
                        binding.tvScoreDisplay.setText(scStr + " / " + totStr);
                    } else {
                        binding.tvScoreDisplay.setText("-");
                    }

                    Double percentage = data.getPercentage();
                    if (percentage != null) {
                        binding.tvPercentageDisplay.setText(String.format(Locale.US, "%.1f%%", percentage));
                    } else {
                        binding.tvPercentageDisplay.setText("-");
                    }

                    int correct = data.getCorrectCount() != null ? data.getCorrectCount() : 0;
                    int wrong = data.getWrongCount() != null ? data.getWrongCount() : 0;
                    int unanswered = data.getUnansweredCount() != null ? data.getUnansweredCount() : 0;

                    binding.tvCorrectPill.setText(correct + " Correct");
                    binding.tvWrongPill.setText(wrong + " Wrong");
                    binding.tvUnansweredPill.setText(unanswered + " Skipped");

                    if (data.getQuestionsReview() != null && !data.getQuestionsReview().isEmpty()) {
                        reviewAdapter.setItems(data.getQuestionsReview());
                        binding.tvReviewSectionHeader.setText("Questions Overview");
                        binding.tvReviewSectionHeader.setVisibility(View.VISIBLE);
                        binding.rvQuestionReview.setVisibility(View.VISIBLE);
                    } else {
                        binding.tvReviewSectionHeader.setVisibility(View.GONE);
                        binding.rvQuestionReview.setVisibility(View.GONE);
                    }
                } else {
                    binding.cardScoreSummary.setVisibility(View.GONE);
                    binding.tvReviewSectionHeader.setVisibility(View.GONE);
                    binding.rvQuestionReview.setVisibility(View.GONE);
                    binding.cardUnpublishedBanner.setVisibility(View.VISIBLE);
                    if (data.getMessage() != null && !data.getMessage().trim().isEmpty()) {
                        binding.tvUnpublishedNotice.setText(data.getMessage());
                    } else {
                        binding.tvUnpublishedNotice.setText("Your assessment was submitted successfully. Results will be available after the administrator publishes them.");
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbResultLoading.setVisibility(View.GONE);
                binding.contentLayoutResult.setVisibility(View.GONE);
                binding.errorViewResult.setVisibility(View.VISIBLE);
                binding.tvResultErrorMessage.setText(message != null ? message : "Failed to load assessment result.");
            }
        });
    }

    private void finishToMain() {
        Intent intent = new Intent(this, StudentMainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
