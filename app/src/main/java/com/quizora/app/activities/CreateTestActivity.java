package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityCreateTestBinding;
import com.quizora.app.repository.AdminRepository;
import java.util.Map;

public class CreateTestActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityCreateTestBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityCreateTestBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(this.binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.adminRepository = new AdminRepository(this);

        this.binding.btnBackCreateTest.setOnClickListener(v -> finish());
        this.binding.btnSubmitCreateTest.setOnClickListener(v -> attemptCreateDraft());
    }

    private void attemptCreateDraft() {
        String title = this.binding.etCreateTestTitle.getText() != null
                ? this.binding.etCreateTestTitle.getText().toString().trim()
                : "";
        String subject = this.binding.etCreateTestSubject.getText() != null
                ? this.binding.etCreateTestSubject.getText().toString().trim()
                : "";
        String description = this.binding.etCreateTestDescription.getText() != null
                ? this.binding.etCreateTestDescription.getText().toString().trim()
                : "";

        boolean valid = true;
        if (title.isEmpty()) {
            this.binding.tilCreateTestTitle.setError("Test title is required");
            valid = false;
        } else {
            this.binding.tilCreateTestTitle.setError(null);
        }

        if (subject.isEmpty()) {
            this.binding.tilCreateTestSubject.setError("Subject / course is required");
            valid = false;
        } else {
            this.binding.tilCreateTestSubject.setError(null);
        }

        if (!valid) return;

        String resultMode = "MANUAL";
        if (this.binding.rgCreateTestResultMode.getCheckedRadioButtonId() == R.id.rbCreateResultInstant) {
            resultMode = "INSTANT";
        }

        setLoading(true);
        this.adminRepository.createDraftTest(title, description.isEmpty() ? null : description, subject, resultMode, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                setLoading(false);
                Toast.makeText(CreateTestActivity.this, message != null ? message : "Draft assessment created successfully!", Toast.LENGTH_SHORT).show();

                int createdTestId = 0;
                if (data != null && data.containsKey("test_id")) {
                    Object idObj = data.get("test_id");
                    if (idObj instanceof Number) {
                        createdTestId = ((Number) idObj).intValue();
                    } else if (idObj != null) {
                        try {
                            createdTestId = Integer.parseInt(idObj.toString().trim());
                        } catch (NumberFormatException ignored) {}
                    }
                }

                if (createdTestId > 0) {
                    Intent intent = new Intent(CreateTestActivity.this, TestDetailsActivity.class);
                    intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, createdTestId);
                    intent.putExtra("extra_test_id", createdTestId);
                    intent.putExtra("test_id", createdTestId);
                    startActivity(intent);
                }
                finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                setLoading(false);
                Toast.makeText(CreateTestActivity.this, "Failed to create draft: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        this.binding.pbCreateTestLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        this.binding.btnSubmitCreateTest.setEnabled(!loading);
    }
}
