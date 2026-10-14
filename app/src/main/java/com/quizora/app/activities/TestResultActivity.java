package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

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
        this.binding.btnDoneResult.setOnClickListener(v -> finishToMain());
        this.binding.btnRetryResult.setOnClickListener(v -> loadResult());

        this.reviewAdapter = new QuestionReviewAdapter();
        this.binding.rvQuestionReview.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvQuestionReview.setAdapter(this.reviewAdapter);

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

                binding.tvResultTitle.setText(data.getTitle());
                binding.tvResultSubject.setText("Subject: " + data.getSubject());

                if (data.getSubmissionTime() != null && !data.getSubmissionTime().isEmpty()) {
                    binding.tvResultSubmissionDate.setText("Submission Date: " + data.getSubmissionTime());
                    binding.tvResultSubmissionDate.setVisibility(View.VISIBLE);
                } else {
                    binding.tvResultSubmissionDate.setVisibility(View.GONE);
                }

                if (data.isPublished()) {
                    binding.cardUnpublishedBanner.setVisibility(View.GONE);
                    binding.cardScoreSummary.setVisibility(View.VISIBLE);

                    if (data.getScore() != null && data.getTotalMarks() != null) {
                        binding.tvScoreDisplay.setText(data.getScore() + " / " + data.getTotalMarks());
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

                    binding.tvCorrectPill.setText("✓ " + correct + " Correct");
                    binding.tvWrongPill.setText("✗ " + wrong + " Wrong");
                    binding.tvUnansweredPill.setText("○ " + unanswered + " Skipped");

                    if (data.getQuestionsReview() != null && !data.getQuestionsReview().isEmpty()) {
                        reviewAdapter.setItems(data.getQuestionsReview());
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
                    if (data.getMessage() != null && !data.getMessage().isEmpty()) {
                        binding.tvUnpublishedNotice.setText(data.getMessage());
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

    @Override
    public void onBackPressed() {
        finishToMain();
    }
}
