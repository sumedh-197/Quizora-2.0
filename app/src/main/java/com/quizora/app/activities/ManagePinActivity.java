package com.quizora.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityManagePinBinding;
import com.quizora.app.repository.AuthRepository;
import java.util.Map;

/* loaded from: classes14.dex */
public class ManagePinActivity extends AppCompatActivity {
    public static final String EXTRA_INITIAL_MODE = "extra_initial_mode";
    public static final String MODE_CHANGE = "CHANGE";
    public static final String MODE_SET = "SET";
    private AuthRepository authRepository;
    private ActivityManagePinBinding binding;
    private boolean isChangeMode = false;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityManagePinBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.authRepository = new AuthRepository(this);
        this.binding.toolbarManagePin.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.ManagePinActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ManagePinActivity.this.m7385xe136f6c8(view);
            }
        });
        String initialMode = getIntent().getStringExtra(EXTRA_INITIAL_MODE);
        if (MODE_CHANGE.equalsIgnoreCase(initialMode)) {
            setMode(true);
        } else {
            setMode(false);
        }
        this.binding.togglePinMode.addOnButtonCheckedListener(new MaterialButtonToggleGroup.OnButtonCheckedListener() { // from class: com.quizora.app.activities.ManagePinActivity$$ExternalSyntheticLambda1
            @Override // com.google.android.material.button.MaterialButtonToggleGroup.OnButtonCheckedListener
            public final void onButtonChecked(MaterialButtonToggleGroup materialButtonToggleGroup, int i, boolean z) {
                ManagePinActivity.this.m7386xe0c090c9(materialButtonToggleGroup, i, z);
            }
        });
        this.binding.btnSavePin.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.ManagePinActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ManagePinActivity.this.m7387xe04a2aca(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7385xe136f6c8(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7386xe0c090c9(MaterialButtonToggleGroup group, int checkedId, boolean isChecked) {
        if (isChecked) {
            setMode(checkedId == R.id.btnModeChangePin);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7387xe04a2aca(View v) {
        handleSavePin();
    }

    private void setMode(boolean changeMode) {
        this.isChangeMode = changeMode;
        ActivityManagePinBinding activityManagePinBinding = this.binding;
        if (changeMode) {
            activityManagePinBinding.togglePinMode.check(R.id.btnModeChangePin);
            this.binding.tilCurrentPin.setVisibility(0);
            this.binding.tvPinDescription.setText("Enter your current PIN to authenticate, then set your new 4-digit PIN.");
            this.binding.btnSavePin.setText("Change PIN");
        } else {
            activityManagePinBinding.togglePinMode.check(R.id.btnModeSetPin);
            this.binding.tilCurrentPin.setVisibility(8);
            this.binding.tvPinDescription.setText("Create a new 4-digit numeric PIN for fast and secure authentication.");
            this.binding.btnSavePin.setText("Set PIN");
        }
        this.binding.tvPinError.setVisibility(8);
    }

    private void handleSavePin() {
        String currentPin = this.binding.etCurrentPin.getText() != null ? this.binding.etCurrentPin.getText().toString().trim() : "";
        String newPin = this.binding.etNewPin.getText() != null ? this.binding.etNewPin.getText().toString().trim() : "";
        String confirmPin = this.binding.etConfirmPin.getText() != null ? this.binding.etConfirmPin.getText().toString().trim() : "";
        if (this.isChangeMode) {
            if (currentPin.length() != 4 || !currentPin.matches("\\d{4}")) {
                this.binding.tilCurrentPin.setError("Enter current 4-digit PIN");
                return;
            }
            this.binding.tilCurrentPin.setError(null);
        }
        if (newPin.length() != 4 || !newPin.matches("\\d{4}")) {
            this.binding.tilNewPin.setError("PIN must be exactly 4 digits");
            return;
        }
        this.binding.tilNewPin.setError(null);
        boolean equals = newPin.equals(confirmPin);
        ActivityManagePinBinding activityManagePinBinding = this.binding;
        if (!equals) {
            activityManagePinBinding.tilConfirmPin.setError("PINs do not match");
            return;
        }
        activityManagePinBinding.tilConfirmPin.setError(null);
        setLoading(true);
        this.binding.tvPinError.setVisibility(8);
        boolean z = this.isChangeMode;
        AuthRepository authRepository = this.authRepository;
        if (z) {
            authRepository.changePin(currentPin, newPin, new AuthRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.ManagePinActivity.1
                @Override // com.quizora.app.repository.AuthRepository.ApiCallback
                public void onSuccess(Map<String, Object> data, String message) {
                    ManagePinActivity.this.setLoading(false);
                    Toast.makeText(ManagePinActivity.this, message != null ? message : "PIN changed successfully.", 0).show();
                    ManagePinActivity.this.finish();
                }

                @Override // com.quizora.app.repository.AuthRepository.ApiCallback
                public void onError(String errorCode, String message) {
                    ManagePinActivity.this.setLoading(false);
                    ManagePinActivity.this.binding.tvPinError.setText(message != null ? message : "Failed to change PIN.");
                    ManagePinActivity.this.binding.tvPinError.setVisibility(0);
                }
            });
        } else {
            authRepository.setPin(newPin, new AuthRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.ManagePinActivity.2
                @Override // com.quizora.app.repository.AuthRepository.ApiCallback
                public void onSuccess(Map<String, Object> data, String message) {
                    ManagePinActivity.this.setLoading(false);
                    Toast.makeText(ManagePinActivity.this, message != null ? message : "PIN set successfully.", 0).show();
                    ManagePinActivity.this.finish();
                }

                @Override // com.quizora.app.repository.AuthRepository.ApiCallback
                public void onError(String errorCode, String message) {
                    ManagePinActivity.this.setLoading(false);
                    ManagePinActivity.this.binding.tvPinError.setText(message != null ? message : "Failed to set PIN.");
                    ManagePinActivity.this.binding.tvPinError.setVisibility(0);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLoading(boolean loading) {
        this.binding.pbPinLoading.setVisibility(loading ? 0 : 8);
        this.binding.btnSavePin.setEnabled(!loading);
    }
}
