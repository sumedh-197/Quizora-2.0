package com.quizora.app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.quizora.app.databinding.ActivityAdminSecurityBinding;
import com.quizora.app.models.UserModel;
import com.quizora.app.repository.AuthRepository;
import com.quizora.app.session.SessionManager;
import java.util.Map;

/* loaded from: classes14.dex */
public class AdminSecurityActivity extends AppCompatActivity {
    private AuthRepository authRepository;
    private ActivityAdminSecurityBinding binding;
    private SessionManager sessionManager;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAdminSecurityBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.sessionManager = SessionManager.getInstance(this);
        this.authRepository = new AuthRepository(this);
        this.binding.toolbarAdminSecurity.setNavigationOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminSecurityActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminSecurityActivity.this.m7351xcf288507(view);
            }
        });
        UserModel user = this.sessionManager.getUser();
        if (user != null) {
            this.binding.tvAdminSecurityName.setText(user.getFullName());
            this.binding.tvAdminSecurityEmail.setText(user.getEmail());
        }
        this.binding.btnAdminManagePin.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminSecurityActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminSecurityActivity.this.m7352x5c633688(view);
            }
        });
        this.binding.btnAdminChangePassword.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.AdminSecurityActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AdminSecurityActivity.this.m7353xe99de809(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7351xcf288507(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7352x5c633688(View v) {
        Intent intent = new Intent(this, (Class<?>) ManagePinActivity.class);
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7353xe99de809(View v) {
        showPasswordResetConfirmation();
    }

    private void showPasswordResetConfirmation() {
        UserModel user = this.sessionManager.getUser();
        if (user == null || user.getEmail() == null) {
            Toast.makeText(this, "Admin email not found in active session.", 0).show();
        } else {
            final String email = user.getEmail();
            new MaterialAlertDialogBuilder(this).setTitle((CharSequence) "Reset Admin Password").setMessage((CharSequence) ("A secure password reset token will be dispatched to your registered email address (" + email + "). Continue?")).setPositiveButton((CharSequence) "Send Reset Token", new DialogInterface.OnClickListener() { // from class: com.quizora.app.activities.AdminSecurityActivity$$ExternalSyntheticLambda3
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    AdminSecurityActivity.this.m7354x2f391381(email, dialogInterface, i);
                }
            }).setNegativeButton((CharSequence) "Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7354x2f391381(String email, DialogInterface dialog, int which) {
        this.authRepository.forgotPassword(email, new AuthRepository.ApiCallback<Map<String, Object>>() { // from class: com.quizora.app.activities.AdminSecurityActivity.1
            @Override // com.quizora.app.repository.AuthRepository.ApiCallback
            public void onSuccess(Map<String, Object> data, String message) {
                Toast.makeText(AdminSecurityActivity.this, message != null ? message : "Reset token dispatched.", 1).show();
            }

            @Override // com.quizora.app.repository.AuthRepository.ApiCallback
            public void onError(String errorCode, String message) {
                Toast.makeText(AdminSecurityActivity.this, "Error: " + message, 1).show();
            }
        });
    }
}
