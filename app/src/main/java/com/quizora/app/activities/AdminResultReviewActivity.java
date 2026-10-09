package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.quizora.app.R;
import com.quizora.app.adapters.QuestionReviewAdapter;
import com.quizora.app.databinding.ActivityAdminResultReviewBinding;
import com.quizora.app.models.TestResultModel;
import com.quizora.app.repository.AdminRepository;
import java.util.Locale;

/* loaded from: classes14.dex */
public class AdminResultReviewActivity extends AppCompatActivity {
    public static final String EXTRA_ATTEMPT_ID = "extra_attempt_id";
    private AdminRepository adminRepository;
    private int attemptId;
    private ActivityAdminResultReviewBinding binding;
    private QuestionReviewAdapter reviewAdapter;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminResultReviewBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.adminRepository = new AdminRepository(this);
        this.attemptId = getIntent().getIntExtra("extra_attempt_id", 0);
        if (this.attemptId <= 0) {
            this.attemptId = getIntent().getIntExtra("attempt_id", 0);
        }
        this.binding.btnBackReview.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminResultReviewActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminResultReviewActivity.this.m7349xc173fe9c(view);
            }
        });
        this.binding.btnRetryReview.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminResultReviewActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminResultReviewActivity.this.m7350xe708079d(view);
            }
        });
        this.reviewAdapter = new QuestionReviewAdapter();
        this.binding.rvAdminQuestionReview.setLayoutManager(new LinearLayoutManager(this));
        this.binding.rvAdminQuestionReview.setAdapter(this.reviewAdapter);
        loadReview();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7349xc173fe9c(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7350xe708079d(View v) {
        loadReview();
    }

    private void loadReview() {
        if (this.attemptId <= 0) {
            showError("Invalid attempt ID.");
            return;
        }
        this.binding.pbReviewLoading.setVisibility(0);
        this.binding.errorViewReview.setVisibility(8);
        this.binding.contentLayoutReview.setVisibility(8);
        this.adminRepository.viewAttemptResult(this.attemptId, new AdminRepository.ApiCallback<TestResultModel>() { // from class: com.quizora.app.activities.AdminResultReviewActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(TestResultModel data, String message) {
                AdminResultReviewActivity.this.binding.pbReviewLoading.setVisibility(8);
                AdminResultReviewActivity.this.binding.errorViewReview.setVisibility(8);
                AdminResultReviewActivity.this.binding.contentLayoutReview.setVisibility(0);
                AdminResultReviewActivity.this.binding.tvReviewAssessmentTitle.setText(data.getTitle());
                AdminResultReviewActivity.this.binding.tvReviewAssessmentSubject.setText("Subject: " + data.getSubject());
                String status = data.getStatus().toUpperCase(Locale.getDefault());
                AdminResultReviewActivity.this.binding.tvReviewStatusBadge.setText(status);
                if ("SUBMITTED".equalsIgnoreCase(status)) {
                    AdminResultReviewActivity.this.binding.tvReviewStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                    AdminResultReviewActivity.this.binding.tvReviewStatusBadge.setTextColor(AdminResultReviewActivity.this.getResources().getColor(R.color.status_success));
                } else {
                    boolean equalsIgnoreCase = "TIMED_OUT".equalsIgnoreCase(status);
                    AdminResultReviewActivity adminResultReviewActivity = AdminResultReviewActivity.this;
                    if (equalsIgnoreCase) {
                        adminResultReviewActivity.binding.tvReviewStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
                        AdminResultReviewActivity.this.binding.tvReviewStatusBadge.setTextColor(AdminResultReviewActivity.this.getResources().getColor(R.color.status_danger));
                    } else {
                        adminResultReviewActivity.binding.tvReviewStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
                        AdminResultReviewActivity.this.binding.tvReviewStatusBadge.setTextColor(AdminResultReviewActivity.this.getResources().getColor(R.color.brand_primary));
                    }
                }
                String sName = (data.getStudentName() != null && !data.getStudentName().trim().isEmpty())
                        ? data.getStudentName() : AdminResultReviewActivity.this.getIntent().getStringExtra("student_name");
                AdminResultReviewActivity.this.binding.tvReviewStudentName.setText(sName != null ? sName : "Student");
                AdminResultReviewActivity.this.binding.tvReviewStudentEmail.setText(data.getStudentEmail() != null ? data.getStudentEmail() : "");
                String sClass = (data.getClassName() != null && !data.getClassName().trim().isEmpty())
                        ? data.getClassName() : AdminResultReviewActivity.this.getIntent().getStringExtra("class_name");
                if (AdminResultReviewActivity.this.binding.tvReviewStudentClass != null) {
                    AdminResultReviewActivity.this.binding.tvReviewStudentClass.setText("Class: " + (sClass != null ? sClass : "-"));
                }
                int officialRank = AdminResultReviewActivity.this.getIntent().getIntExtra("official_rank", 0);
                if (officialRank > 0 && AdminResultReviewActivity.this.binding.tvReviewOfficialRankBadge != null) {
                    AdminResultReviewActivity.this.binding.tvReviewOfficialRankBadge.setText("Official Rank #" + officialRank);
                    AdminResultReviewActivity.this.binding.tvReviewOfficialRankBadge.setVisibility(View.VISIBLE);
                } else if (AdminResultReviewActivity.this.binding.tvReviewOfficialRankBadge != null) {
                    AdminResultReviewActivity.this.binding.tvReviewOfficialRankBadge.setVisibility(View.GONE);
                }

                if (AdminResultReviewActivity.this.binding.tvReviewPublicationBadge != null) {
                    if (data.isPublished()) {
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setText("Results Released");
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setBackgroundResource(R.drawable.bg_badge_success);
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setTextColor(AdminResultReviewActivity.this.getResources().getColor(R.color.status_success));
                    } else {
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setText("Results Hidden");
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setBackgroundResource(R.drawable.bg_badge_info);
                        AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setTextColor(AdminResultReviewActivity.this.getResources().getColor(R.color.brand_primary));
                    }
                    AdminResultReviewActivity.this.binding.tvReviewPublicationBadge.setVisibility(View.VISIBLE);
                }
                String attemptTime = data.getSubmissionTime() != null && !data.getSubmissionTime().isEmpty()
                        ? data.getSubmissionTime() : data.getServerStartTime();
                if (attemptTime != null && !attemptTime.isEmpty()) {
                    AdminResultReviewActivity.this.binding.tvReviewSubmittedTime.setText("Attempt Date: " + attemptTime);
                } else {
                    AdminResultReviewActivity.this.binding.tvReviewSubmittedTime.setText("");
                }
                if (data.getTimeTakenSeconds() != null && data.getTimeTakenSeconds().intValue() > 0) {
                    int sec = data.getTimeTakenSeconds().intValue();
                    int mins = sec / 60;
                    int remSec = sec % 60;
                    AdminResultReviewActivity.this.binding.tvReviewDuration.setText("Time Taken: " + mins + "m " + remSec + "s");
                } else {
                    AdminResultReviewActivity.this.binding.tvReviewDuration.setText("Time Taken: -");
                }
                if (data.getScore() != null && data.getTotalMarks() != null) {
                    AdminResultReviewActivity.this.binding.tvReviewScoreDisplay.setText(data.getScore() + " / " + data.getTotalMarks());
                } else {
                    AdminResultReviewActivity.this.binding.tvReviewScoreDisplay.setText("-");
                }
                Double percentage = data.getPercentage();
                if (percentage != null) {
                    AdminResultReviewActivity.this.binding.tvReviewPercentageDisplay.setText(String.format(Locale.getDefault(), "%.1f%%", percentage));
                } else {
                    AdminResultReviewActivity.this.binding.tvReviewPercentageDisplay.setText("-");
                }
                int correct = data.getCorrectCount() != null ? data.getCorrectCount() : 0;
                int wrong = data.getWrongCount() != null ? data.getWrongCount() : 0;
                int unanswered = data.getUnansweredCount() != null ? data.getUnansweredCount() : 0;
                AdminResultReviewActivity.this.binding.tvReviewCorrectPill.setText("✓ " + correct + " Correct");
                AdminResultReviewActivity.this.binding.tvReviewWrongPill.setText("✗ " + wrong + " Wrong");
                AdminResultReviewActivity.this.binding.tvReviewUnansweredPill.setText("○ " + unanswered + " Unanswered");
                if (data.getQuestionsReview() != null && !data.getQuestionsReview().isEmpty()) {
                    AdminResultReviewActivity.this.reviewAdapter.setItems(data.getQuestionsReview());
                    AdminResultReviewActivity.this.binding.tvReviewSectionHeader.setVisibility(0);
                    AdminResultReviewActivity.this.binding.rvAdminQuestionReview.setVisibility(0);
                } else {
                    AdminResultReviewActivity.this.binding.tvReviewSectionHeader.setVisibility(8);
                    AdminResultReviewActivity.this.binding.rvAdminQuestionReview.setVisibility(8);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminResultReviewActivity.this.showError(message != null ? message : "Failed to load submission review.");
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showError(String msg) {
        this.binding.pbReviewLoading.setVisibility(8);
        this.binding.contentLayoutReview.setVisibility(8);
        this.binding.errorViewReview.setVisibility(0);
        this.binding.tvReviewErrorMessage.setText(msg);
    }
}
