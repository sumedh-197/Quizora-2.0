package com.quizora.app.activities;

import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.card.MaterialCardView;
import com.google.gson.Gson;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminTestPreviewBinding;
import com.quizora.app.models.AdminQuestionModel;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.repository.AdminRepository;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/* loaded from: classes14.dex */
public class AdminTestPreviewActivity extends AppCompatActivity {
    public static final String EXTRA_TEST_ID = "test_id";
    public static final String EXTRA_TEST_JSON = "test_json";
    private AdminRepository adminRepository;
    private ActivityAdminTestPreviewBinding binding;
    private int testId;
    private AdminTestModel testModel;
    private final SimpleDateFormat apiSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    private final SimpleDateFormat displaySdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
    private final TimeZone kolkataZone = TimeZone.getTimeZone("Asia/Kolkata");

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminTestPreviewBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(this.binding.getRoot(), new OnApplyWindowInsetsListener() { // from class: com.quizora.app.activities.AdminTestPreviewActivity$$ExternalSyntheticLambda1
            @Override // androidx.core.view.OnApplyWindowInsetsListener
            public final WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat windowInsetsCompat) {
                return AdminTestPreviewActivity.lambda$onCreate$0(view, windowInsetsCompat);
            }
        });
        this.adminRepository = new AdminRepository(this);
        this.apiSdf.setTimeZone(this.kolkataZone);
        this.displaySdf.setTimeZone(this.kolkataZone);
        this.testId = getIntent().getIntExtra(EXTRA_TEST_ID, 0);
        String testJson = getIntent().getStringExtra(EXTRA_TEST_JSON);
        if (testJson != null && !testJson.isEmpty()) {
            try {
                this.testModel = (AdminTestModel) new Gson().fromJson(testJson, AdminTestModel.class);
            } catch (Exception e) {
            }
        }
        this.binding.btnBackPreview.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminTestPreviewActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminTestPreviewActivity.this.m7370xf824254c(view);
            }
        });
        if (this.testModel != null) {
            populateTestHeader();
        }
        loadData();
        this.binding.btnPublishFromPreview.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminTestPreviewActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminTestPreviewActivity.this.m7371xf95a782b(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ WindowInsetsCompat lambda$onCreate$0(View v, WindowInsetsCompat insets) {
        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
        v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
        return insets;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7370xf824254c(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7371xf95a782b(View v) {
        attemptPublish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void populateTestHeader() {
        if (this.testModel == null) {
            return;
        }
        this.binding.tvPreviewTitle.setText(this.testModel.getTitle());
        this.binding.tvPreviewSubject.setText(this.testModel.getSubject());
        String desc = this.testModel.getDescription();
        if (desc != null && !desc.trim().isEmpty()) {
            this.binding.tvPreviewDescription.setText(desc);
            this.binding.tvPreviewDescription.setVisibility(0);
        } else {
            this.binding.tvPreviewDescription.setVisibility(8);
        }
        String status = this.testModel.getStatus() != null ? this.testModel.getStatus().toUpperCase() : "DRAFT";
        this.binding.tvPreviewBadge.setText(status + " PREVIEW");
        this.binding.tvPreviewScheduleMode.setText(this.testModel.getScheduleMode());
        this.binding.tvPreviewDuration.setText(this.testModel.getDurationMinutes() + " mins");
        this.binding.tvPreviewTotalMarks.setText(String.valueOf(this.testModel.getTotalMarks()));
        this.binding.tvPreviewStartTime.setText(formatDate(this.testModel.getStartTime()));
        this.binding.tvPreviewEndTime.setText(formatDate(this.testModel.getEndTime()));
        this.binding.tvPreviewAssignedMeta.setText("Assigned Students: " + this.testModel.getAssignedStudentCount());
        this.binding.tvPreviewResultModeMeta.setText("Result Mode: " + this.testModel.getResultMode());
        boolean isDraft = "DRAFT".equals(status);
        ActivityAdminTestPreviewBinding activityAdminTestPreviewBinding = this.binding;
        if (isDraft) {
            activityAdminTestPreviewBinding.bottomActionBarPreview.setVisibility(0);
        } else {
            activityAdminTestPreviewBinding.bottomActionBarPreview.setVisibility(8);
        }
    }

    private String formatDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return "—";
        }
        try {
            Date d = this.apiSdf.parse(dateStr);
            if (d != null) {
                return this.displaySdf.format(d);
            }
        } catch (ParseException e) {
        }
        return dateStr;
    }

    private void loadData() {
        this.binding.pbPreviewLoading.setVisibility(0);
        if (this.testModel == null && this.testId > 0) {
            this.adminRepository.getTests(new AdminRepository.ApiCallback<List<AdminTestModel>>() { // from class: com.quizora.app.activities.AdminTestPreviewActivity.1
                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onSuccess(List<AdminTestModel> data, String message) {
                    if (AdminTestPreviewActivity.this.isFinishing()) {
                        return;
                    }
                    if (data != null) {
                        Iterator<AdminTestModel> it = data.iterator();
                        while (true) {
                            if (!it.hasNext()) {
                                break;
                            }
                            AdminTestModel t = it.next();
                            if (t.getId() == AdminTestPreviewActivity.this.testId) {
                                AdminTestPreviewActivity.this.testModel = t;
                                AdminTestPreviewActivity.this.populateTestHeader();
                                break;
                            }
                        }
                    }
                    AdminTestPreviewActivity.this.loadQuestions();
                }

                @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                public void onError(String errorCode, String message) {
                    if (AdminTestPreviewActivity.this.isFinishing()) {
                        return;
                    }
                    AdminTestPreviewActivity.this.loadQuestions();
                }
            });
        } else {
            loadQuestions();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadQuestions() {
        this.adminRepository.getTestQuestions(this.testId, new AdminRepository.ApiCallback<List<AdminQuestionModel>>() { // from class: com.quizora.app.activities.AdminTestPreviewActivity.2
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(List<AdminQuestionModel> questions, String message) {
                if (AdminTestPreviewActivity.this.isFinishing()) {
                    return;
                }
                AdminTestPreviewActivity.this.binding.pbPreviewLoading.setVisibility(8);
                AdminTestPreviewActivity.this.renderQuestions(questions);
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (AdminTestPreviewActivity.this.isFinishing()) {
                    return;
                }
                AdminTestPreviewActivity.this.binding.pbPreviewLoading.setVisibility(8);
                Toast.makeText(AdminTestPreviewActivity.this, "Error loading questions: " + message, 0).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderQuestions(List<AdminQuestionModel> questions) {
        Iterator<AdminQuestionModel> it;
        AdminQuestionModel q;
        char c;
        this.binding.llPreviewQuestionsContainer.removeAllViews();
        int i = 0;
        if (questions == null || questions.isEmpty()) {
            this.binding.tvPreviewNoQuestions.setVisibility(0);
            this.binding.tvPreviewQuestionsCount.setText("0 Questions");
            return;
        }
        this.binding.tvPreviewNoQuestions.setVisibility(8);
        this.binding.tvPreviewQuestionsCount.setText(questions.size() + " Questions");
        Gson gson = new Gson();
        int index = 1;
        Iterator<AdminQuestionModel> it2 = questions.iterator();
        while (it2.hasNext()) {
            AdminQuestionModel q2 = it2.next();
            MaterialCardView materialCardView = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dpToPx(12);
            materialCardView.setLayoutParams(cardParams);
            materialCardView.setRadius(dpToPx(10));
            materialCardView.setCardElevation(dpToPx(1));
            materialCardView.setCardBackgroundColor(getResources().getColor(R.color.bg_card));
            materialCardView.setStrokeColor(getResources().getColor(R.color.border_light));
            materialCardView.setStrokeWidth(dpToPx(1));
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            int pad = dpToPx(14);
            linearLayout.setPadding(pad, pad, pad, pad);
            LinearLayout header = new LinearLayout(this);
            header.setOrientation(i);
            header.setGravity(16);
            TextView tvQNum = new TextView(this);
            tvQNum.setText("Q" + index + ".");
            tvQNum.setTextSize(14.0f);
            tvQNum.setTypeface(null, 1);
            tvQNum.setTextColor(getResources().getColor(R.color.brand_primary));
            tvQNum.setPadding(i, i, dpToPx(6), i);
            header.addView(tvQNum);
            TextView tvType = new TextView(this);
            tvType.setText(q2.getQuestionType() != null ? q2.getQuestionType().replace("_", " ") : "MCQ");
            tvType.setTextSize(10.0f);
            tvType.setTypeface(null, 1);
            Gson gson2 = gson;
            tvType.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2));
            tvType.setBackgroundResource(R.drawable.bg_badge_info);
            tvType.setTextColor(getResources().getColor(R.color.brand_primary));
            header.addView(tvType);
            View spacer = new View(this);
            LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(0, 0, 1.0f);
            header.addView(spacer, spacerParams);
            TextView tvMarks = new TextView(this);
            String marksText = "+" + q2.getMarks() + " marks";
            tvMarks.setText(marksText);
            tvMarks.setTextSize(11.0f);
            tvMarks.setTypeface(null, 1);
            tvMarks.setTextColor(getResources().getColor(R.color.text_secondary));
            header.addView(tvMarks);
            linearLayout.addView(header);
            TextView tvText = new TextView(this);
            tvText.setText(q2.getQuestionText());
            tvText.setTextSize(15.0f);
            tvText.setTextColor(getResources().getColor(R.color.text_primary));
            int dpToPx = dpToPx(8);
            int index2 = index;
            int index3 = dpToPx(10);
            tvText.setPadding(0, dpToPx, 0, index3);
            linearLayout.addView(tvText);
            List<AdminQuestionModel.OptionItem> options = q2.getOptions();
            if (options == null || options.isEmpty()) {
                it = it2;
                q = q2;
            } else {
                int i2 = 0;
                while (i2 < options.size()) {
                    AdminQuestionModel.OptionItem opt = options.get(i2);
                    List<AdminQuestionModel.OptionItem> options2 = options;
                    String optText = opt.getOptionText();
                    boolean isCorrect = opt.isCorrect();
                    TextView tvText2 = tvText;
                    char prefix = (char) (i2 + 65);
                    int i3 = i2;
                    MaterialCardView materialCardView2 = new MaterialCardView(this);
                    Iterator<AdminQuestionModel> it3 = it2;
                    AdminQuestionModel q3 = q2;
                    LinearLayout.LayoutParams optParams = new LinearLayout.LayoutParams(-1, -2);
                    optParams.bottomMargin = dpToPx(6);
                    materialCardView2.setLayoutParams(optParams);
                    materialCardView2.setRadius(dpToPx(6));
                    materialCardView2.setCardElevation(0.0f);
                    LinearLayout optLayout = new LinearLayout(this);
                    optLayout.setOrientation(0);
                    optLayout.setGravity(16);
                    LinearLayout.LayoutParams cardParams2 = cardParams;
                    TextView tvQNum2 = tvQNum;
                    TextView tvMarks2 = tvMarks;
                    optLayout.setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8));
                    TextView tvOpt = new TextView(this);
                    tvOpt.setText(prefix + ".  " + optText);
                    tvOpt.setTextSize(13.0f);
                    LinearLayout.LayoutParams tvOptParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    optLayout.addView(tvOpt, tvOptParams);
                    if (isCorrect) {
                        materialCardView2.setStrokeColor(getResources().getColor(R.color.status_success));
                        materialCardView2.setStrokeWidth(dpToPx(1));
                        materialCardView2.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                        tvOpt.setTextColor(getResources().getColor(R.color.status_success));
                        tvOpt.setTypeface(null, 1);
                        TextView tvCheck = new TextView(this);
                        tvCheck.setText("✓ Correct");
                        tvCheck.setTextSize(11.0f);
                        tvCheck.setTypeface(null, 1);
                        tvCheck.setTextColor(getResources().getColor(R.color.status_success));
                        optLayout.addView(tvCheck);
                    } else {
                        materialCardView2.setStrokeColor(getResources().getColor(R.color.border_light));
                        materialCardView2.setStrokeWidth(dpToPx(1));
                        materialCardView2.setCardBackgroundColor(getResources().getColor(R.color.bg_surface));
                        tvOpt.setTextColor(getResources().getColor(R.color.text_primary));
                    }
                    materialCardView2.addView(optLayout);
                    linearLayout.addView(materialCardView2);
                    i2 = i3 + 1;
                    options = options2;
                    tvText = tvText2;
                    it2 = it3;
                    q2 = q3;
                    cardParams = cardParams2;
                    tvQNum = tvQNum2;
                    tvMarks = tvMarks2;
                }
                it = it2;
                q = q2;
            }
            String explanation = q.getExplanation();
            if (explanation != null && !explanation.trim().isEmpty()) {
                LinearLayout expBox = new LinearLayout(this);
                expBox.setOrientation(1);
                expBox.setBackgroundResource(R.drawable.bg_badge_info);
                c = '\b';
                expBox.setPadding(dpToPx(8), dpToPx(6), dpToPx(8), dpToPx(6));
                LinearLayout.LayoutParams expParams = new LinearLayout.LayoutParams(-1, -2);
                expParams.topMargin = dpToPx(6);
                expBox.setLayoutParams(expParams);
                TextView tvExpHeader = new TextView(this);
                tvExpHeader.setText("Explanation:");
                tvExpHeader.setTextSize(11.0f);
                tvExpHeader.setTypeface(null, 1);
                tvExpHeader.setTextColor(getResources().getColor(R.color.brand_primary));
                expBox.addView(tvExpHeader);
                TextView tvExpBody = new TextView(this);
                tvExpBody.setText(explanation);
                tvExpBody.setTextSize(12.0f);
                tvExpBody.setTextColor(getResources().getColor(R.color.text_secondary));
                expBox.addView(tvExpBody);
                linearLayout.addView(expBox);
            } else {
                c = '\b';
            }
            materialCardView.addView(linearLayout);
            this.binding.llPreviewQuestionsContainer.addView(materialCardView);
            index = index2 + 1;
            gson = gson2;
            it2 = it;
            i = 0;
        }
    }

    private void attemptPublish() {
        if (this.testModel != null) {
            if (this.testModel.getQuestionCount() == 0) {
                Toast.makeText(this, "Cannot publish: Assessment has no questions.", 1).show();
                return;
            } else if (this.testModel.getAssignedStudentCount() == 0) {
                Toast.makeText(this, "Cannot publish: No students or classes are assigned.", 1).show();
                return;
            }
        }
        new AlertDialog.Builder(this).setTitle("Confirm Publish").setMessage("Are you sure you want to publish this assessment? Once published, schedule and assignments are locked and students will receive access.").setPositiveButton("Publish Now", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminTestPreviewActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                AdminTestPreviewActivity.this.m7369xb4eab4e3(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7369xb4eab4e3(DialogInterface dialog, int which) {
        this.binding.btnPublishFromPreview.setEnabled(false);
        this.binding.btnPublishFromPreview.setText("Publishing...");
        this.adminRepository.publishTest(this.testId, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminTestPreviewActivity.3
            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                if (AdminTestPreviewActivity.this.isFinishing()) {
                    return;
                }
                Toast.makeText(AdminTestPreviewActivity.this, "Assessment published successfully!", 0).show();
                AdminTestPreviewActivity.this.setResult(-1);
                AdminTestPreviewActivity.this.finish();
            }

            @Override // com.quizora.app.repository.AdminRepository.ApiCallback
            public void onError(String errorCode, String message) {
                if (AdminTestPreviewActivity.this.isFinishing()) {
                    return;
                }
                AdminTestPreviewActivity.this.binding.btnPublishFromPreview.setEnabled(true);
                AdminTestPreviewActivity.this.binding.btnPublishFromPreview.setText("Publish Assessment Now");
                Toast.makeText(AdminTestPreviewActivity.this, "Publish failed: " + message, 1).show();
            }
        });
    }

    private int dpToPx(int dp) {
        return (int) ((dp * getResources().getDisplayMetrics().density) + 0.5f);
    }
}
