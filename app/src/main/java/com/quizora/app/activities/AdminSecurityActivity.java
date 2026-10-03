package com.quizora.app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminSecurityBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;

import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;

public class AdminSecurityActivity extends AppCompatActivity {
    private AuthRepository authRepository;
    private ActivityAdminSecurityBinding binding;
    private SessionManager sessionManager;
    private ApiEndpoints apiEndpoints;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminSecurityBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.sessionManager = SessionManager.getInstance(this);
        this.authRepository = new AuthRepository(this);
        this.apiEndpoints = ApiClient.getRetrofit(this).create(ApiEndpoints.class);

        this.binding.toolbarAdminSecurity.setNavigationOnClickListener(v -> finish());

        UserModel user = this.sessionManager.getUser();
        if (user != null) {
            String initialName = user.getFullName();
            if (initialName != null && !initialName.trim().isEmpty() && !"admin".equalsIgnoreCase(initialName.trim())) {
                this.binding.tvAdminSecurityName.setText(initialName);
            } else {
                this.binding.tvAdminSecurityName.setText(user.getEmail() != null && !user.getEmail().isEmpty() ? user.getEmail() : "Administrator");
            }
            this.binding.tvAdminSecurityEmail.setText(user.getEmail());
        }

        this.binding.btnAdminManagePin.setOnClickListener(v -> {
            Intent intent = new Intent(AdminSecurityActivity.this, ManagePinActivity.class);
            startActivity(intent);
        });

        this.binding.btnAdminChangePassword.setOnClickListener(v -> showPasswordResetConfirmation());

        this.binding.btnAdminLogoutSession.setOnClickListener(v -> confirmDeviceSignOut());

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

    private String formatLocation(Object locationObj) {
        if (locationObj == null) return "Location: Location unavailable";
        String loc = String.valueOf(locationObj).trim();
        if (loc.isEmpty() || "null".equalsIgnoreCase(loc) || "unknown".equalsIgnoreCase(loc) || "unavailable".equalsIgnoreCase(loc)) {
            return "Location: Location unavailable";
        }
        return "Location: " + loc;
    }

    private void loadSessions() {
        authRepository.getSessions(new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing() || binding == null) return;

                if (data == null) {
                    return;
                }

                // 1. Current Session Details
                Object curObj = data.get("current_session");
                Map<String, Object> currentSession = (curObj instanceof Map) ? (Map<String, Object>) curObj : null;
                if (currentSession != null) {
                    String dev = currentSession.get("device_info") != null ? String.valueOf(currentSession.get("device_info")) : "Android Native Client";
                    String ip = currentSession.get("ip_address") != null ? String.valueOf(currentSession.get("ip_address")) : "Protected";
                    String createdAt = currentSession.get("created_at") != null ? String.valueOf(currentSession.get("created_at")) : "Active Session";
                    binding.tvCurrentDevice.setText("Device: " + dev);
                    binding.tvCurrentIp.setText("IP Address: " + ip);
                    binding.tvCurrentLoginTime.setText("Session Started: " + createdAt);
                    binding.tvCurrentLocation.setText(formatLocation(currentSession.get("location")));
                } else {
                    binding.tvCurrentDevice.setText("Device: Android Native Client");
                    binding.tvCurrentIp.setText("IP Address: Protected");
                    binding.tvCurrentLoginTime.setText("Session Started: Active Session");
                    binding.tvCurrentLocation.setText(formatLocation(data.get("location")));
                }

                // 2. One Last Login Details Entry
                Object lastLoginObj = data.get("last_login_at");
                Object lastLoginDevObj = data.get("last_login_device");
                if (lastLoginObj != null && !String.valueOf(lastLoginObj).trim().isEmpty() && !"null".equalsIgnoreCase(String.valueOf(lastLoginObj))) {
                    String devStr = (lastLoginDevObj != null && !String.valueOf(lastLoginDevObj).trim().isEmpty() && !"null".equalsIgnoreCase(String.valueOf(lastLoginDevObj)))
                            ? " (" + String.valueOf(lastLoginDevObj) + ")"
                            : "";
                    binding.tvLastLoginTimestamp.setText("Previous Login: " + String.valueOf(lastLoginObj) + devStr);
                } else {
                    binding.tvLastLoginTimestamp.setText("Previous Login: First recorded session on this account");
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

    private void showPasswordResetConfirmation() {
        UserModel user = this.sessionManager.getUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Admin email not found in active session.", Toast.LENGTH_SHORT).show();
        } else {
            final String email = user.getEmail();
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Reset Admin Password")
                    .setMessage("A secure password reset token will be dispatched to your registered email address (" + email + "). Continue?")
                    .setPositiveButton("Send Reset Token", (dialogInterface, i) -> dispatchPasswordReset(email))
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    private void dispatchPasswordReset(String email) {
        this.authRepository.forgotPassword(email, new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                Toast.makeText(AdminSecurityActivity.this, message != null ? message : "Reset token dispatched.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminSecurityActivity.this, "Error: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
