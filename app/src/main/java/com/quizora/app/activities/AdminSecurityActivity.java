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

public class AdminSecurityActivity extends AppCompatActivity {
    private AuthRepository authRepository;
    private ActivityAdminSecurityBinding binding;
    private SessionManager sessionManager;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminSecurityBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());

        this.sessionManager = SessionManager.getInstance(this);
        this.authRepository = new AuthRepository(this);

        this.binding.toolbarAdminSecurity.setNavigationOnClickListener(v -> finish());

        UserModel user = this.sessionManager.getUser();
        if (user != null) {
            this.binding.tvAdminSecurityName.setText(user.getFullName());
            this.binding.tvAdminSecurityEmail.setText(user.getEmail());
        }

        this.binding.btnAdminManagePin.setOnClickListener(v -> {
            Intent intent = new Intent(AdminSecurityActivity.this, ManagePinActivity.class);
            startActivity(intent);
        });

        this.binding.btnAdminChangePassword.setOnClickListener(v -> showPasswordResetConfirmation());

        this.binding.btnAdminLogoutSession.setOnClickListener(v -> confirmDeviceSignOut());

        this.binding.btnRefreshSessions.setOnClickListener(v -> loadSessions());

        this.binding.btnRevokeOtherSessions.setOnClickListener(v -> confirmRevokeOtherSessions());

        loadSessions();
    }

    private void loadSessions() {
        binding.pbSessionsLoading.setVisibility(View.VISIBLE);
        binding.tvNoLoginHistory.setVisibility(View.GONE);
        binding.llLoginHistoryItems.removeAllViews();

        authRepository.getSessions(new AuthRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (isFinishing()) return;
                binding.pbSessionsLoading.setVisibility(View.GONE);

                if (data == null) {
                    binding.tvNoLoginHistory.setVisibility(View.VISIBLE);
                    return;
                }

                // 1. Current Session Details
                Map<String, Object> currentSession = (Map<String, Object>) data.get("current_session");
                if (currentSession != null) {
                    String dev = String.valueOf(currentSession.get("device_info"));
                    String ip = String.valueOf(currentSession.get("ip_address"));
                    String createdAt = String.valueOf(currentSession.get("created_at"));
                    binding.tvCurrentDevice.setText("Device: " + dev);
                    binding.tvCurrentIp.setText("IP Address: " + ip);
                    binding.tvCurrentLoginTime.setText("Session Started: " + createdAt);
                } else {
                    binding.tvCurrentDevice.setText("Device: Android Native Client");
                    binding.tvCurrentIp.setText("IP Address: Protected");
                    binding.tvCurrentLoginTime.setText("Session Started: Active Session");
                }

                // 2. Last Login Timestamp
                Object lastLoginObj = data.get("last_login_at");
                if (lastLoginObj != null && !String.valueOf(lastLoginObj).trim().isEmpty() && !"null".equalsIgnoreCase(String.valueOf(lastLoginObj))) {
                    binding.tvLastLoginTimestamp.setText("Last Login: " + String.valueOf(lastLoginObj));
                } else {
                    binding.tvLastLoginTimestamp.setText("Last Login: First recorded session on this account");
                }

                // 3. Login History List
                List<Map<String, Object>> history = (List<Map<String, Object>>) data.get("history");
                if (history == null || history.isEmpty()) {
                    binding.tvNoLoginHistory.setVisibility(View.VISIBLE);
                } else {
                    binding.tvNoLoginHistory.setVisibility(View.GONE);
                    LayoutInflater inflater = LayoutInflater.from(AdminSecurityActivity.this);

                    for (Map<String, Object> item : history) {
                        View itemView = inflater.inflate(R.layout.item_session_history, binding.llLoginHistoryItems, false);
                        TextView tvDev = itemView.findViewById(R.id.tvSessionDevice);
                        TextView tvIp = itemView.findViewById(R.id.tvSessionIp);
                        TextView tvTime = itemView.findViewById(R.id.tvSessionTime);
                        TextView tvStatus = itemView.findViewById(R.id.tvSessionStatusBadge);

                        String devInfo = String.valueOf(item.get("device_info"));
                        String ipAddr = String.valueOf(item.get("ip_address"));
                        String cTime = String.valueOf(item.get("created_at"));
                        boolean isCurrent = Boolean.TRUE.equals(item.get("is_current"));
                        boolean isActive = Boolean.TRUE.equals(item.get("is_active"));

                        tvDev.setText(devInfo);
                        tvIp.setText("IP: " + ipAddr);
                        tvTime.setText("Logged in: " + cTime);

                        if (isCurrent) {
                            tvStatus.setText("THIS DEVICE");
                            tvStatus.setBackgroundResource(R.drawable.bg_badge_success);
                            tvStatus.setTextColor(getResources().getColor(R.color.status_success));
                        } else if (isActive) {
                            tvStatus.setText("ACTIVE (OTHER)");
                            tvStatus.setBackgroundResource(R.drawable.bg_badge_warning);
                            tvStatus.setTextColor(getResources().getColor(R.color.status_warning));
                        } else {
                            String revokedAt = item.get("revoked_at") != null ? String.valueOf(item.get("revoked_at")) : null;
                            if (revokedAt != null && !revokedAt.isEmpty() && !"null".equalsIgnoreCase(revokedAt)) {
                                tvStatus.setText("REVOKED");
                            } else {
                                tvStatus.setText("LOGGED OUT");
                            }
                            tvStatus.setBackgroundResource(R.drawable.bg_badge_info);
                            tvStatus.setTextColor(getResources().getColor(R.color.text_secondary));
                        }

                        binding.llLoginHistoryItems.addView(itemView);
                    }
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing()) return;
                binding.pbSessionsLoading.setVisibility(View.GONE);
                binding.tvNoLoginHistory.setText("Unable to load session history: " + message);
                binding.tvNoLoginHistory.setVisibility(View.VISIBLE);
            }
        });
    }

    private void confirmRevokeOtherSessions() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Revoke Other Sessions")
                .setMessage("Terminate all other active sessions for your institutional administrator account? Any other active devices will be signed out immediately.")
                .setPositiveButton("Revoke Others", (dialog, which) -> {
                    binding.pbSessionsLoading.setVisibility(View.VISIBLE);
                    authRepository.revokeOtherSessions(new AuthRepository.ApiCallback<Map<String, Object>>() {
                        @Override
                        public void onSuccess(Map<String, Object> data, String message) {
                            if (isFinishing()) return;
                            Toast.makeText(AdminSecurityActivity.this, message != null ? message : "Other sessions revoked.", Toast.LENGTH_SHORT).show();
                            loadSessions();
                        }

                        @Override
                        public void onError(String errorCode, String message) {
                            if (isFinishing()) return;
                            binding.pbSessionsLoading.setVisibility(View.GONE);
                            Toast.makeText(AdminSecurityActivity.this, "Revocation failed: " + message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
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
