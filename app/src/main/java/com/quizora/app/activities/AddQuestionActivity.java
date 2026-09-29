package com.quizora.app.activities;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAddQuestionBinding;
import com.quizora.app.models.AdminQuestionModel;
import com.quizora.app.repository.AdminRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* loaded from: classes14.dex */
public class AddQuestionActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityAddQuestionBinding binding;
    private int testId;
    private String questionType = "SINGLE_MCQ";
    private boolean isEditMode = false;
    private int editQuestionId = 0;
    private AdminQuestionModel editQuestionModel = null;
    private final List<OptionRow> optionRows = new ArrayList();

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes14.dex */
    public static class OptionRow {
        CheckBox cbCorrect;
        EditText etText;
        RadioButton rbCorrect;
        View root;

        private OptionRow() {
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAddQuestionBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.testId = getIntent().getIntExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, 0);
        if (this.testId <= 0) {
            Toast.makeText(this, "Invalid Test ID", 0).show();
            finish();
            return;
        }
        this.adminRepository = new AdminRepository(this);
        this.binding.btnBackAddQuestion.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AddQuestionActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AddQuestionActivity.this.m7301x1cda0b3f(view);
            }
        });
        String questionJson = getIntent().getStringExtra("question_json");
        if (questionJson != null && !questionJson.trim().isEmpty()) {
            try {
                this.editQuestionModel = (AdminQuestionModel) new Gson().fromJson(questionJson, AdminQuestionModel.class);
                if (this.editQuestionModel != null && this.editQuestionModel.getQuestionId() > 0) {
                    this.isEditMode = true;
                    this.editQuestionId = this.editQuestionModel.getQuestionId();
                    this.questionType = this.editQuestionModel.getQuestionType() != null ? this.editQuestionModel.getQuestionType() : "SINGLE_MCQ";
                }
            } catch (Exception e) {
                this.isEditMode = false;
            }
        }
        setupQuestionTypeSelector();
        boolean z = this.isEditMode;
        ActivityAddQuestionBinding activityAddQuestionBinding = this.binding;
        if (z) {
            activityAddQuestionBinding.tvAddQuestionHeader.setText("Edit Question");
            this.binding.btnSubmitAddQuestion.setText("Update Question");
            prefillQuestionData();
        } else {
            activityAddQuestionBinding.tvAddQuestionHeader.setText("Add Question to Test");
            this.binding.btnSubmitAddQuestion.setText("Save Question");
        }
        buildOptionRows();
        this.binding.btnSubmitAddQuestion.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AddQuestionActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AddQuestionActivity.this.m7302x60652900(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7301x1cda0b3f(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7302x60652900(View v) {
        attemptSaveQuestion();
    }

    private void prefillQuestionData() {
        if (this.editQuestionModel == null) {
            return;
        }
        this.binding.etQuestionText.setText(this.editQuestionModel.getQuestionText());
        this.binding.etQuestionMarks.setText(String.valueOf(this.editQuestionModel.getMarks()));
        this.binding.etQuestionTopic.setText(this.editQuestionModel.getTopic());
        this.binding.etQuestionExplanation.setText(this.editQuestionModel.getExplanation());
        if ("MULTI_MCQ".equalsIgnoreCase(this.questionType)) {
            this.binding.rbMultiMcq.setChecked(true);
            return;
        }
        boolean equalsIgnoreCase = "TRUE_FALSE".equalsIgnoreCase(this.questionType);
        ActivityAddQuestionBinding activityAddQuestionBinding = this.binding;
        if (equalsIgnoreCase) {
            activityAddQuestionBinding.rbTrueFalse.setChecked(true);
        } else {
            activityAddQuestionBinding.rbSingleMcq.setChecked(true);
        }
    }

    private void setupQuestionTypeSelector() {
        this.binding.rgQuestionType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.quizora.app.activities.AddQuestionActivity$$ExternalSyntheticLambda0
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(RadioGroup radioGroup, int i) {
                AddQuestionActivity.this.m7303xc89d3d08(radioGroup, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7303xc89d3d08(RadioGroup group, int checkedId) {
        if (checkedId == this.binding.rbSingleMcq.getId()) {
            this.questionType = "SINGLE_MCQ";
        } else if (checkedId == this.binding.rbMultiMcq.getId()) {
            this.questionType = "MULTI_MCQ";
        } else if (checkedId == this.binding.rbTrueFalse.getId()) {
            this.questionType = "TRUE_FALSE";
        }
        buildOptionRows();
    }

    private void buildOptionRows() {
        this.binding.layoutDynamicOptions.removeAllViews();
        this.optionRows.clear();
        List<AdminQuestionModel.OptionItem> existingOptions = null;
        if (this.isEditMode && this.editQuestionModel != null && this.editQuestionModel.getOptions() != null) {
            existingOptions = this.editQuestionModel.getOptions();
        }
        int numOptions = "TRUE_FALSE".equals(this.questionType) ? 2 : 4;
        if (existingOptions != null && existingOptions.size() > numOptions) {
            numOptions = existingOptions.size();
        }
        int i = 0;
        while (i < numOptions) {
            View rowView = LayoutInflater.from(this).inflate(R.layout.item_add_question_option, (ViewGroup) this.binding.layoutDynamicOptions, false);
            TextView tvLabel = (TextView) rowView.findViewById(R.id.tvOptionLabel);
            EditText etText = (EditText) rowView.findViewById(R.id.etOptionText);
            final RadioButton rb = (RadioButton) rowView.findViewById(R.id.rbOptionCorrect);
            CheckBox cb = (CheckBox) rowView.findViewById(R.id.cbOptionCorrect);
            char labelChar = (char) (i + 65);
            tvLabel.setText("(" + labelChar + ")");
            AdminQuestionModel.OptionItem existingOpt = (existingOptions == null || i >= existingOptions.size()) ? null : existingOptions.get(i);
            if ("TRUE_FALSE".equals(this.questionType)) {
                etText.setText(i == 0 ? "True" : "False");
                etText.setEnabled(false);
            } else {
                etText.setEnabled(true);
                etText.setHint("Option " + labelChar + " text");
                if (existingOpt != null && existingOpt.getOptionText() != null) {
                    etText.setText(existingOpt.getOptionText());
                }
            }
            boolean isOptCorrect = false;
            if (existingOpt != null) {
                isOptCorrect = existingOpt.isCorrect();
            } else if (i == 0) {
                isOptCorrect = true;
            }
            if ("MULTI_MCQ".equals(this.questionType)) {
                rb.setVisibility(8);
                cb.setVisibility(0);
                cb.setChecked(isOptCorrect);
            } else {
                cb.setVisibility(8);
                rb.setVisibility(0);
                rb.setChecked(isOptCorrect);
                rb.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AddQuestionActivity$$ExternalSyntheticLambda1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        AddQuestionActivity.this.m7300x8fc3a529(rb, view);
                    }
                });
            }
            OptionRow row = new OptionRow();
            row.root = rowView;
            row.etText = etText;
            row.rbCorrect = rb;
            row.cbCorrect = cb;
            this.optionRows.add(row);
            this.binding.layoutDynamicOptions.addView(rowView);
            i++;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7300x8fc3a529(RadioButton rb, View v) {
        for (OptionRow r : this.optionRows) {
            r.rbCorrect.setChecked(r.rbCorrect == rb);
        }
    }

    private void attemptSaveQuestion() {
        String trim = this.binding.etQuestionText.getText().toString().trim();
        String trim2 = this.binding.etQuestionMarks.getText().toString().trim();
        String trim3 = this.binding.etQuestionTopic.getText().toString().trim();
        String trim4 = this.binding.etQuestionExplanation.getText().toString().trim();
        boolean isEmpty = trim.isEmpty();
        ActivityAddQuestionBinding activityAddQuestionBinding = this.binding;
        if (isEmpty) {
            activityAddQuestionBinding.tilQuestionText.setError("Question text is required");
            return;
        }
        activityAddQuestionBinding.tilQuestionText.setError(null);
        try {
            double parseDouble = Double.parseDouble(trim2);
            if (parseDouble <= 0.0d) {
                try {
                    this.binding.tilQuestionMarks.setError("Marks must be greater than 0");
                    return;
                } catch (NumberFormatException e) {
                    this.binding.tilQuestionMarks.setError("Enter valid marks");
                    return;
                }
            }
            ArrayList<HashMap<String, Object>> arrayList = new ArrayList<>();
            int i = 0;
            for (int i2 = 0; i2 < this.optionRows.size(); i2++) {
                OptionRow optionRow = this.optionRows.get(i2);
                String trim5 = optionRow.etText.getText().toString().trim();
                if (trim5.isEmpty()) {
                    optionRow.etText.setError("Option text cannot be empty");
                    return;
                }
                boolean isCorrect;
                if ("MULTI_MCQ".equals(this.questionType)) {
                    isCorrect = optionRow.cbCorrect.isChecked();
                } else {
                    isCorrect = optionRow.rbCorrect.isChecked();
                }
                if (isCorrect) {
                    i++;
                }
                HashMap<String, Object> hashMap = new HashMap<>();
                hashMap.put("option_text", trim5);
                hashMap.put("option_order", Integer.valueOf(i2 + 1));
                hashMap.put("is_correct", Integer.valueOf(isCorrect ? 1 : 0));
                arrayList.add(hashMap);
            }
            if ("SINGLE_MCQ".equals(this.questionType) && i != 1) {
                Toast.makeText(this, "SINGLE_MCQ must have exactly 1 correct answer", 0).show();
                return;
            }
            if ("MULTI_MCQ".equals(this.questionType) && i < 1) {
                Toast.makeText(this, "MULTI_MCQ must have at least 1 correct answer", 0).show();
                return;
            }
            if ("TRUE_FALSE".equals(this.questionType) && i != 1) {
                Toast.makeText(this, "TRUE_FALSE must have exactly 1 correct answer", 0).show();
                return;
            }
            setLoading(true);
            boolean z = this.isEditMode;
            AdminRepository adminRepository = this.adminRepository;
            if (z) {
                adminRepository.updateQuestion(this.testId, this.editQuestionId, trim, parseDouble, trim3.isEmpty() ? null : trim3, "MEDIUM", trim4.isEmpty() ? null : trim4, arrayList, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AddQuestionActivity.1
                    @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                    public void onSuccess(Map<String, Object> data, String message) {
                        if (AddQuestionActivity.this.isFinishing()) {
                            return;
                        }
                        AddQuestionActivity.this.setLoading(false);
                        Toast.makeText(AddQuestionActivity.this, message != null ? message : "Question updated successfully.", 0).show();
                        AddQuestionActivity.this.finish();
                    }

                    @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                    public void onError(String errorCode, String message) {
                        if (AddQuestionActivity.this.isFinishing()) {
                            return;
                        }
                        AddQuestionActivity.this.setLoading(false);
                        Toast.makeText(AddQuestionActivity.this, "Error: " + message, 1).show();
                    }
                });
            } else {
                adminRepository.addQuestion(this.testId, this.questionType, trim, parseDouble, trim3.isEmpty() ? null : trim3, "MEDIUM", trim4.isEmpty() ? null : trim4, arrayList, new AdminRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AddQuestionActivity.2
                    @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                    public void onSuccess(Map<String, Object> data, String message) {
                        if (AddQuestionActivity.this.isFinishing()) {
                            return;
                        }
                        AddQuestionActivity.this.setLoading(false);
                        Toast.makeText(AddQuestionActivity.this, message != null ? message : "Question added successfully.", 0).show();
                        AddQuestionActivity.this.finish();
                    }

                    @Override // com.quizora.app.repository.AdminRepository.ApiCallback
                    public void onError(String errorCode, String message) {
                        if (AddQuestionActivity.this.isFinishing()) {
                            return;
                        }
                        AddQuestionActivity.this.setLoading(false);
                        Toast.makeText(AddQuestionActivity.this, "Error: " + message, 1).show();
                    }
                });
            }
        } catch (NumberFormatException e2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLoading(boolean loading) {
        this.binding.pbAddQuestionLoading.setVisibility(loading ? 0 : 8);
        this.binding.btnSubmitAddQuestion.setEnabled(!loading);
    }
}
