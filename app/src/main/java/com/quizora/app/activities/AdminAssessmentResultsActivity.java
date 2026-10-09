package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.adapters.AdminRankedStudentAdapter;
import com.quizora.app.databinding.ActivityAdminAssessmentResultsBinding;
import com.quizora.app.models.AdminAttemptModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.repository.AdminRepository;
import com.quizora.app.utils.RankingHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminAssessmentResultsActivity extends AppCompatActivity {

    public static final String EXTRA_TEST_ID = "extra_test_id";
    public static final String EXTRA_TEST_TITLE = "extra_test_title";
    public static final String EXTRA_TEST_SUBJECT = "extra_test_subject";

    private ActivityAdminAssessmentResultsBinding binding;
    private AdminRepository adminRepository;
    private AdminRankedStudentAdapter rankedStudentAdapter;
    private final List<AdminAttemptModel> rawAttempts = new ArrayList<>();

    private int testId = 0;
    private String testTitle = "";
    private String testSubject = "";
    private double testTotalMarks = 100.0;
    private String selectedStatusFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminAssessmentResultsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        adminRepository = new AdminRepository(this);

        testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);
        testTitle = getIntent().getStringExtra(EXTRA_TEST_TITLE);
        testSubject = getIntent().getStringExtra(EXTRA_TEST_SUBJECT);

        binding.toolbarAssessmentResults.setNavigationOnClickListener(v -> finish());
        if (testTitle != null && !testTitle.isEmpty()) {
            binding.toolbarAssessmentResults.setTitle(testTitle);
            binding.tvHeaderAssessmentTitle.setText(testTitle);
        } else {
            binding.toolbarAssessmentResults.setTitle("Assessment Results");
            binding.tvHeaderAssessmentTitle.setText("Assessment Results");
        }

        if (testSubject != null && !testSubject.isEmpty()) {
            binding.tvHeaderAssessmentSubject.setText("Subject: " + testSubject);
        } else {
            binding.tvHeaderAssessmentSubject.setText("Subject: General");
        }

        rankedStudentAdapter = new AdminRankedStudentAdapter(this::openStudentReview);

        binding.rvRankedStudentsList.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRankedStudentsList.setAdapter(rankedStudentAdapter);

        setupFilters();
        setupSearch();

        binding.btnRetryAssessmentResults.setOnClickListener(v -> loadResults());

        loadResults();
    }

    private void setupFilters() {
        binding.chipGroupStudentFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipStudentCompleted) {
                selectedStatusFilter = "COMPLETED";
            } else if (checkedId == R.id.chipStudentInProgress) {
                selectedStatusFilter = "IN_PROGRESS";
            } else if (checkedId == R.id.chipStudentTimedOut) {
                selectedStatusFilter = "TIMED_OUT";
            } else if (checkedId == R.id.chipStudentNotAttempted) {
                selectedStatusFilter = "NOT_ATTEMPTED";
            } else {
                selectedStatusFilter = "ALL";
            }
            applyFilters();
        });
    }

    private void setupSearch() {
        binding.etSearchRankedStudents.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void applyFilters() {
        String query = binding.etSearchRankedStudents.getText() != null
                ? binding.etSearchRankedStudents.getText().toString() : "";
        rankedStudentAdapter.applyFilter(query, selectedStatusFilter);

        if (rankedStudentAdapter.getItemCount() == 0) {
            binding.layoutEmptyLeaderboard.setVisibility(View.VISIBLE);
            binding.rvRankedStudentsList.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyLeaderboard.setVisibility(View.GONE);
            binding.rvRankedStudentsList.setVisibility(View.VISIBLE);
        }
    }

    private void loadResults() {
        if (testId <= 0) {
            binding.layoutErrorAssessmentResults.setVisibility(View.VISIBLE);
            binding.tvAssessmentResultsErrorMessage.setText("Invalid assessment ID.");
            return;
        }

        binding.pbAssessmentResultsLoading.setVisibility(View.VISIBLE);
        binding.layoutErrorAssessmentResults.setVisibility(View.GONE);
        binding.scrollAssessmentResultsContent.setVisibility(View.GONE);

        adminRepository.getTestAttempts(testId, new AdminRepository.ApiCallback<AdminTestAttemptsResponse>() {
            @Override
            public void onSuccess(AdminTestAttemptsResponse data, String message) {
                binding.pbAssessmentResultsLoading.setVisibility(View.GONE);
                binding.layoutErrorAssessmentResults.setVisibility(View.GONE);
                binding.scrollAssessmentResultsContent.setVisibility(View.VISIBLE);

                if (data != null && data.getTest() != null) {
                    AdminTestAttemptsResponse.TestMetadata meta = data.getTest();
                    binding.tvHeaderAssessmentTitle.setText(meta.getTitle());
                    binding.tvHeaderAssessmentSubject.setText("Subject: " + meta.getSubject());
                    testTotalMarks = meta.getTotalMarks() > 0 ? meta.getTotalMarks() : 100.0;

                    String status = meta.getStatus() != null ? meta.getStatus().toUpperCase() : "DRAFT";
                    binding.tvHeaderAssessmentStatus.setText(status);
                    if ("COMPLETED".equals(status)) {
                        binding.tvHeaderAssessmentStatus.setBackgroundResource(R.drawable.bg_badge_success);
                        binding.tvHeaderAssessmentStatus.setTextColor(getResources().getColor(R.color.status_success));
                    } else if ("LIVE".equals(status) || "ACTIVE".equals(status)) {
                        binding.tvHeaderAssessmentStatus.setBackgroundResource(R.drawable.bg_badge_warning);
                        binding.tvHeaderAssessmentStatus.setTextColor(getResources().getColor(R.color.status_warning));
                    } else {
                        binding.tvHeaderAssessmentStatus.setBackgroundResource(R.drawable.bg_badge_info);
                        binding.tvHeaderAssessmentStatus.setTextColor(getResources().getColor(R.color.brand_primary));
                    }

                    if (meta.isResultPublished()) {
                        binding.tvHeaderPublicationStatus.setText("Results Released");
                        binding.tvHeaderPublicationStatus.setBackgroundResource(R.drawable.bg_badge_success);
                        binding.tvHeaderPublicationStatus.setTextColor(getResources().getColor(R.color.status_success));
                    } else {
                        binding.tvHeaderPublicationStatus.setText("Results Hidden");
                        binding.tvHeaderPublicationStatus.setBackgroundResource(R.drawable.bg_badge_info);
                        binding.tvHeaderPublicationStatus.setTextColor(getResources().getColor(R.color.brand_primary));
                    }
                }

                rawAttempts.clear();
                if (data != null && data.getAttempts() != null) {
                    rawAttempts.addAll(data.getAttempts());
                }

                // Authoritative Competition Ranking Engine execution across ALL eligible attempts
                RankingHelper.computeCompetitionRanks(rawAttempts);

                // Update Test Overview Metrics
                updateOverviewMetrics(data != null ? data.getStats() : null);

                // Update Top Three Podium
                updatePodium();

                // Supply to adapter with correct global ranks computed
                rankedStudentAdapter.setData(rawAttempts, testTotalMarks);
                applyFilters();
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbAssessmentResultsLoading.setVisibility(View.GONE);
                binding.layoutErrorAssessmentResults.setVisibility(View.VISIBLE);
                binding.tvAssessmentResultsErrorMessage.setText(message != null ? message : "Failed to load assessment results.");
            }
        });
    }

    private void updateOverviewMetrics(AdminTestAttemptsResponse.TestStats stats) {
        int assigned = 0;
        int completed = 0;
        int inProgress = 0;
        int notAttempted = 0;
        double highest = 0.0;
        double lowest = 0.0;
        double avg = 0.0;
        double compRate = 0.0;

        if (stats != null) {
            assigned = stats.getAssignedStudents();
            completed = stats.getCompletedStudents();
            inProgress = stats.getInProgressStudents();
            notAttempted = stats.getNotAttemptedStudents();
            highest = stats.getHighestScore();
            lowest = stats.getLowestScore();
            avg = stats.getAverageScore();
            compRate = stats.getCompletionRate();
        } else {
            // Safe fallback calculated client-side from raw attempts
            assigned = rawAttempts.size();
            List<Double> scores = new ArrayList<>();
            for (AdminAttemptModel a : rawAttempts) {
                String st = a.getStatus();
                if ("IN_PROGRESS".equalsIgnoreCase(st)) {
                    inProgress++;
                } else if ("SUBMITTED".equalsIgnoreCase(st) || "TIMED_OUT".equalsIgnoreCase(st) || "COMPLETED".equalsIgnoreCase(st)) {
                    completed++;
                    if (a.getScore() != null) scores.add(a.getScore());
                } else {
                    notAttempted++;
                }
            }
            if (!scores.isEmpty()) {
                double sum = 0.0;
                highest = scores.get(0);
                lowest = scores.get(0);
                for (double s : scores) {
                    sum += s;
                    if (s > highest) highest = s;
                    if (s < lowest) lowest = s;
                }
                avg = sum / scores.size();
            }
            compRate = assigned > 0 ? ((double) completed / assigned) * 100.0 : 0.0;
        }

        binding.tvStatAssigned.setText(String.valueOf(assigned));
        binding.tvStatCompleted.setText(String.valueOf(completed));
        binding.tvStatInProgress.setText(String.valueOf(inProgress));
        binding.tvStatNotAttempted.setText(String.valueOf(notAttempted));

        binding.tvStatHighestScore.setText(String.format(Locale.getDefault(), "%.1f", highest));
        binding.tvStatLowestScore.setText(String.format(Locale.getDefault(), "%.1f", lowest));
        binding.tvStatAverageScore.setText(String.format(Locale.getDefault(), "%.1f", avg));
        binding.tvStatCompletionRate.setText(String.format(Locale.getDefault(), "%.1f%%", compRate));

        int totalQ = 0;
        if (!rawAttempts.isEmpty() && rawAttempts.get(0).getTotalQuestions() != null) {
            totalQ = rawAttempts.get(0).getTotalQuestions();
        }
        binding.tvStatBlueprint.setText(
                "Blueprint: " + totalQ + (totalQ == 1 ? " Question" : " Questions") + " • " + (int) testTotalMarks + " Maximum Marks"
        );
    }

    private void updatePodium() {
        List<AdminAttemptModel> eligible = new ArrayList<>();
        for (AdminAttemptModel a : rawAttempts) {
            if (RankingHelper.isEligibleForRanking(a)) {
                eligible.add(a);
            }
        }

        if (eligible.isEmpty()) {
            binding.cardTopThreePodium.setVisibility(View.GONE);
            return;
        }

        binding.cardTopThreePodium.setVisibility(View.VISIBLE);

        // Sort descending by score
        eligible.sort((a1, a2) -> Double.compare(
                a2.getScore() != null ? a2.getScore() : 0.0,
                a1.getScore() != null ? a1.getScore() : 0.0
        ));

        // Rank 1
        AdminAttemptModel r1 = eligible.get(0);
        binding.tvPodiumRank1Name.setText(r1.getFullName());
        binding.tvPodiumRank1Score.setText(String.format(Locale.getDefault(), "%.1f / %.0f", r1.getScore(), testTotalMarks));
        binding.podiumRank1.setOnClickListener(v -> openStudentReview(r1));

        // Rank 2
        if (eligible.size() > 1) {
            binding.podiumRank2.setVisibility(View.VISIBLE);
            AdminAttemptModel r2 = eligible.get(1);
            binding.tvPodiumRank2Name.setText(r2.getFullName());
            binding.tvPodiumRank2Score.setText(String.format(Locale.getDefault(), "%.1f / %.0f", r2.getScore(), testTotalMarks));
            binding.podiumRank2.setOnClickListener(v -> openStudentReview(r2));
        } else {
            binding.podiumRank2.setVisibility(View.INVISIBLE);
        }

        // Rank 3
        if (eligible.size() > 2) {
            binding.podiumRank3.setVisibility(View.VISIBLE);
            AdminAttemptModel r3 = eligible.get(2);
            binding.tvPodiumRank3Name.setText(r3.getFullName());
            binding.tvPodiumRank3Score.setText(String.format(Locale.getDefault(), "%.1f / %.0f", r3.getScore(), testTotalMarks));
            binding.podiumRank3.setOnClickListener(v -> openStudentReview(r3));
        } else {
            binding.podiumRank3.setVisibility(View.INVISIBLE);
        }
    }

    private void openStudentReview(AdminAttemptModel attempt) {
        if (attempt != null && attempt.getAttemptId() > 0) {
            Intent intent = new Intent(this, AdminResultReviewActivity.class);
            intent.putExtra(AdminResultReviewActivity.EXTRA_ATTEMPT_ID, attempt.getAttemptId());
            intent.putExtra("student_name", attempt.getFullName());
            intent.putExtra("class_name", attempt.getClassName());
            if (attempt.getRank() != null && attempt.getRank() > 0) {
                intent.putExtra("official_rank", attempt.getRank());
            }
            startActivity(intent);
        } else if (attempt != null) {
            showStudentStatusDialog(attempt);
        }
    }

    private void showStudentStatusDialog(AdminAttemptModel attempt) {
        String name = attempt.getFullName();
        String email = attempt.getEmail();
        String className = attempt.getClassName();
        String status = attempt.getStatus();

        String statusTitle;
        String statusDesc;

        if ("IN_PROGRESS".equalsIgnoreCase(status)) {
            statusTitle = "Exam In Progress";
            statusDesc = "This student has started this assessment and their attempt is currently ongoing.\n\n"
                    + "Once submitted or upon timer expiration, evaluated scores, answers, and ranks will be available.";
        } else {
            statusTitle = "No Attempt Submitted";
            statusDesc = "This student is assigned to \"" + (testTitle != null && !testTitle.isEmpty() ? testTitle : "this assessment") + "\" but has not started or submitted an attempt yet.\n\n"
                    + "Results and answers will be recorded as soon as an attempt is completed and submitted.";
        }

        String message = "Student: " + name + "\n"
                + (email != null && !email.isEmpty() ? "Email: " + email + "\n" : "")
                + "Class: " + className + "\n\n"
                + statusDesc;

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(statusTitle)
                .setMessage(message)
                .setIcon(R.drawable.ic_info)
                .setPositiveButton("Close", null)
                .show();
    }
}
