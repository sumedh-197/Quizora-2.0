package com.quizora.app.activities;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityStudentSecurityBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

import java.util.Map;

public class StudentSecurityActivity extends AppCompatActivity {

    private ActivityStudentSecurityBinding binding;
    private AuthRepository authRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStudentSecurityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        sessionManager = SessionManager.getInstance(this);

        binding.toolbarSecurity.setNavigationOnClickListener(v -> finish());

        // Hardware / Local Device info
        String deviceModel = AuthRepository.getDeviceModelString();
        binding.tvCurrentDeviceModel.setText(deviceModel);
        binding.tvCurrentOsVersion.setText("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");

        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            String vName = pInfo.versionName != null ? pInfo.versionName : "2.0.0";
            binding.tvCurrentAppVersion.setText("v" + vName);
        } catch (Exception e) {
            binding.tvCurrentAppVersion.setText("v2.0.0");
        }

        // Location from session or user profile
        UserModel user = sessionManager.getUser();
        if (user != null && user.getLocation() != null && !user.getLocation().trim().isEmpty()
                && !"null".equalsIgnoreCase(user.getLocation().trim())) {
            binding.tvCurrentDeviceLocation.setText(user.getLocation().trim());
        } else {
            binding.tvCurrentDeviceLocation.setText("Not available");
        }

        // Click actions: Single full-width clickable list row for Change Password
        binding.rowActionChangePassword.setOnClickListener(v -> {
            startActivity(new Intent(StudentSecurityActivity.this, StudentChangePasswordActivity.class));
        });

        // Sign Out Button
        binding.btnSecuritySignOut.setOnClickListener(v -> confirmSignOut());

        loadSessionMetadata();
    }

    private void loadSessionMetadata() {
        authRepository.getSessions(new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing() || binding == null || data == null) return;

                // Process current session details
                Object curSessObj = data.get("current_session");
                if (curSessObj instanceof Map) {
                    Map<?, ?> curSess = (Map<?, ?>) curSessObj;
                    Object createdAt = curSess.get("created_at");
                    if (createdAt != null && !String.valueOf(createdAt).trim().isEmpty()
                            && !"null".equalsIgnoreCase(String.valueOf(createdAt))) {
                        binding.tvCurrentLoginTime.setText(String.valueOf(createdAt));
                    } else {
                        binding.tvCurrentLoginTime.setText("Not available");
                    }

                    Object locObj = curSess.get("location");
                    if (locObj != null && !String.valueOf(locObj).trim().isEmpty()
                            && !"null".equalsIgnoreCase(String.valueOf(locObj))) {
                        binding.tvCurrentDeviceLocation.setText(String.valueOf(locObj));
                    }
                } else {
                    Object lastLoginObj = data.get("last_login_at");
                    if (lastLoginObj != null && !String.valueOf(lastLoginObj).trim().isEmpty()
                            && !"null".equalsIgnoreCase(String.valueOf(lastLoginObj))) {
                        binding.tvCurrentLoginTime.setText(String.valueOf(lastLoginObj));
                    } else {
                        binding.tvCurrentLoginTime.setText("Not available");
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing() || binding == null) return;
                binding.tvCurrentLoginTime.setText("Not available");
            }
        });
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Sign out?")
                .setMessage("Are you sure you want to sign out from Quizora on this device?")
                .setPositiveButton("Sign Out", (dialog, which) -> {
                    authRepository.logout(new AuthRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            performLocalSignOut();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            performLocalSignOut();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLocalSignOut() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
