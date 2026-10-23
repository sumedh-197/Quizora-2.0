package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.navigation.NavigationBarView;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityStudentMainBinding;
import com.quizora.app.fragments.student.StudentHistoryFragment;
import com.quizora.app.fragments.student.StudentHomeFragment;
import com.quizora.app.fragments.student.StudentProfileFragment;
import com.quizora.app.fragments.student.StudentTestsFragment;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.session.SessionManager;

import java.util.List;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import com.quizora.app.notifications.NotificationTokenManager;

public class StudentMainActivity extends AppCompatActivity {
    private ActivityStudentMainBinding binding;
    private SessionManager sessionManager;
    private StudentRepository studentRepository;
    private int currentTabId = R.id.nav_student_home;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                NotificationTokenManager.syncDeviceToken(StudentMainActivity.this, true, null);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityStudentMainBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.sessionManager = SessionManager.getInstance(this);
        this.studentRepository = new StudentRepository(this);

        updateHeader("Quizora", "Student Portal");
        this.binding.btnHeaderBack.setVisibility(View.GONE);
        this.binding.btnHeaderBack.setOnClickListener(v -> {
            binding.bottomNavStudent.setSelectedItemId(R.id.nav_student_home);
        });

        updateNotificationBadge(0);
        refreshNotificationBadge();
        checkNotificationPermission();
        handleNotificationPayload(getIntent());

        this.binding.btnNotifications.setOnClickListener(v -> {
            Intent intent = new Intent(StudentMainActivity.this, NotificationsActivity.class);
            startActivity(intent);
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.studentFragmentContainer, new StudentHomeFragment())
                    .commit();
        }

