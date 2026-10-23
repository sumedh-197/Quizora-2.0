package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.quizora.app.api.ApiClient;
import com.quizora.app.api.ApiEndpoints;
import com.quizora.app.api.ApiResponse;
import com.quizora.app.databinding.ActivitySplashBinding;
import com.quizora.app.models.AppVersionModel;
import com.quizora.app.session.SessionManager;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/* loaded from: classes14.dex */
public class SplashActivity extends AppCompatActivity {
    private ApiEndpoints apiEndpoints;
    private ActivitySplashBinding binding;
    private SessionManager sessionManager;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.sessionManager = SessionManager.getInstance(this);
        this.apiEndpoints = ApiClient.getEndpoints(this);
        com.quizora.app.notifications.NotificationHelper.createNotificationChannels(this);
        checkVersionAndProceed();
    }

    private void checkVersionAndProceed() {
        this.apiEndpoints.getVersion("ANDROID").enqueue(new Callback<ApiResponse<Map<String, AppVersionModel>>>() { // from class: com.quizora.app.activities.SplashActivity.1
            @Override // retrofit2.Callback
            public void onResponse(Call<ApiResponse<Map<String, AppVersionModel>>> call, Response<ApiResponse<Map<String, AppVersionModel>>> response) {
                Map<String, AppVersionModel> data;
                AppVersionModel version;
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess() && (data = response.body().getData()) != null && data.containsKey("version") && (version = data.get("version")) != null && version.isForceUpdateRequired()) {
                    SplashActivity.this.navigateToForceUpdate(version.getUpdateUrl(), version.getReleaseNotes());
                } else {
                    SplashActivity.this.routeBasedOnSession();
                }
            }

            @Override // retrofit2.Callback
            public void onFailure(Call<ApiResponse<Map<String, AppVersionModel>>> call, Throwable t) {
                SplashActivity.this.routeBasedOnSession();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void navigateToForceUpdate(String updateUrl, String releaseNotes) {
        Intent intent = new Intent(this, (Class<?>) ForceUpdateActivity.class);
        intent.putExtra(ForceUpdateActivity.EXTRA_UPDATE_URL, updateUrl);
        intent.putExtra(ForceUpdateActivity.EXTRA_RELEASE_NOTES, releaseNotes);
        intent.setFlags(268468224);
        startActivity(intent);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void routeBasedOnSession() {
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: com.quizora.app.activities.SplashActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SplashActivity.this.m7399x8e4df2f5();
            }
        }, 500L);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7399x8e4df2f5() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (this.sessionManager.isLoggedIn()) {
            String role = this.sessionManager.getUserRole();
            String approval = this.sessionManager.getApprovalStatus();
            String status = this.sessionManager.getUserStatus();
            if ("INACTIVE".equalsIgnoreCase(status)) {
                this.sessionManager.clearSession();
                navigateToAuth("ACCOUNT_INACTIVE", "Your account has been deactivated.");
                return;
            } else if ("ADMIN".equalsIgnoreCase(role)) {
                Intent intent = new Intent(this, (Class<?>) AdminMainActivity.class);
                if (getIntent() != null && getIntent().getExtras() != null) {
                    intent.putExtras(getIntent().getExtras());
                }
                startActivity(intent);
                finish();
                return;
            } else if ("APPROVED".equalsIgnoreCase(approval)) {
                Intent intent = new Intent(this, (Class<?>) StudentMainActivity.class);
                if (getIntent() != null && getIntent().getExtras() != null) {
                    intent.putExtras(getIntent().getExtras());
                }
                startActivity(intent);
                finish();
                return;
            } else {
                verifyAuthoritativeSessionOrAuth(approval);
                return;
            }
        }
        startActivity(new Intent(this, (Class<?>) AuthActivity.class));
        finish();
    }

    private void verifyAuthoritativeSessionOrAuth(final String fallbackApproval) {
        AuthRepository authRepository = new AuthRepository(this);
        authRepository.verifySession(new AuthRepository.ApiCallback<UserModel>() {
            @Override
            public void onSuccess(UserModel user, String message) {
                if (isFinishing() || isDestroyed()) return;
                if (user != null) {
                    if ("INACTIVE".equalsIgnoreCase(user.getStatus())) {
                        sessionManager.saveUser(user);
                        sessionManager.clearSession();
                        navigateToAuth("ACCOUNT_INACTIVE", "Your account has been deactivated.");
                        return;
                    }
                    if ("APPROVED".equalsIgnoreCase(user.getApprovalStatus())) {
                        sessionManager.saveUser(user);
                        Intent intent = new Intent(SplashActivity.this, (Class<?>) StudentMainActivity.class);
                        if (getIntent() != null && getIntent().getExtras() != null) {
                            intent.putExtras(getIntent().getExtras());
                        }
                        startActivity(intent);
                        finish();
                        return;
                    }
                    sessionManager.saveUser(user);
                    navigateToAuth(user.getApprovalStatus(), user.getRejectionReason());
                    return;
                }
                navigateToAuth(fallbackApproval, null);
            }

            @Override
            public void onError(String errorCode, String message) {
                if (isFinishing() || isDestroyed()) return;
                if ("SESSION_REVOKED".equals(errorCode) || (errorCode != null && errorCode.contains("401"))) {
                    sessionManager.clearSession();
                    navigateToAuth("SESSION_EXPIRED", "Your session has expired. Please sign in again.");
                    return;
                }
                navigateToAuth(fallbackApproval, null);
            }
        });
    }

    private void navigateToAuth(String statusReason, String message) {
        Intent intent = new Intent(this, (Class<?>) AuthActivity.class);
        if (statusReason != null) {
            intent.putExtra(AuthActivity.EXTRA_ACCOUNT_STATUS, statusReason);
            intent.putExtra(AuthActivity.EXTRA_STATUS_MESSAGE, message);
        }
        startActivity(intent);
        finish();
    }
}
