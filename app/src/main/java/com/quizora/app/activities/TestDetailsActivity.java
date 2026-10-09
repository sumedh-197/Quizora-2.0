package com.quizora.app.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.quizora.app.R;
import com.quizora.app.activities.TestDetailsActivity;
import com.quizora.app.adapters.AdminAssignmentAdapter;
import com.quizora.app.adapters.AdminQuestionAdapter;
import com.quizora.app.adapters.AdminSubmissionAdapter;
import com.quizora.app.databinding.ActivityTestDetailsBinding;
import com.quizora.app.models.AdminAssignmentModel;
import com.quizora.app.models.AdminAttemptModel;
import com.quizora.app.models.AdminQuestionModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.models.ClassModel;
import com.quizora.app.repository.AdminRepository;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import android.widget.RadioGroup;
import com.google.android.material.radiobutton.MaterialRadioButton;
import com.google.android.material.textfield.TextInputLayout;
import com.quizora.app.models.UserModel;

/* loaded from: classes14.dex */
public class TestDetailsActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private AdminAssignmentAdapter assignmentAdapter;
    private ActivityTestDetailsBinding binding;
    private MaterialButton btnSubmissionsTogglePublish;
    private ChipGroup chipGroupSubmissions;
    private View contentLayoutSubmissions;
    private AdminTestModel currentTest;
    private View errorViewSubmissions;
    private TextInputEditText etSearchSubmissions;
    private View overviewView;
    private ProgressBar pbSubmissions;
    private ProgressBar pbSubmissionsPublish;
    private AdminQuestionAdapter questionAdapter;
    private View questionsView;
    private View scheduleView;
    private View studentsView;
    private AdminSubmissionAdapter submissionAdapter;
    private View submissionsView;
    private int testId;
    private TextView tvEmptySubmissions;
    private TextView tvSubmissionsCount;
    private TextView tvSubmissionsResultBadge;
    private TextView tvSubmissionsResultNotice;
    private String selectedStatusFilter = "ALL";
    private int currentTab = 0;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityTestDetailsBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(this.binding.getRoot(), new OnApplyWindowInsetsListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda28
            @Override // androidx.core.view.OnApplyWindowInsetsListener
            public final WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat windowInsetsCompat) {
                return TestDetailsActivity.lambda$onCreate$0(view, windowInsetsCompat);
            }
        });
        this.testId = getIntent().getIntExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, 0);
        if (this.testId <= 0) {
            this.testId = getIntent().getIntExtra("extra_test_id", 0);
        }
        if (this.testId <= 0) {
            this.testId = getIntent().getIntExtra("test_id", 0);
        }
        if (this.testId <= 0) {
            Toast.makeText(this, "Invalid Test ID", 0).show();
            finish();
        } else {
            this.adminRepository = new AdminRepository(this);
            this.binding.btnBackTestDetails.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda29
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7465x2b4fe5a9(view);
                }
            });
            setupTabButtons();
            loadTestInfo();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ WindowInsetsCompat lambda$onCreate$0(View v, WindowInsetsCompat insets) {
        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
        v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
        return insets;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7465x2b4fe5a9(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    public void onResume() {
        super.onResume();
        if (this.testId > 0) {
            loadTestInfo();
        }
    }

    public static final int TAB_OVERVIEW = 0;
    public static final int TAB_QUESTIONS = 1;
    public static final int TAB_STUDENTS = 2;
    public static final int TAB_SCHEDULE = 3;
    public static final int TAB_RESULTS = 4;
    private String selectedStudentStatusFilter = "ALL";

    private void setupTabButtons() {
        this.binding.tabBtnOverview.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TestDetailsActivity.this.switchTab(TAB_OVERVIEW);
            }
        });
        this.binding.tabBtnQuestions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TestDetailsActivity.this.switchTab(TAB_QUESTIONS);
            }
        });
        this.binding.tabBtnStudents.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TestDetailsActivity.this.switchTab(TAB_STUDENTS);
            }
        });
        this.binding.tabBtnSchedule.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TestDetailsActivity.this.switchTab(TAB_SCHEDULE);
            }
        });
        this.binding.tabBtnSubmissions.setVisibility(View.GONE);
        this.binding.tabBtnResults.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                TestDetailsActivity.this.switchTab(TAB_RESULTS);
            }
        });
    }

    private void configureTabsForTestStatus() {
        String status = (this.currentTest != null && this.currentTest.getStatus() != null)
                ? this.currentTest.getStatus().toUpperCase(Locale.ROOT) : "DRAFT";
        boolean isCompleted = "COMPLETED".equals(status);

        this.binding.tabBtnOverview.setVisibility(View.VISIBLE);
        this.binding.tabBtnQuestions.setVisibility(isCompleted ? View.GONE : View.VISIBLE);
        this.binding.tabBtnStudents.setVisibility(View.VISIBLE);
        this.binding.tabBtnSchedule.setVisibility(isCompleted ? View.GONE : View.VISIBLE);
        this.binding.tabBtnSubmissions.setVisibility(View.GONE);
        this.binding.tabBtnResults.setVisibility(View.VISIBLE);

        if (isCompleted && (this.currentTab == TAB_QUESTIONS || this.currentTab == TAB_SCHEDULE)) {
            this.currentTab = TAB_OVERVIEW;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void switchTab(int tabIndex) {
        this.currentTab = tabIndex;
        updateTabButtonStyles();
        this.binding.tabContentContainer.removeAllViews();
        if (this.currentTest == null) {
            return;
        }
        switch (tabIndex) {
            case TAB_OVERVIEW:
                renderOverviewTab();
                break;
            case TAB_QUESTIONS:
                renderQuestionsTab();
                break;
            case TAB_STUDENTS:
                renderStudentsTab();
                break;
            case TAB_SCHEDULE:
                renderScheduleTab();
                break;
            case TAB_RESULTS:
            case 5:
                renderSubmissionsTab();
                break;
        }
        View targetTab = getTabButtonByIndex(tabIndex);
        if (targetTab != null && targetTab.getVisibility() == View.VISIBLE) {
            scrollToTab(targetTab);
        }
    }

    private View getTabButtonByIndex(int index) {
        switch (index) {
            case TAB_OVERVIEW:
                return this.binding.tabBtnOverview;
            case TAB_QUESTIONS:
                return this.binding.tabBtnQuestions;
            case TAB_STUDENTS:
                return this.binding.tabBtnStudents;
            case TAB_SCHEDULE:
                return this.binding.tabBtnSchedule;
            case TAB_RESULTS:
            case 5:
                return this.binding.tabBtnResults;
            default:
                return null;
        }
    }

    private void scrollToTab(final View tabView) {
        if (this.binding.hsvTabs == null || tabView == null) {
            return;
        }
        this.binding.hsvTabs.post(new Runnable() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                TestDetailsActivity.this.m7477x181680e8(tabView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7477x181680e8(View tabView) {
        int scrollX = (tabView.getLeft() - (this.binding.hsvTabs.getWidth() / 2)) + (tabView.getWidth() / 2);
        this.binding.hsvTabs.smoothScrollTo(Math.max(0, scrollX), 0);
    }

    private void updateTabButtonStyles() {
        int activeBg = getResources().getColor(R.color.brand_primary);
        int activeText = getResources().getColor(R.color.white);
        int inactiveText = getResources().getColor(R.color.text_secondary);
        setTabButtonStyle(this.binding.tabBtnOverview, this.currentTab == TAB_OVERVIEW, activeBg, activeText, inactiveText);
        setTabButtonStyle(this.binding.tabBtnQuestions, this.currentTab == TAB_QUESTIONS, activeBg, activeText, inactiveText);
        setTabButtonStyle(this.binding.tabBtnStudents, this.currentTab == TAB_STUDENTS, activeBg, activeText, inactiveText);
        setTabButtonStyle(this.binding.tabBtnSchedule, this.currentTab == TAB_SCHEDULE, activeBg, activeText, inactiveText);
        setTabButtonStyle(this.binding.tabBtnSubmissions, false, activeBg, activeText, inactiveText);
        setTabButtonStyle(this.binding.tabBtnResults, this.currentTab == TAB_RESULTS || this.currentTab == 5, activeBg, activeText, inactiveText);
    }

    private void setTabButtonStyle(MaterialButton btn, boolean isActive, int activeBg, int activeText, int inactiveText) {
        if (isActive) {
            btn.setBackgroundColor(activeBg);
            btn.setTextColor(activeText);
        } else {
            btn.setBackgroundColor(0);
            btn.setTextColor(inactiveText);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadTestInfo() {
        this.binding.pbTestDetailsLoading.setVisibility(0);
        this.adminRepository.getTests(new AdminRepository.ApiCallback<List<AdminTestModel>>() { // from class: com.quizora.app.activities.TestDetailsActivity.1
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<AdminTestModel> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                TestDetailsActivity.this.binding.pbTestDetailsLoading.setVisibility(8);
                if (data != null) {
                    Iterator<AdminTestModel> it = data.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            break;
                        }
                        AdminTestModel t = it.next();
                        if (t.getId() == TestDetailsActivity.this.testId) {
                            TestDetailsActivity.this.currentTest = t;
                            break;
                        }
                    }
                }
                AdminTestModel adminTestModel = TestDetailsActivity.this.currentTest;
                TestDetailsActivity testDetailsActivity = TestDetailsActivity.this;
                if (adminTestModel != null) {
                    testDetailsActivity.populateHeader();
                    testDetailsActivity.configureTabsForTestStatus();
                    TestDetailsActivity.this.switchTab(TestDetailsActivity.this.currentTab);
                } else {
                    Toast.makeText(testDetailsActivity, "Test details not found.", 0).show();
                    TestDetailsActivity.this.finish();
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                TestDetailsActivity.this.binding.pbTestDetailsLoading.setVisibility(8);
                Toast.makeText(TestDetailsActivity.this, "Error: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void populateHeader() {
        this.binding.tvTestDetailsHeaderTitle.setText(this.currentTest.getTitle());
        this.binding.tvTestDetailsHeaderSubtitle.setText(this.currentTest.getSubject() + " • " + this.currentTest.getScheduleMode());
        String status = this.currentTest.getStatus().toUpperCase();
        this.binding.tvTestDetailsStatusBadge.setText(status);
        if ("PUBLISHED".equals(status)) {
            this.binding.tvTestDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            this.binding.tvTestDetailsStatusBadge.setTextColor(getResources().getColor(R.color.status_success));
            return;
        }
        if ("DRAFT".equals(status)) {
            this.binding.tvTestDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            this.binding.tvTestDetailsStatusBadge.setTextColor(getResources().getColor(R.color.status_warning));
            return;
        }
        boolean equals = "COMPLETED".equals(status);
        ActivityTestDetailsBinding activityTestDetailsBinding = this.binding;
        if (equals) {
            activityTestDetailsBinding.tvTestDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_info);
            this.binding.tvTestDetailsStatusBadge.setTextColor(getResources().getColor(R.color.brand_primary));
        } else {
            activityTestDetailsBinding.tvTestDetailsStatusBadge.setBackgroundResource(R.drawable.bg_badge_danger);
            this.binding.tvTestDetailsStatusBadge.setTextColor(getResources().getColor(R.color.status_danger));
        }
    }

    private void renderOverviewTab() {
        this.overviewView = LayoutInflater.from(this).inflate(R.layout.layout_test_details_overview, (ViewGroup) this.binding.tabContentContainer, false);
        this.binding.tabContentContainer.addView(this.overviewView);
        TextView tvTitle = (TextView) this.overviewView.findViewById(R.id.tvOverviewTitle);
        TextView tvSubj = (TextView) this.overviewView.findViewById(R.id.tvOverviewSubject);
        TextView tvDesc = (TextView) this.overviewView.findViewById(R.id.tvOverviewDescription);
        TextView tvQuestions = (TextView) this.overviewView.findViewById(R.id.tvOverviewQuestionCount);
        TextView tvMarks = (TextView) this.overviewView.findViewById(R.id.tvOverviewTotalMarks);
        TextView tvAssigned = (TextView) this.overviewView.findViewById(R.id.tvOverviewAssignedStudents);
        TextView tvAttempts = (TextView) this.overviewView.findViewById(R.id.tvOverviewAttempts);
        TextView tvMode = (TextView) this.overviewView.findViewById(R.id.tvOverviewScheduleMode);
        TextView tvDur = (TextView) this.overviewView.findViewById(R.id.tvOverviewDuration);
        TextView tvNeg = (TextView) this.overviewView.findViewById(R.id.tvOverviewNegativeMarks);
        MaterialButton btnPublish = (MaterialButton) this.overviewView.findViewById(R.id.btnPublishTest);
        MaterialButton btnDelete = (MaterialButton) this.overviewView.findViewById(R.id.btnDeleteTest);
        tvTitle.setText(this.currentTest.getTitle());
        tvSubj.setText(this.currentTest.getSubject());
        tvDesc.setText(this.currentTest.getDescription().isEmpty() ? "No description provided." : this.currentTest.getDescription());
        tvQuestions.setText(String.valueOf(this.currentTest.getQuestionCount()));
        tvMarks.setText(String.valueOf(this.currentTest.getTotalMarks()));
        tvAssigned.setText(String.valueOf(this.currentTest.getAssignedStudentCount()));
        String schedInfo = "Schedule Mode: " + this.currentTest.getScheduleMode();
        if (this.currentTest.getStartTime() != null && !this.currentTest.getStartTime().trim().isEmpty()) {
            schedInfo += "\nSchedule Window: " + this.currentTest.getStartTime();
            if (this.currentTest.getEndTime() != null && !this.currentTest.getEndTime().trim().isEmpty()) {
                schedInfo += " to " + this.currentTest.getEndTime();
            }
        }
        tvMode.setText(schedInfo);
        tvDur.setText("Duration: " + this.currentTest.getDurationMinutes() + " Minutes");
        tvNeg.setText("Negative Marking: -" + this.currentTest.getNegativeMarkPerQuestion() + " mark per wrong answer");
        TextView tvResultMode = (TextView) this.overviewView.findViewById(R.id.tvOverviewResultMode);
        if (tvResultMode != null) {
            String mode = this.currentTest.getResultMode();
            if (mode == null || mode.trim().isEmpty()) {
                mode = "MANUAL";
            }
            tvResultMode.setText("Result Mode: " + mode.toUpperCase() + ("INSTANT".equalsIgnoreCase(mode) ? " (Instant Score Release)" : " (Manual Admin Publish)"));
        }
        MaterialButton btnPreview = (MaterialButton) this.overviewView.findViewById(R.id.btnPreviewTest);
        if (btnPreview != null) {
            btnPreview.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda25
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7468x4cab3182(view);
                }
            });
        }
        String status = this.currentTest.getStatus() != null ? this.currentTest.getStatus().toUpperCase() : "DRAFT";
        boolean isDraft = "DRAFT".equals(status);
        if (isDraft) {
            btnPublish.setVisibility(0);
            btnPublish.setEnabled(true);
            btnPublish.setText("Publish Assessment");
            btnPublish.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda26
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7466x4228683e(view);
                }
            });
        } else {
            btnPublish.setVisibility(8);
        }
        if (isDraft && this.currentTest.getAttemptCount() == 0) {
            btnDelete.setVisibility(0);
            btnDelete.setEnabled(true);
            btnDelete.setText("Delete Assessment");
            btnDelete.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda27
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7467x85b385ff(view);
                }
            });
        } else {
            btnDelete.setVisibility(8);
        }
        TextView tvResultBadge = (TextView) this.overviewView.findViewById(R.id.tvOverviewResultStatusBadge);
        TextView tvResultNotice = (TextView) this.overviewView.findViewById(R.id.tvOverviewResultNotice);
        MaterialButton btnToggleResults = (MaterialButton) this.overviewView.findViewById(R.id.btnOverviewToggleResultPublication);
        updateResultPublicationUI(tvResultBadge, tvResultNotice, btnToggleResults);

        View btnConfigureSched = this.overviewView.findViewById(R.id.btnOverviewConfigureSchedule);
        if (btnConfigureSched != null) {
            if ("COMPLETED".equalsIgnoreCase(status)) {
                btnConfigureSched.setVisibility(View.GONE);
            } else {
                btnConfigureSched.setVisibility(View.VISIBLE);
                btnConfigureSched.setOnClickListener(v -> switchTab(TAB_SCHEDULE));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7468x4cab3182(View v) {
        Intent intent = new Intent(this, (Class<?>) AdminTestPreviewActivity.class);
        intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, this.testId);
        intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_JSON, new Gson().toJson(this.currentTest));
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7466x4228683e(View v) {
        confirmPublishTest();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7467x85b385ff(View v) {
        confirmDeleteTest();
    }

    private void confirmPublishTest() {
        if (this.currentTest == null) return;

        if (this.currentTest.getTitle() == null || this.currentTest.getTitle().trim().isEmpty()) {
            Toast.makeText(this, "Cannot publish: Test title is required.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getSubject() == null || this.currentTest.getSubject().trim().isEmpty()) {
            Toast.makeText(this, "Cannot publish: Subject / course is required.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getQuestionCount() <= 0) {
            Toast.makeText(this, "Cannot publish: Assessment must have at least 1 question before publishing.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getAssignedStudentCount() <= 0) {
            Toast.makeText(this, "Cannot publish: Assessment must have at least 1 assigned student, class, or group.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getDurationMinutes() <= 0) {
            Toast.makeText(this, "Cannot publish: Assessment duration must be greater than 0 minutes.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getStartTime() == null || this.currentTest.getStartTime().trim().isEmpty()) {
            Toast.makeText(this, "Cannot publish: Assessment start time is required. Please set schedule first.", Toast.LENGTH_LONG).show();
            return;
        }

        if (this.currentTest.getEndTime() != null && !this.currentTest.getEndTime().trim().isEmpty()) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
                Date endD = sdf.parse(this.currentTest.getEndTime().trim());
                if (endD != null && endD.getTime() < System.currentTimeMillis()) {
                    Toast.makeText(this, "Cannot publish: Schedule end time has expired. Please update schedule first.", Toast.LENGTH_LONG).show();
                    return;
                }
            } catch (Exception ignored) {}
        }

        new AlertDialog.Builder(this)
                .setTitle("Publish Assessment")
                .setMessage("Are you sure you want to publish \"" + this.currentTest.getTitle() + "\"?\n\nStudents will be able to view and attempt the assessment according to the schedule. This requires your 4-digit Security PIN.")
                .setPositiveButton("Proceed with PIN", (dialogInterface, i) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            TestDetailsActivity.this,
                            "Publish Assessment",
                            "Test: " + (currentTest != null ? currentTest.getTitle() : "ID #" + testId),
                            pin -> executePublishTest(pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void executePublishTest(String pin) {
        this.adminRepository.publishTest(this.testId, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                Toast.makeText(TestDetailsActivity.this, "Assessment published successfully!", Toast.LENGTH_SHORT).show();
                loadTestInfo();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                Toast.makeText(TestDetailsActivity.this, "Failed to publish: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmUnpublishResults() {
        new AlertDialog.Builder(this)
                .setTitle("Unpublish Results")
                .setMessage("Unpublish results for this test?\n\nStudent score reviews and answers will be hidden until re-published. This requires your 4-digit Security PIN.")
                .setPositiveButton("Proceed with PIN", (dialogInterface, i) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            TestDetailsActivity.this,
                            "Unpublish Results",
                            "Test: " + (currentTest != null ? currentTest.getTitle() : "ID #" + testId),
                            pin -> performUnpublishResults(pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performUnpublishResults(String pin) {
        if (this.pbSubmissionsPublish != null) {
            this.pbSubmissionsPublish.setVisibility(View.VISIBLE);
        }
        if (this.btnSubmissionsTogglePublish != null) {
            this.btnSubmissionsTogglePublish.setEnabled(false);
        }
        this.adminRepository.publishResults(this.testId, false, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissionsPublish != null) {
                    TestDetailsActivity.this.pbSubmissionsPublish.setVisibility(View.GONE);
                }
                if (TestDetailsActivity.this.btnSubmissionsTogglePublish != null) {
                    TestDetailsActivity.this.btnSubmissionsTogglePublish.setEnabled(true);
                }
                Toast.makeText(TestDetailsActivity.this, message != null ? message : "Results unpublished successfully!", Toast.LENGTH_SHORT).show();
                if (TestDetailsActivity.this.currentTest != null) {
                    TestDetailsActivity.this.currentTest.setResultPublished(false);
                }
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissionsPublish != null) {
                    TestDetailsActivity.this.pbSubmissionsPublish.setVisibility(View.GONE);
                }
                if (TestDetailsActivity.this.btnSubmissionsTogglePublish != null) {
                    TestDetailsActivity.this.btnSubmissionsTogglePublish.setEnabled(true);
                }
                Toast.makeText(TestDetailsActivity.this, "Failed to unpublish: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDeleteTest() {
        new AlertDialog.Builder(this).setTitle("Delete Assessment").setMessage("Are you sure you want to permanently delete '" + this.currentTest.getTitle() + "'? This action cannot be undone.").setPositiveButton("Delete", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                TestDetailsActivity.this.m7462x64741e0a(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7462x64741e0a(DialogInterface dialog, int which) {
        this.adminRepository.deleteTest(this.testId, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.TestDetailsActivity.3
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, message != null ? message : "Test deleted successfully.", 0).show();
                TestDetailsActivity.this.finish();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Delete failed: " + message, 1).show();
            }
        });
    }

    private void confirmPublishResults() {
        new AlertDialog.Builder(this)
                .setTitle("Publish Results")
                .setMessage("Publish results for this completed test?\n\nOnce published, student result visibility will be enabled. This requires your 4-digit Security PIN.")
                .setPositiveButton("Proceed with PIN", (dialogInterface, i) -> {
                    com.quizora.app.utils.PinAuthDialog.show(
                            TestDetailsActivity.this,
                            "Publish Assessment Results",
                            "Test: " + (currentTest != null ? currentTest.getTitle() : "ID #" + testId),
                            pin -> performPublishResults(pin)
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performPublishResults(String pin) {
        if (this.pbSubmissionsPublish != null) {
            this.pbSubmissionsPublish.setVisibility(View.VISIBLE);
        }
        if (this.btnSubmissionsTogglePublish != null) {
            this.btnSubmissionsTogglePublish.setEnabled(false);
        }
        this.adminRepository.publishResults(this.testId, true, pin, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissionsPublish != null) {
                    TestDetailsActivity.this.pbSubmissionsPublish.setVisibility(8);
                }
                if (TestDetailsActivity.this.btnSubmissionsTogglePublish != null) {
                    TestDetailsActivity.this.btnSubmissionsTogglePublish.setEnabled(true);
                }
                Toast.makeText(TestDetailsActivity.this, message != null ? message : "Results published successfully!", 0).show();
                if (TestDetailsActivity.this.currentTest != null) {
                    TestDetailsActivity.this.currentTest.setResultPublished(true);
                }
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissionsPublish != null) {
                    TestDetailsActivity.this.pbSubmissionsPublish.setVisibility(8);
                }
                if (TestDetailsActivity.this.btnSubmissionsTogglePublish != null) {
                    TestDetailsActivity.this.btnSubmissionsTogglePublish.setEnabled(true);
                }
                Toast.makeText(TestDetailsActivity.this, "Failed to publish results: " + message, 1).show();
            }
        });
    }

    private void renderQuestionsTab() {
        this.questionsView = LayoutInflater.from(this).inflate(R.layout.layout_test_details_questions, (ViewGroup) this.binding.tabContentContainer, false);
        this.binding.tabContentContainer.addView(this.questionsView);
        MaterialButton btnAdd = (MaterialButton) this.questionsView.findViewById(R.id.btnAddQuestion);
        EditText etSearch = (EditText) this.questionsView.findViewById(R.id.etQuestionSearch);
        final ProgressBar pb = (ProgressBar) this.questionsView.findViewById(R.id.pbQuestionsLoading);
        final TextView tvEmpty = (TextView) this.questionsView.findViewById(R.id.tvEmptyQuestions);
        final RecyclerView rv = (RecyclerView) this.questionsView.findViewById(R.id.rvQuestionsList);
        String testStatus = this.currentTest.getStatus() != null ? this.currentTest.getStatus().toUpperCase() : "DRAFT";
        boolean isDraft = "DRAFT".equals(testStatus);
        boolean isPublished = "PUBLISHED".equals(testStatus);
        boolean hasAttempts = this.currentTest.getAttemptCount() > 0;
        boolean canEditQuestions = isDraft || (isPublished && !hasAttempts);
        boolean canDeleteQuestions = isDraft && !hasAttempts;
        boolean canAddQuestions = isDraft && !hasAttempts;
        rv.setLayoutManager(new LinearLayoutManager(this));
        this.questionAdapter = new AdminQuestionAdapter(new AdminQuestionAdapter.OnQuestionActionListener() {
            @Override
            public void onEdit(AdminQuestionModel question) {
                Intent intent = new Intent(TestDetailsActivity.this, (Class<?>) AddQuestionActivity.class);
                intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, TestDetailsActivity.this.testId);
                intent.putExtra("question_json", new Gson().toJson(question));
                TestDetailsActivity.this.startActivity(intent);
            }

            @Override
            public void onDuplicate(AdminQuestionModel question) {
                TestDetailsActivity.this.duplicateQuestion(question);
            }

            @Override
            public void onDelete(AdminQuestionModel question) {
                TestDetailsActivity.this.confirmDeleteQuestion(question);
            }

            @Override
            public void onView(AdminQuestionModel question) {
                TestDetailsActivity.this.viewQuestionDetails(question);
            }
        });
        this.questionAdapter.setPermissions(canEditQuestions, canDeleteQuestions);
        rv.setAdapter(this.questionAdapter);
        if (!canAddQuestions) {
            btnAdd.setVisibility(8);
        } else {
            btnAdd.setVisibility(0);
            btnAdd.setEnabled(true);
            btnAdd.setText("+ Add Question");
            btnAdd.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7469x546088d1(view);
                }
            });
        }
        etSearch.addTextChangedListener(new TextWatcher() { // from class: com.quizora.app.activities.TestDetailsActivity.6
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (TestDetailsActivity.this.questionAdapter != null) {
                    TestDetailsActivity.this.questionAdapter.applyFilter(s.toString());
                }
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable s) {
            }
        });
        pb.setVisibility(0);
        this.adminRepository.getTestQuestions(this.testId, new AdminRepository.ApiCallback<List<AdminQuestionModel>>() { // from class: com.quizora.app.activities.TestDetailsActivity.7
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<AdminQuestionModel> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                pb.setVisibility(8);
                if (data == null || data.isEmpty()) {
                    tvEmpty.setVisibility(0);
                    rv.setVisibility(8);
                } else {
                    tvEmpty.setVisibility(8);
                    rv.setVisibility(0);
                    TestDetailsActivity.this.questionAdapter.setData(data);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                pb.setVisibility(8);
                Toast.makeText(TestDetailsActivity.this, "Error loading questions: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7469x546088d1(View v) {
        Intent intent = new Intent(this, (Class<?>) AddQuestionActivity.class);
        intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, this.testId);
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void confirmDeleteQuestion(final AdminQuestionModel question) {
        if (this.currentTest.getAttemptCount() > 0) {
            Toast.makeText(this, "Cannot delete questions: Test has existing attempts.", 0).show();
        } else {
            new AlertDialog.Builder(this).setTitle("Delete Question").setMessage("Are you sure you want to remove this question from the test?").setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda10
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    TestDetailsActivity.this.m7461x2d938379(question, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7461x2d938379(AdminQuestionModel question, DialogInterface dialog, int which) {
        this.adminRepository.deleteQuestion(this.testId, question.getQuestionId(), new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.TestDetailsActivity.8
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Question removed.", 0).show();
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Failed to remove question: " + message, 1).show();
            }
        });
    }

    private void duplicateQuestion(final AdminQuestionModel question) {
        if (question == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Duplicate Question")
                .setMessage("Are you sure you want to duplicate this question (Q" + question.getQuestionOrder() + ")?")
                .setPositiveButton("Duplicate", (dialog, which) -> {
                    List<HashMap<String, Object>> opts = new ArrayList<>();
                    if (question.getOptions() != null) {
                        for (AdminQuestionModel.OptionItem opt : question.getOptions()) {
                            HashMap<String, Object> map = new HashMap<>();
                            map.put("option_text", opt.getOptionText());
                            map.put("is_correct", opt.isCorrect() ? 1 : 0);
                            map.put("option_order", opt.getOptionOrder());
                            opts.add(map);
                        }
                    }
                    adminRepository.addQuestion(
                            this.testId,
                            question.getQuestionType(),
                            question.getQuestionText() + " (Copy)",
                            question.getMarks(),
                            question.getTopic(),
                            question.getDifficulty() != null ? question.getDifficulty() : "MEDIUM",
                            question.getExplanation(),
                            opts,
                            new AdminRepository.ApiCallback<Map<String, Object>>() {
                                @Override
                                public void onSuccess(Map<String, Object> data, String message) {
                                    if (isFinishing()) return;
                                    Toast.makeText(TestDetailsActivity.this, "Question duplicated successfully!", Toast.LENGTH_SHORT).show();
                                    loadTestInfo();
                                }

                                @Override
                                public void onError(String errorCode, String message) {
                                    if (isFinishing()) return;
                                    Toast.makeText(TestDetailsActivity.this, "Failed to duplicate question: " + message, Toast.LENGTH_LONG).show();
                                }
                            }
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void viewQuestionDetails(final AdminQuestionModel question) {
        if (question == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(question.getQuestionText()).append("\n\n");
        sb.append("Type: ").append(question.getQuestionType() != null ? question.getQuestionType().replace("_", " ") : "MCQ").append("\n");
        sb.append("Marks: ").append(question.getMarks()).append("\n\n");
        sb.append("Options:\n");
        if (question.getOptions() != null) {
            char ch = 'A';
            for (AdminQuestionModel.OptionItem opt : question.getOptions()) {
                sb.append("(").append(ch).append(") ").append(opt.getOptionText());
                if (opt.isCorrect()) {
                    sb.append("  [✓ Correct]");
                }
                sb.append("\n");
                ch++;
            }
        }
        if (question.getExplanation() != null && !question.getExplanation().trim().isEmpty()) {
            sb.append("\nExplanation:\n").append(question.getExplanation());
        }

        new AlertDialog.Builder(this)
                .setTitle("Question Q" + question.getQuestionOrder())
                .setMessage(sb.toString())
                .setPositiveButton("Close", null)
                .show();
    }

    private void renderStudentsTab() {
        this.studentsView = LayoutInflater.from(this).inflate(R.layout.layout_test_details_students, (ViewGroup) this.binding.tabContentContainer, false);
        this.binding.tabContentContainer.addView(this.studentsView);
        MaterialButton btnAssignClass = (MaterialButton) this.studentsView.findViewById(R.id.btnAssignClass);
        EditText etSearch = (EditText) this.studentsView.findViewById(R.id.etStudentSearch);
        final ProgressBar pb = (ProgressBar) this.studentsView.findViewById(R.id.pbAssignmentsLoading);
        final TextView tvEmpty = (TextView) this.studentsView.findViewById(R.id.tvEmptyAssignments);
        final RecyclerView rv = (RecyclerView) this.studentsView.findViewById(R.id.rvAssignmentsList);
        rv.setLayoutManager(new LinearLayoutManager(this));
        boolean isDraft = "DRAFT".equalsIgnoreCase(this.currentTest.getStatus());
        this.assignmentAdapter = new AdminAssignmentAdapter();
        this.assignmentAdapter.setAssignmentEditable(isDraft);
        this.assignmentAdapter.setOnUnassignClickListener(assignment -> confirmUnassignStudent(assignment));
        rv.setAdapter(this.assignmentAdapter);
        if (!isDraft) {
            btnAssignClass.setVisibility(8);
        } else {
            btnAssignClass.setVisibility(0);
            btnAssignClass.setEnabled(true);
            btnAssignClass.setText("+ Assign");
            btnAssignClass.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda9
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7473xd7b427a4(view);
                }
            });
        }
        ChipGroup chipGroup = (ChipGroup) this.studentsView.findViewById(R.id.chipGroupStudentsFilter);
        if (chipGroup != null) {
            chipGroup.setOnCheckedChangeListener(new ChipGroup.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(ChipGroup group, int checkedId) {
                    if (checkedId == R.id.chipStudentFilterCompleted) {
                        TestDetailsActivity.this.selectedStudentStatusFilter = "COMPLETED";
                    } else if (checkedId == R.id.chipStudentFilterInProgress) {
                        TestDetailsActivity.this.selectedStudentStatusFilter = "IN_PROGRESS";
                    } else if (checkedId == R.id.chipStudentFilterNotAttempted) {
                        TestDetailsActivity.this.selectedStudentStatusFilter = "NOT_ATTEMPTED";
                    } else {
                        TestDetailsActivity.this.selectedStudentStatusFilter = "ALL";
                    }
                    if (TestDetailsActivity.this.assignmentAdapter != null) {
                        String query = etSearch.getText() != null ? etSearch.getText().toString() : "";
                        TestDetailsActivity.this.assignmentAdapter.filter(TestDetailsActivity.this.selectedStudentStatusFilter, query);
                    }
                }
            });
        }
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (TestDetailsActivity.this.assignmentAdapter != null) {
                    TestDetailsActivity.this.assignmentAdapter.filter(TestDetailsActivity.this.selectedStudentStatusFilter, s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        pb.setVisibility(0);
        this.adminRepository.getTestAssignments(this.testId, new AdminRepository.ApiCallback<List<AdminAssignmentModel>>() { // from class: com.quizora.app.activities.TestDetailsActivity.10
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<AdminAssignmentModel> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                pb.setVisibility(8);
                if (data == null || data.isEmpty()) {
                    tvEmpty.setVisibility(0);
                    rv.setVisibility(8);
                } else {
                    tvEmpty.setVisibility(8);
                    rv.setVisibility(0);
                    TestDetailsActivity.this.assignmentAdapter.setData(data);
                }
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                pb.setVisibility(8);
                Toast.makeText(TestDetailsActivity.this, "Error loading assignments: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7473xd7b427a4(View v) {
        showAssignOptionsDialog();
    }

    private void showAssignOptionsDialog() {
        String[] options = {"Assign Individual Students", "Assign Entire Class", "Assign Student Group (Cross-Class)"};
        new AlertDialog.Builder(this)
                .setTitle("Assign Students to Test")
                .setItems(options, (dialogInterface, which) -> {
                    if (which == 0) {
                        showAssignIndividualStudentsDialog();
                    } else if (which == 1) {
                        showAssignClassDialog();
                    } else {
                        showAssignGroupDialog();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAssignIndividualStudentsDialog() {
        Intent intent = new Intent(this, AdminAssignStudentsActivity.class);
        intent.putExtra(AdminAssignStudentsActivity.EXTRA_TEST_ID, this.testId);
        intent.putExtra(AdminAssignStudentsActivity.EXTRA_TEST_TITLE, this.currentTest != null ? this.currentTest.getTitle() : "");
        startActivity(intent);
    }

    private void performIndividualStudentAssignment(final List<Integer> studentIds) {
        this.adminRepository.assignTestStudents(this.testId, studentIds, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) return;
                Toast.makeText(TestDetailsActivity.this, "Assigned " + studentIds.size() + " student(s) successfully!", Toast.LENGTH_SHORT).show();
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) return;
                Toast.makeText(TestDetailsActivity.this, "Assignment failed: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmUnassignStudent(final AdminAssignmentModel assignment) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Unassign Student")
                .setMessage("Remove " + assignment.getFullName() + " from this assessment? This will safely unassign the student while preserving their account and any historical records.")
                .setPositiveButton("Unassign", (dialog, which) -> {
                    adminRepository.unassignStudent(testId, assignment.getStudentId(), new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (isFinishing()) return;
                            Toast.makeText(TestDetailsActivity.this, "Student safely unassigned.", Toast.LENGTH_SHORT).show();
                            loadTestInfo();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (isFinishing()) return;
                            Toast.makeText(TestDetailsActivity.this, "Failed to unassign: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: com.quizora.app.activities.TestDetailsActivity$11, reason: invalid class name */
    /* loaded from: classes14.dex */
    public class AnonymousClass11 implements AdminRepository.ApiCallback<Map<String, Object>> {
        AnonymousClass11() {
        }

        @Override // com.quizora.app.repository.AdminRepository.ApiCallback
        public void onSuccess(Map<String, Object> data, String message) {
            if (TestDetailsActivity.this.isFinishing()) {
                return;
            }
            List<Map<String, Object>> groups = data != null ? (List) data.get("groups") : null;
            if (groups == null || groups.isEmpty()) {
                Toast.makeText(TestDetailsActivity.this, "No student groups found.", 0).show();
                return;
            }
            final String[] groupNames = new String[groups.size()];
            final int[] groupIds = new int[groups.size()];
            for (int i = 0; i < groups.size(); i++) {
                Map<String, Object> g = groups.get(i);
                groupNames[i] = String.valueOf(g.get("group_name"));
                groupIds[i] = ((Number) g.get("id")).intValue();
            }
            new AlertDialog.Builder(TestDetailsActivity.this).setTitle("Assign Student Group").setItems(groupNames, new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$11$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    TestDetailsActivity.AnonymousClass11.this.m7490x998986ed(groupIds, groupNames, dialogInterface, i2);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7490x998986ed(int[] groupIds, String[] groupNames, DialogInterface dialog, int which) {
            int gid = groupIds[which];
            String gName = groupNames[which];
            TestDetailsActivity.this.performGroupAssignment(gid, gName);
        }

        @Override // com.quizora.app.repository.AdminRepository.ApiCallback
        public void onError(String errorCode, String message) {
            if (TestDetailsActivity.this.isFinishing()) {
                return;
            }
            Toast.makeText(TestDetailsActivity.this, "Failed to load groups: " + message, 0).show();
        }
    }

    private void showAssignGroupDialog() {
        this.adminRepository.getGroups(new AnonymousClass11());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performGroupAssignment(int groupId, final String groupName) {
        this.adminRepository.assignTest(this.testId, null, null, Integer.valueOf(groupId), new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.TestDetailsActivity.12
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Assigned group " + groupName + "!", 0).show();
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Assignment failed: " + message, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: com.quizora.app.activities.TestDetailsActivity$13, reason: invalid class name */
    /* loaded from: classes14.dex */
    public class AnonymousClass13 implements AdminRepository.ApiCallback<List<ClassModel>> {
        AnonymousClass13() {
        }

        @Override // com.quizora.app.repository.AdminRepository.ApiCallback
        public void onSuccess(final List<ClassModel> classes, String message) {
            if (TestDetailsActivity.this.isFinishing()) {
                return;
            }
            if (classes == null || classes.isEmpty()) {
                Toast.makeText(TestDetailsActivity.this, "No active classes available to assign.", 0).show();
                return;
            }
            String[] classNames = new String[classes.size()];
            for (int i = 0; i < classes.size(); i++) {
                classNames[i] = classes.get(i).getClassName();
            }
            new AlertDialog.Builder(TestDetailsActivity.this).setTitle("Assign Entire Class").setItems(classNames, new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$13$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    TestDetailsActivity.AnonymousClass13.this.m7491x998986ef(classes, dialogInterface, i2);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }

        /* JADX INFO: Access modifiers changed from: package-private */
        public /* synthetic */ void m7491x998986ef(List classes, DialogInterface dialog, int which) {
            ClassModel selectedClass = (ClassModel) classes.get(which);
            TestDetailsActivity.this.performClassAssignment(selectedClass.getId(), selectedClass.getClassName());
        }

        @Override // com.quizora.app.repository.AdminRepository.ApiCallback
        public void onError(String errorCode, String message) {
            if (TestDetailsActivity.this.isFinishing()) {
                return;
            }
            Toast.makeText(TestDetailsActivity.this, "Failed to load classes: " + message, 0).show();
        }
    }

    private void showAssignClassDialog() {
        this.adminRepository.getClasses(new AnonymousClass13());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performClassAssignment(int classId, final String className) {
        this.adminRepository.assignTest(this.testId, null, Integer.valueOf(classId), null, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.TestDetailsActivity.14
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Assigned to class " + className + "!", 0).show();
                TestDetailsActivity.this.loadTestInfo();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(TestDetailsActivity.this, "Assignment failed: " + message, 1).show();
            }
        });
    }

    private void renderScheduleTab() {
        this.scheduleView = LayoutInflater.from(this).inflate(R.layout.layout_test_details_schedule, (ViewGroup) this.binding.tabContentContainer, false);
        this.binding.tabContentContainer.addView(this.scheduleView);
        TextView tvNotice = (TextView) this.scheduleView.findViewById(R.id.tvSchedStatusNotice);
        final TextView tvModeDisplay = (TextView) this.scheduleView.findViewById(R.id.tvSchedModeDisplay);
        RadioGroup rgMode = (RadioGroup) this.scheduleView.findViewById(R.id.rgScheduleModeDetails);
        MaterialRadioButton rbFixed = (MaterialRadioButton) this.scheduleView.findViewById(R.id.rbSchedFixed);
        MaterialRadioButton rbFlexible = (MaterialRadioButton) this.scheduleView.findViewById(R.id.rbSchedFlexible);
        final TextInputLayout tilStartTime = (TextInputLayout) this.scheduleView.findViewById(R.id.tilEditStartTime);
        final TextInputLayout tilEndTime = (TextInputLayout) this.scheduleView.findViewById(R.id.tilEditEndTime);
        final EditText etStartTime = (EditText) this.scheduleView.findViewById(R.id.etEditStartTime);
        final EditText etEndTime = (EditText) this.scheduleView.findViewById(R.id.etEditEndTime);
        final EditText etDuration = (EditText) this.scheduleView.findViewById(R.id.etEditDuration);
        final EditText etNeg = (EditText) this.scheduleView.findViewById(R.id.etEditNegativeMark);
        final MaterialButton btnSave = (MaterialButton) this.scheduleView.findViewById(R.id.btnSaveSchedule);
        final ProgressBar pb = (ProgressBar) this.scheduleView.findViewById(R.id.pbScheduleSaving);

        String initialMode = this.currentTest.getScheduleMode() != null ? this.currentTest.getScheduleMode() : "FIXED";
        final String[] activeScheduleMode = { "FLEXIBLE".equalsIgnoreCase(initialMode) ? "FLEXIBLE" : "FIXED" };

        RadioGroup rgResultMode = (RadioGroup) this.scheduleView.findViewById(R.id.rgResultModeDetails);
        MaterialRadioButton rbManual = (MaterialRadioButton) this.scheduleView.findViewById(R.id.rbResultModeManual);
        MaterialRadioButton rbInstant = (MaterialRadioButton) this.scheduleView.findViewById(R.id.rbResultModeInstant);

        String initialResultMode = this.currentTest.getResultMode() != null ? this.currentTest.getResultMode() : "MANUAL";
        final String[] activeResultMode = { "INSTANT".equalsIgnoreCase(initialResultMode) ? "INSTANT" : "MANUAL" };
        if ("INSTANT".equalsIgnoreCase(activeResultMode[0])) {
            if (rbInstant != null) rbInstant.setChecked(true);
        } else {
            if (rbManual != null) rbManual.setChecked(true);
        }
        if (rgResultMode != null) {
            rgResultMode.setOnCheckedChangeListener((group, checkedId) -> {
                if (checkedId == R.id.rbResultModeInstant) {
                    activeResultMode[0] = "INSTANT";
                } else {
                    activeResultMode[0] = "MANUAL";
                }
            });
        }

        if ("FLEXIBLE".equalsIgnoreCase(activeScheduleMode[0])) {
            if (rbFlexible != null) rbFlexible.setChecked(true);
        } else {
            if (rbFixed != null) rbFixed.setChecked(true);
        }

        etStartTime.setText(this.currentTest.getStartTime());
        etEndTime.setText(this.currentTest.getEndTime());
        etDuration.setText(String.valueOf(this.currentTest.getDurationMinutes()));
        etNeg.setText(String.valueOf(this.currentTest.getNegativeMarkPerQuestion()));

        boolean isDraft = "DRAFT".equalsIgnoreCase(this.currentTest.getStatus());
        boolean isLocked = this.currentTest.getAttemptCount() > 0 || !isDraft;

        Runnable updateModeDisplay = () -> {
            boolean isFlex = "FLEXIBLE".equalsIgnoreCase(activeScheduleMode[0]);
            tvModeDisplay.setText("Mode: " + activeScheduleMode[0] + (isFlex ? " (Window mode)" : " (Auto-calculated end)"));
            if (tilStartTime != null) {
                tilStartTime.setHint(isFlex ? "Available From (YYYY-MM-DD HH:MM:SS)" : "Start Date / Time (YYYY-MM-DD HH:MM:SS)");
            }
            if (tilEndTime != null) {
                tilEndTime.setHint(isFlex ? "Available Until (YYYY-MM-DD HH:MM:SS)" : "Calculated End Date / Time");
            }
            if (isFlex) {
                if (!isLocked) {
                    etEndTime.setEnabled(true);
                    etEndTime.setFocusable(false);
                    etEndTime.setClickable(true);
                }
            } else {
                etEndTime.setEnabled(false);
                calculateFixedEndTime(etStartTime, etEndTime, etDuration);
            }
        };

        if (isLocked) {
            tvNotice.setText("Schedule is locked. Assessment is in " + this.currentTest.getStatus() + " mode (Schedule can only be configured in DRAFT).");
            tvNotice.setTextColor(getResources().getColor(R.color.status_danger));
            if (rgMode != null) {
                if (rbFixed != null) rbFixed.setEnabled(false);
                if (rbFlexible != null) rbFlexible.setEnabled(false);
            }
            if (rgResultMode != null) {
                if (rbManual != null) rbManual.setEnabled(false);
                if (rbInstant != null) rbInstant.setEnabled(false);
            }
            etStartTime.setEnabled(false);
            etEndTime.setEnabled(false);
            etDuration.setEnabled(false);
            etNeg.setEnabled(false);
            btnSave.setEnabled(false);
            btnSave.setVisibility(View.GONE);
            updateModeDisplay.run();
            return;
        }

        tvNotice.setText("You can adjust schedule parameters while in DRAFT mode.");
        tvNotice.setTextColor(getResources().getColor(R.color.status_success));
        etStartTime.setEnabled(true);
        etDuration.setEnabled(true);
        etNeg.setEnabled(true);
        btnSave.setEnabled(true);
        btnSave.setVisibility(View.VISIBLE);

        if (rgMode != null) {
            rgMode.setOnCheckedChangeListener((group, checkedId) -> {
                if (checkedId == R.id.rbSchedFlexible) {
                    activeScheduleMode[0] = "FLEXIBLE";
                } else {
                    activeScheduleMode[0] = "FIXED";
                }
                updateModeDisplay.run();
            });
        }
        updateModeDisplay.run();

        etStartTime.setFocusable(false);
        etStartTime.setClickable(true);
        etStartTime.setOnClickListener(view -> {
            showScheduleDatePicker(etStartTime, etEndTime, etDuration, "FIXED".equalsIgnoreCase(activeScheduleMode[0]));
        });

        etEndTime.setOnClickListener(view -> {
            if ("FLEXIBLE".equalsIgnoreCase(activeScheduleMode[0])) {
                showScheduleDatePicker(etEndTime, null, null, false);
            }
        });

        etDuration.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if ("FIXED".equalsIgnoreCase(activeScheduleMode[0])) {
                    calculateFixedEndTime(etStartTime, etEndTime, etDuration);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSave.setOnClickListener(view -> {
            String newStart = etStartTime.getText().toString().trim();
            String newEnd = etEndTime.getText().toString().trim();
            String durStr = etDuration.getText().toString().trim();
            String negStr = etNeg.getText().toString().trim();

            if (newStart.isEmpty()) {
                Toast.makeText(TestDetailsActivity.this, "Start time / Available from is required", Toast.LENGTH_SHORT).show();
                return;
            }
            if ("FLEXIBLE".equalsIgnoreCase(activeScheduleMode[0]) && newEnd.isEmpty()) {
                Toast.makeText(TestDetailsActivity.this, "Available Until end time is required for flexible mode", Toast.LENGTH_SHORT).show();
                return;
            }

            int dur = 0;
            try {
                dur = Integer.parseInt(durStr);
            } catch (NumberFormatException e) {
                Toast.makeText(TestDetailsActivity.this, "Enter valid duration", Toast.LENGTH_SHORT).show();
                return;
            }
            if (dur <= 0) {
                Toast.makeText(TestDetailsActivity.this, "Duration must be greater than 0", Toast.LENGTH_SHORT).show();
                return;
            }

            double neg = 0.0d;
            try {
                neg = Double.parseDouble(negStr);
            } catch (NumberFormatException ignored) {}

            final String scheduleModeToSave = activeScheduleMode[0];
            final String resultModeToSave = activeResultMode[0];
            pb.setVisibility(View.VISIBLE);
            btnSave.setEnabled(false);

            adminRepository.updateTest(
                    testId,
                    currentTest.getTitle(),
                    currentTest.getDescription(),
                    currentTest.getSubject(),
                    scheduleModeToSave,
                    newStart,
                    newEnd.isEmpty() ? null : newEnd,
                    dur,
                    neg,
                    resultModeToSave,
                    new AdminRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (isFinishing()) return;
                            pb.setVisibility(View.GONE);
                            btnSave.setEnabled(true);
                            Toast.makeText(TestDetailsActivity.this, "Schedule updated successfully!", Toast.LENGTH_SHORT).show();
                            loadTestInfo();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (isFinishing()) return;
                            pb.setVisibility(View.GONE);
                            btnSave.setEnabled(true);
                            Toast.makeText(TestDetailsActivity.this, "Update failed: " + message, Toast.LENGTH_LONG).show();
                        }
                    }
            );
        });
    }

    private void calculateFixedEndTime(EditText etStart, EditText etEnd, EditText etDur) {
        try {
            String durStr = etDur.getText() != null ? etDur.getText().toString().trim() : "";
            String startStr = etStart.getText() != null ? etStart.getText().toString().trim() : "";
            if (durStr.isEmpty() || startStr.isEmpty()) return;
            int dur = Integer.parseInt(durStr);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            sdf.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
            Date startD = sdf.parse(startStr);
            if (startD != null && dur > 0) {
                Date endD = new Date(startD.getTime() + (dur * 60L * 1000L));
                etEnd.setText(sdf.format(endD));
            }
        } catch (Exception ignored) {}
    }

    private void showScheduleDatePicker(final EditText targetEt, final EditText endEt, final EditText durEt, final boolean recalculateEnd) {
        final TimeZone kolkataZone = TimeZone.getTimeZone("Asia/Kolkata");
        final Calendar cal = Calendar.getInstance(kolkataZone);
        final SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        sdf.setTimeZone(kolkataZone);
        String currentVal = targetEt.getText().toString().trim();
        if (!currentVal.isEmpty()) {
            try {
                Date d = sdf.parse(currentVal);
                if (d != null) {
                    cal.setTime(d);
                }
            } catch (Exception ignored) {}
        }
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH);
        int day = cal.get(Calendar.DAY_OF_MONTH);
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (datePicker, pickedYear, pickedMonth, pickedDay) -> {
            cal.set(Calendar.YEAR, pickedYear);
            cal.set(Calendar.MONTH, pickedMonth);
            cal.set(Calendar.DAY_OF_MONTH, pickedDay);
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            int minute = cal.get(Calendar.MINUTE);
            TimePickerDialog timePickerDialog = new TimePickerDialog(this, (timePicker, pickedHour, pickedMinute) -> {
                cal.set(Calendar.HOUR_OF_DAY, pickedHour);
                cal.set(Calendar.MINUTE, pickedMinute);
                cal.set(Calendar.SECOND, 0);
                String formatted = sdf.format(cal.getTime());
                targetEt.setText(formatted);
                if (recalculateEnd && endEt != null && durEt != null) {
                    calculateFixedEndTime(targetEt, endEt, durEt);
                }
            }, hour, minute, false);
            timePickerDialog.setTitle("Select Time (Asia/Kolkata)");
            timePickerDialog.show();
        }, year, month, day);
        datePickerDialog.setTitle("Select Date");
        datePickerDialog.show();
    }

    private void renderSubmissionsTab() {
        if (this.submissionsView == null) {
            this.submissionsView = LayoutInflater.from(this).inflate(R.layout.layout_test_details_submissions, (ViewGroup) this.binding.tabContentContainer, false);
            this.pbSubmissions = (ProgressBar) this.submissionsView.findViewById(R.id.pbSubmissionsLoading);
            this.errorViewSubmissions = this.submissionsView.findViewById(R.id.errorViewSubmissions);
            this.contentLayoutSubmissions = this.submissionsView.findViewById(R.id.contentLayoutSubmissions);
            this.tvEmptySubmissions = (TextView) this.submissionsView.findViewById(R.id.tvEmptySubmissions);
            this.tvSubmissionsCount = (TextView) this.submissionsView.findViewById(R.id.tvSubmissionsCount);
            this.tvSubmissionsResultBadge = (TextView) this.submissionsView.findViewById(R.id.tvResultPublicationBadge);
            this.tvSubmissionsResultNotice = (TextView) this.submissionsView.findViewById(R.id.tvResultPublicationNotice);
            this.btnSubmissionsTogglePublish = (MaterialButton) this.submissionsView.findViewById(R.id.btnToggleResultPublication);
            this.pbSubmissionsPublish = (ProgressBar) this.submissionsView.findViewById(R.id.pbPublishProgress);
            this.etSearchSubmissions = (TextInputEditText) this.submissionsView.findViewById(R.id.etSearchSubmissions);
            this.chipGroupSubmissions = (ChipGroup) this.submissionsView.findViewById(R.id.chipGroupSubmissionsFilter);
            RecyclerView rvSubmissions = (RecyclerView) this.submissionsView.findViewById(R.id.rvSubmissions);
            rvSubmissions.setLayoutManager(new LinearLayoutManager(this));
            this.submissionAdapter = new AdminSubmissionAdapter(new AdminSubmissionAdapter.OnAttemptClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda11
                @Override // com.quizora.app.adapters.AdminSubmissionAdapter.OnAttemptClickListener
                public final void onAttemptClick(AdminAttemptModel adminAttemptModel) {
                    TestDetailsActivity.this.m7474x3db18589(adminAttemptModel);
                }
            });
            rvSubmissions.setAdapter(this.submissionAdapter);
            this.submissionsView.findViewById(R.id.btnRetrySubmissions).setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda22
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TestDetailsActivity.this.m7475x813ca34a(view);
                }
            });
            this.etSearchSubmissions.addTextChangedListener(new TextWatcher() { // from class: com.quizora.app.activities.TestDetailsActivity.17
                @Override // android.text.TextWatcher
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override // android.text.TextWatcher
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (TestDetailsActivity.this.submissionAdapter != null) {
                        TestDetailsActivity.this.submissionAdapter.filter(TestDetailsActivity.this.selectedStatusFilter, s.toString());
                        TestDetailsActivity.this.updateSubmissionsCount();
                    }
                }

                @Override // android.text.TextWatcher
                public void afterTextChanged(Editable s) {
                }
            });
            this.chipGroupSubmissions.setOnCheckedChangeListener(new ChipGroup.OnCheckedChangeListener() { // from class: com.quizora.app.activities.TestDetailsActivity$$ExternalSyntheticLambda23
                @Override // com.google.android.material.chip.ChipGroup.OnCheckedChangeListener
                public final void onCheckedChanged(ChipGroup chipGroup, int i) {
                    TestDetailsActivity.this.m7476xc4c7c10b(chipGroup, i);
                }
            });
        }
        if (this.currentTab == 5 && this.chipGroupSubmissions != null) {
            this.chipGroupSubmissions.check(R.id.chipFilterSubmitted);
            this.selectedStatusFilter = "SUBMITTED";
        }
        this.binding.tabContentContainer.addView(this.submissionsView);
        updateSubmissionsPublicationCard();
        loadSubmissions();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7474x3db18589(AdminAttemptModel attempt) {
        if (attempt.isReviewable()) {
            Intent intent = new Intent(this, (Class<?>) AdminResultReviewActivity.class);
            intent.putExtra("extra_attempt_id", attempt.getAttemptId());
            intent.putExtra("attempt_id", attempt.getAttemptId());
            intent.putExtra("test_title", this.currentTest != null ? this.currentTest.getTitle() : "");
            intent.putExtra("student_name", attempt.getFullName());
            intent.putExtra("class_name", attempt.getClassName());
            startActivity(intent);
            return;
        }
        Toast.makeText(this, "Attempt is currently in progress. Results can be reviewed after submission.", 0).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7475x813ca34a(View v) {
        loadSubmissions();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7476xc4c7c10b(ChipGroup group, int checkedId) {
        if (checkedId == R.id.chipFilterSubmitted) {
            this.selectedStatusFilter = "SUBMITTED";
        } else if (checkedId == R.id.chipFilterNotAttempted) {
            this.selectedStatusFilter = "NOT_ATTEMPTED";
        } else if (checkedId == R.id.chipFilterInProgress) {
            this.selectedStatusFilter = "IN_PROGRESS";
        } else if (checkedId == R.id.chipFilterTimedOut) {
            this.selectedStatusFilter = "TIMED_OUT";
        } else {
            this.selectedStatusFilter = "ALL";
        }
        if (this.submissionAdapter != null) {
            String query = this.etSearchSubmissions.getText() != null ? this.etSearchSubmissions.getText().toString() : "";
            this.submissionAdapter.filter(this.selectedStatusFilter, query);
            updateSubmissionsCount();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSubmissionsPublicationCard() {
        updateResultPublicationUI(this.tvSubmissionsResultBadge, this.tvSubmissionsResultNotice, this.btnSubmissionsTogglePublish);
    }

    private void updateResultPublicationUI(TextView tvBadge, TextView tvNotice, MaterialButton btnToggle) {
        if (tvBadge == null) {
            return;
        }
        String status = (this.currentTest == null || this.currentTest.getStatus() == null) ? "DRAFT" : this.currentTest.getStatus().toUpperCase(Locale.ROOT);
        int attemptCount = this.currentTest != null ? this.currentTest.getAttemptCount() : 0;
        String resultMode = (this.currentTest == null || this.currentTest.getResultMode() == null) ? "MANUAL" : this.currentTest.getResultMode().toUpperCase(Locale.ROOT);
        boolean isPublished = this.currentTest != null && this.currentTest.isResultPublished();

        if ("DRAFT".equals(status)) {
            tvBadge.setText("NOT PUBLISHED");
            tvBadge.setBackgroundResource(R.drawable.bg_badge_warning);
            tvBadge.setTextColor(getResources().getColor(R.color.text_secondary));
            if (tvNotice != null) {
                tvNotice.setText("Assessment is in DRAFT mode. Results cannot be published until the assessment is completed.");
            }
            if (btnToggle != null) {
                btnToggle.setVisibility(View.GONE);
            }
            return;
        }

        if ("INSTANT".equals(resultMode)) {
            tvBadge.setText("PUBLISHED");
            tvBadge.setBackgroundResource(R.drawable.bg_badge_success);
            tvBadge.setTextColor(getResources().getColor(R.color.status_success));
            if (tvNotice != null) {
                tvNotice.setText("Instant Result Mode: Evaluated scores are automatically accessible to students upon submission.");
            }
            if (btnToggle != null) {
                btnToggle.setVisibility(View.GONE);
            }
            return;
        }

        if (isPublished) {
            tvBadge.setText("PUBLISHED");
            tvBadge.setBackgroundResource(R.drawable.bg_badge_success);
            tvBadge.setTextColor(getResources().getColor(R.color.status_success));
            if (tvNotice != null) {
                tvNotice.setText("Official results and scores are published and visible to students.");
            }
            if (btnToggle != null) {
                btnToggle.setVisibility(View.GONE); // Strictly NO unpublish button!
            }
            return;
        }

        // When results are NOT published:
        tvBadge.setText("NOT PUBLISHED");
        tvBadge.setBackgroundResource(R.drawable.bg_badge_warning);
        tvBadge.setTextColor(getResources().getColor(R.color.status_warning));
        if (tvNotice != null) {
            tvNotice.setText(attemptCount > 0 
                ? (attemptCount + " submission(s) recorded. Scores remain hidden until published.") 
                : "Student results are currently hidden. Tap Publish Results to release scores.");
        }
        if (btnToggle != null) {
            btnToggle.setVisibility(View.VISIBLE);
            btnToggle.setEnabled(true);
            btnToggle.setText("PUBLISH RESULTS");
            btnToggle.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    TestDetailsActivity.this.confirmPublishResults();
                }
            });
        }
    }

    private void loadSubmissions() {
        if (this.pbSubmissions != null) {
            this.pbSubmissions.setVisibility(0);
        }
        if (this.errorViewSubmissions != null) {
            this.errorViewSubmissions.setVisibility(8);
        }
        if (this.contentLayoutSubmissions != null) {
            this.contentLayoutSubmissions.setVisibility(8);
        }
        this.adminRepository.getTestAttempts(this.testId, new AdminRepository.ApiCallback<AdminTestAttemptsResponse>() { // from class: com.quizora.app.activities.TestDetailsActivity.18
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(AdminTestAttemptsResponse data, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissions != null) {
                    TestDetailsActivity.this.pbSubmissions.setVisibility(8);
                }
                if (TestDetailsActivity.this.errorViewSubmissions != null) {
                    TestDetailsActivity.this.errorViewSubmissions.setVisibility(8);
                }
                if (TestDetailsActivity.this.contentLayoutSubmissions != null) {
                    TestDetailsActivity.this.contentLayoutSubmissions.setVisibility(0);
                }
                List<AdminAttemptModel> attempts = data != null ? data.getAttempts() : new ArrayList<>();
                if (TestDetailsActivity.this.currentTest != null) {
                    if (data != null && data.getTest() != null) {
                        TestDetailsActivity.this.currentTest.setResultPublished(data.getTest().isResultPublished());
                        if (data.getTest().getResultMode() != null) {
                            TestDetailsActivity.this.currentTest.setResultMode(data.getTest().getResultMode());
                        }
                    }
                    TestDetailsActivity.this.currentTest.setAttemptCount(attempts.size());
                }
                TestDetailsActivity.this.updateSubmissionsPublicationCard();
                if (TestDetailsActivity.this.submissionAdapter != null) {
                    TestDetailsActivity.this.submissionAdapter.setAttempts(attempts);
                    String query = (TestDetailsActivity.this.etSearchSubmissions == null || TestDetailsActivity.this.etSearchSubmissions.getText() == null) ? "" : TestDetailsActivity.this.etSearchSubmissions.getText().toString();
                    TestDetailsActivity.this.submissionAdapter.filter(TestDetailsActivity.this.selectedStatusFilter, query);
                }
                TestDetailsActivity.this.updateSubmissionsCount();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (TestDetailsActivity.this.isFinishing()) {
                    return;
                }
                if (TestDetailsActivity.this.pbSubmissions != null) {
                    TestDetailsActivity.this.pbSubmissions.setVisibility(8);
                }
                if (TestDetailsActivity.this.contentLayoutSubmissions != null) {
                    TestDetailsActivity.this.contentLayoutSubmissions.setVisibility(8);
                }
                if (TestDetailsActivity.this.errorViewSubmissions != null) {
                    TestDetailsActivity.this.errorViewSubmissions.setVisibility(0);
                    TextView tvErr = (TextView) TestDetailsActivity.this.errorViewSubmissions.findViewById(R.id.tvSubmissionsErrorMessage);
                    if (tvErr != null) {
                        tvErr.setText(message != null ? message : "Failed to load test submissions.");
                    }
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSubmissionsCount() {
        if (this.submissionAdapter == null || this.tvSubmissionsCount == null || this.tvEmptySubmissions == null) {
            return;
        }
        int count = this.submissionAdapter.getFilteredCount();
        int total = this.submissionAdapter.getTotalCount();
        this.tvSubmissionsCount.setText("Results (" + count + (total != count ? " of " + total : "") + ")");
        TextView textView = this.tvEmptySubmissions;
        if (count == 0) {
            textView.setVisibility(0);
            TextView textView2 = this.tvEmptySubmissions;
            if (total == 0) {
                textView2.setText("No student submissions recorded for this assessment.");
                return;
            } else {
                textView2.setText("No submissions match the current filter or search.");
                return;
            }
        }
        textView.setVisibility(8);
    }
}
