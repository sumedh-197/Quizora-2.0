package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.navigation.NavigationBarView;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminMainBinding;
import com.quizora.app.fragments.admin.AdminClassesFragment;
import com.quizora.app.fragments.admin.AdminHomeFragment;
import com.quizora.app.fragments.admin.AdminMoreFragment;
import com.quizora.app.fragments.admin.AdminStudentsFragment;
import com.quizora.app.fragments.admin.AdminTestsFragment;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminMainActivity extends AppCompatActivity {
    private AuthRepository authRepository;
    private ActivityAdminMainBinding binding;
    private SessionManager sessionManager;

    private final androidx.activity.result.ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(), isGranted -> {
                com.quizora.app.notifications.NotificationTokenManager.syncDeviceToken(AdminMainActivity.this, true, null);
            });

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminMainBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.sessionManager = SessionManager.getInstance(this);
        this.authRepository = new AuthRepository(this);

        checkNotificationPermission();
        handleNotificationPayload(getIntent());

        this.binding.btnAdminNotifications.setOnClickListener(v -> {
            startActivity(new Intent(AdminMainActivity.this, AdminNotificationsActivity.class));
        });
        this.binding.bottomNavAdmin.setOnItemSelectedListener(this::handleNavigationItemSelected);

        // Handle Android Back Navigation:
        // Students, Tests, Results, More -> Return to Home tab
        // Home -> Exit application
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.bottomNavAdmin.getSelectedItemId() != R.id.nav_admin_home) {
                    binding.bottomNavAdmin.setSelectedItemId(R.id.nav_admin_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        if (getIntent() != null && "PENDING_STUDENTS".equals(getIntent().getStringExtra("NAVIGATE_TO"))) {
            navigateToStudentsTab("PENDING");
        } else if (savedInstanceState == null) {
            updateHeader("Quizora Admin", "Overview & Live Metrics");
            switchFragment(new AdminHomeFragment());
        }
    }

    private void checkNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                com.quizora.app.notifications.NotificationTokenManager.syncDeviceToken(this);
            } else {
                android.content.SharedPreferences prefs = getSharedPreferences("quizora_fcm_prefs", MODE_PRIVATE);
                boolean hasPrompted = prefs.getBoolean("has_prompted_admin_notifications", false);
                if (!hasPrompted) {
                    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                            .setTitle("Institutional Alerts & Inquiries")
                            .setMessage("Enable notifications to receive alerts when students submit urgent support complaints, assessment submissions, or registration requests.")
                            .setPositiveButton("Enable Notifications", (dialog, which) -> {
                                prefs.edit().putBoolean("has_prompted_admin_notifications", true).apply();
                                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS);
                            })
                            .setNegativeButton("Not Now", (dialog, which) -> {
                                prefs.edit().putBoolean("has_prompted_admin_notifications", true).apply();
                            })
                            .setCancelable(false)
                            .show();
                }
            }
        } else {
            com.quizora.app.notifications.NotificationTokenManager.syncDeviceToken(this);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationPayload(intent);
        if (intent != null && "PENDING_STUDENTS".equals(intent.getStringExtra("NAVIGATE_TO"))) {
            navigateToStudentsTab("PENDING");
        }
    }

    private void handleNotificationPayload(Intent intent) {
        if (intent == null || intent.getExtras() == null) return;
        Bundle extras = intent.getExtras();

        String targetScreen = extras.getString("target_screen");
        int complaintId = 0;
        try {
            if (extras.containsKey("complaint_id")) {
                Object v = extras.get("complaint_id");
                complaintId = v instanceof Integer ? (Integer) v : Integer.parseInt(String.valueOf(v));
            }
        } catch (Throwable ignored) {}

        if (("admin_complaint_details".equalsIgnoreCase(targetScreen) || "complaint_details".equalsIgnoreCase(targetScreen)) && complaintId > 0) {
            Intent dIntent = new Intent(this, AdminComplaintDetailsActivity.class);
            dIntent.putExtra("complaint_id", complaintId);
            startActivity(dIntent);
        }
    }

    private boolean handleNavigationItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.nav_admin_home) {
            updateHeader("Quizora Admin", "Overview & Live Metrics");
            switchFragment(new AdminHomeFragment());
            return true;
        }
        if (itemId == R.id.nav_admin_students) {
            updateHeader("Students", "Directory & Registration Approvals");
            switchFragment(AdminStudentsFragment.newInstance("ALL"));
            return true;
        }
        if (itemId == R.id.nav_admin_tests) {
            updateHeader("Assessments", "Exam & Evaluation Management");
            switchFragment(new AdminTestsFragment());
            return true;
        }
        if (itemId == R.id.nav_admin_results) {
            updateHeader("Results", "Assessment Performance & Attempt Reviews");
            switchFragment(new com.quizora.app.fragments.admin.AdminResultsFragment());
            return true;
        }
        if (itemId == R.id.nav_admin_more) {
            updateHeader("More", "Administration & System Hub");
            switchFragment(new AdminMoreFragment());
            return true;
        }
        return false;
    }

    private void updateHeader(String title, String subtitle) {
        this.binding.adminHeaderBar.setVisibility(View.VISIBLE);
        this.binding.tvAdminTitle.setText(title);
        this.binding.tvAdminSubtitle.setText(subtitle);
    }

    public void navigateToStudentsTab(String filter) {
        updateHeader("Students", "Directory & Registration Approvals");
        this.binding.bottomNavAdmin.setSelectedItemId(R.id.nav_admin_students);
        switchFragment(AdminStudentsFragment.newInstance(filter));
    }

    public void navigateToTestsTab() {
        updateHeader("Assessments", "Exam & Evaluation Management");
        this.binding.bottomNavAdmin.setSelectedItemId(R.id.nav_admin_tests);
        switchFragment(new AdminTestsFragment());
    }

    public void navigateToResultsTab() {
        updateHeader("Results", "Assessment Performance & Attempt Reviews");
        this.binding.bottomNavAdmin.setSelectedItemId(R.id.nav_admin_results);
        switchFragment(new com.quizora.app.fragments.admin.AdminResultsFragment());
    }

    public void navigateToClassesTab() {
        startActivity(new Intent(this, com.quizora.app.activities.AdminClassesActivity.class));
    }

    private void switchFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction().replace(R.id.adminFragmentContainer, fragment).commit();
    }

    public void confirmLogout() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out from the Quizora Admin Panel?")
                .setPositiveButton("Sign Out", (dialog, which) -> logout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    public void logout() {
        this.authRepository.logout(new AuthRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminMainActivity.1
            @Override // com.quizora.app.repository.AuthRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                AdminMainActivity.this.performLocalLogout();
            }

            @Override // com.quizora.app.repository.AuthRepository.ApiCallback
            public void onError(String errorCode, String message) {
                AdminMainActivity.this.performLocalLogout();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performLocalLogout() {
        this.sessionManager.clearSession();
        Intent intent = new Intent(this, (Class<?>) AuthActivity.class);
        intent.setFlags(268468224);
        startActivity(intent);
        finish();
    }
}
