package com.quizora.app.activities;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.databinding.ActivityAdminSecurityBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminSecurityActivity extends AppCompatActivity {
    private AuthRepository authRepository;
    private ActivityAdminSecurityBinding binding;
    private SessionManager sessionManager;
    private ApiEndpoints apiEndpoints;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminSecurityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = SessionManager.getInstance(this);
        authRepository = new AuthRepository(this);
        apiEndpoints = ApiClient.getRetrofit(this).create(ApiEndpoints.class);

        binding.toolbarAdminSecurity.setNavigationOnClickListener(v -> finish());

        UserModel user = sessionManager.getUser();
        if (user != null) {
            String initialName = user.getFullName();
            if (initialName != null && !initialName.trim().isEmpty() && !"admin".equalsIgnoreCase(initialName.trim())) {
                binding.tvAdminSecurityName.setText(initialName);
            } else {
                binding.tvAdminSecurityName.setText(user.getEmail() != null && !user.getEmail().isEmpty() ? user.getEmail() : "Administrator");
            }
            binding.tvAdminSecurityEmail.setText(user.getEmail());
        }

        binding.btnAdminLogoutSession.setOnClickListener(v -> confirmDeviceSignOut());

        // Prepopulate current device model and OS version from Android hardware
        String localDevice = AuthRepository.getDeviceModelString();
        String localOs = "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
        binding.tvCurrentDevice.setText("Device: " + localDevice);
        binding.tvCurrentOs.setText("Operating System: " + localOs);
        binding.tvCurrentLocation.setText("Location: Location unavailable");

        loadAdminProfile();
        loadSessions();
    }

    private void loadAdminProfile() {
        apiEndpoints.getAdminProfile().enqueue(new Callback<ApiResponse<Map<String, Object>>>() {
            @Override
            public void onResponse(Call<ApiResponse<Map<String, Object>>> call, Response<ApiResponse<Map<String, Object>>> response) {
                if (isFinishing() || binding == null) return;
                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    Map<String, Object> data = response.body().getData();
                    Object profileObj = data.get("profile");
                    if (profileObj instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> prof = (Map<String, Object>) profileObj;
                        String fullName = prof.get("full_name") != null ? String.valueOf(prof.get("full_name")).trim() : null;
                        String email = prof.get("email") != null ? String.valueOf(prof.get("email")).trim() : null;
                        if (fullName != null && !fullName.isEmpty() && !"admin".equalsIgnoreCase(fullName)) {
                            binding.tvAdminSecurityName.setText(fullName);
                        }
                        if (email != null && !email.isEmpty()) {
                            binding.tvAdminSecurityEmail.setText(email);
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Map<String, Object>>> call, Throwable t) {}
        });
    }

    private void loadSessions() {
        authRepository.getSessions(new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing() || binding == null || data == null) return;

                // 1. Current Session Details
                Object curObj = data.get("current_session");
                @SuppressWarnings("unchecked")
                Map<String, Object> currentSession = (curObj instanceof Map) ? (Map<String, Object>) curObj : null;
                if (currentSession != null) {
                    String dev = currentSession.get("device_info") != null ? String.valueOf(currentSession.get("device_info")) : AuthRepository.getDeviceModelString();
                    String ip = currentSession.get("ip_address") != null ? String.valueOf(currentSession.get("ip_address")) : "Protected";
                    String createdAt = currentSession.get("created_at") != null ? String.valueOf(currentSession.get("created_at")) : "Active Session";

                    binding.tvCurrentDevice.setText("Device: " + dev);
                    binding.tvCurrentOs.setText("Operating System: Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
                    binding.tvCurrentLoginTime.setText("Session Started: " + createdAt);
                    binding.tvCurrentIp.setText("IP Address: " + ip);
                    binding.tvCurrentLocation.setText("Location: Location unavailable");
                }

                // 2. Exactly ONE Last Login Details Entry
                Object lastLoginObj = data.get("last_login_at");
                Object lastLoginDevObj = data.get("last_login_device");
                Object lastLoginIpObj = data.get("last_login_ip");
                Object lastLoginStatusObj = data.get("last_login_status");

                if (lastLoginObj != null && !String.valueOf(lastLoginObj).trim().isEmpty() && !"null".equalsIgnoreCase(String.valueOf(lastLoginObj))) {
                    binding.layoutLastLoginInfo.setVisibility(View.VISIBLE);
                    binding.tvNoPreviousLogin.setVisibility(View.GONE);

                    String dev = (lastLoginDevObj != null && !String.valueOf(lastLoginDevObj).trim().isEmpty())
                            ? String.valueOf(lastLoginDevObj) : "Recorded Device";
                    String time = String.valueOf(lastLoginObj);
                    String ip = (lastLoginIpObj != null && !String.valueOf(lastLoginIpObj).trim().isEmpty())
                            ? String.valueOf(lastLoginIpObj) : "Available in audit";
                    String status = (lastLoginStatusObj != null && !String.valueOf(lastLoginStatusObj).trim().isEmpty())
                            ? String.valueOf(lastLoginStatusObj) : "Logged Out";

                    binding.tvLastLoginDevice.setText("Previous Device: " + dev);
                    binding.tvLastLoginTimestamp.setText("Previous Login: " + time);
                    binding.tvLastLoginIp.setText("Previous IP: " + ip);
                    binding.tvLastLoginStatus.setText("Session Status: " + status);
                } else {
                    binding.layoutLastLoginInfo.setVisibility(View.GONE);
                    binding.tvNoPreviousLogin.setVisibility(View.VISIBLE);
                    binding.tvNoPreviousLogin.setText("No previous login recorded");
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                // Keep default displayed values
            }
        });
    }

    private void confirmDeviceSignOut() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out from Quizora on this device? This will revoke only your active session on this device.")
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