        this.binding.bottomNavStudent.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int itemId = item.getItemId();
                if (itemId == currentTabId) {
                    return true;
                }
                currentTabId = itemId;
                Fragment fragment = null;
                binding.btnHeaderBack.setVisibility(View.GONE);
                if (itemId == R.id.nav_student_home) {
                    updateHeader("Quizora", "Student Portal");
                    fragment = new StudentHomeFragment();
                } else if (itemId == R.id.nav_student_tests) {
                    updateHeader("Assessments", "Available & Upcoming Tests");
                    fragment = new StudentTestsFragment();
                } else if (itemId == R.id.nav_student_history) {
                    updateHeader("My Results", "Your Completed Tests");
                    fragment = new StudentHistoryFragment();
                } else if (itemId == R.id.nav_student_profile) {
                    updateHeader("Student Profile", "Account & Institutional Details");
                    fragment = new StudentProfileFragment();
                }
                if (fragment != null) {
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.studentFragmentContainer, fragment)
                            .commit();
                    return true;
                }
                return false;
            }
        });

        this.binding.bottomNavStudent.setOnItemReselectedListener(item -> {
            // Prevent recreation or reloading of the currently selected fragment
        });

        // Handle Android Back Navigation:
        // Tests, History, Profile -> Return to Home
        // Home -> Exit application
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentTabId != R.id.nav_student_home) {
                    binding.bottomNavStudent.setSelectedItemId(R.id.nav_student_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshNotificationBadge();
    }

    public void refreshNotificationBadge() {
        if (studentRepository == null) return;
        studentRepository.getNotifications(new StudentRepository.ApiCallback<List<NotificationModel>>() {
            @Override
            public void onSuccess(List<NotificationModel> data, String message) {
                int unread = 0;
                if (data != null) {
                    for (NotificationModel n : data) {
                        if (!n.isRead()) {
                            unread++;
                        }
                    }
                }
                updateNotificationBadge(unread);
            }

            @Override
            public void onError(String errorCode, String message) {
                // On failure, do not falsely show unread indicator
                updateNotificationBadge(0);
            }
        });
    }

    public void updateNotificationBadge(int count) {
        if (binding == null) return;
        if (count > 0) {
            if (count > 1) {
                String label = count > 99 ? "99+" : String.valueOf(count);
                binding.tvNotificationBadge.setText(label);
                binding.tvNotificationBadge.setVisibility(View.VISIBLE);
                binding.dotNotificationBadge.setVisibility(View.GONE);
            } else {
                binding.tvNotificationBadge.setVisibility(View.GONE);
                binding.dotNotificationBadge.setVisibility(View.VISIBLE);
            }
        } else {
            // Unread count is zero: hide both badge dot and number pill
            binding.tvNotificationBadge.setVisibility(View.GONE);
            binding.dotNotificationBadge.setVisibility(View.GONE);
        }
    }

    public void navigateToTab(int tabId) {
        if (binding != null) {
            binding.bottomNavStudent.setSelectedItemId(tabId);
        }
    }

    public void updateHeader(String title, String subtitle) {
        if (binding != null) {
            binding.tvAppTitle.setText(title);
            binding.tvAppSubtitle.setText(subtitle);
        }
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                NotificationTokenManager.syncDeviceToken(this);
            } else {
                android.content.SharedPreferences prefs = getSharedPreferences("quizora_fcm_prefs", MODE_PRIVATE);
                boolean hasPrompted = prefs.getBoolean("has_prompted_notifications", false);
                if (!hasPrompted) {
                    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                            .setTitle("Stay Updated on Exams & Results")
                            .setMessage("Enable notifications to receive timely alerts for upcoming assessments, live test deadlines, published results, and institutional announcements.")
                            .setPositiveButton("Enable Notifications", (dialog, which) -> {
                                prefs.edit().putBoolean("has_prompted_notifications", true).apply();
                                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                            })
                            .setNegativeButton("Not Now", (dialog, which) -> {
                                prefs.edit().putBoolean("has_prompted_notifications", true).apply();
                            })
                            .setCancelable(false)
                            .show();
                }
            }
        } else {
            NotificationTokenManager.syncDeviceToken(this);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationPayload(intent);
    }

    public void handleNotificationPayload(Intent intent) {
        if (intent == null || intent.getExtras() == null) return;
        Bundle extras = intent.getExtras();

        String targetScreen = extras.getString("target_screen");
        String category = extras.getString("category");

        int testId = 0;
        int attemptId = 0;
        int complaintId = 0;

        try {
            if (extras.containsKey("test_id")) {
                Object v = extras.get("test_id");
                testId = v instanceof Integer ? (Integer) v : Integer.parseInt(String.valueOf(v));
            }
            if (extras.containsKey("attempt_id")) {
                Object v = extras.get("attempt_id");
                attemptId = v instanceof Integer ? (Integer) v : Integer.parseInt(String.valueOf(v));
            }
            if (extras.containsKey("complaint_id")) {
                Object v = extras.get("complaint_id");
                complaintId = v instanceof Integer ? (Integer) v : Integer.parseInt(String.valueOf(v));
            }
        } catch (Throwable ignored) {}

        if ("test_details".equalsIgnoreCase(targetScreen) || "TEST".equalsIgnoreCase(category)) {
            if (testId > 0) {
                Intent dIntent = new Intent(this, TestInstructionsActivity.class);
                dIntent.putExtra(TestInstructionsActivity.EXTRA_TEST_ID, testId);
                startActivity(dIntent);
            }
        } else if ("test_result".equalsIgnoreCase(targetScreen) || "RESULT".equalsIgnoreCase(category)) {
            if (attemptId > 0 || testId > 0) {
                Intent dIntent = new Intent(this, TestResultActivity.class);
                if (attemptId > 0) dIntent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, attemptId);
                if (testId > 0) dIntent.putExtra(TestResultActivity.EXTRA_TEST_ID, testId);
                startActivity(dIntent);
            }
        } else if ("complaint_details".equalsIgnoreCase(targetScreen) || "SUPPORT".equalsIgnoreCase(category)) {
            if (complaintId > 0) {
                Intent dIntent = new Intent(this, StudentComplaintDetailsActivity.class);
                dIntent.putExtra(StudentComplaintDetailsActivity.EXTRA_COMPLAINT_ID, complaintId);
                startActivity(dIntent);
            }
        }
    }

    public void logout() {
        NotificationTokenManager.deactivateTokenOnLogout(this, () -> {
            this.sessionManager.clearSession();
            Intent intent = new Intent(StudentMainActivity.this, AuthActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
