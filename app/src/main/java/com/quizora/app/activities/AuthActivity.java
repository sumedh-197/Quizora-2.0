package com.quizora.app.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.quizora.app.R;
import com.quizora.app.api.AuthInterceptor;
import com.quizora.app.databinding.ActivityAuthBinding;
import com.quizora.app.fragments.auth.AccountStatusFragment;
import com.quizora.app.fragments.auth.ForgotPasswordFragment;
import com.quizora.app.fragments.auth.LoginFragment;
import com.quizora.app.fragments.auth.OtpFragment;
import com.quizora.app.fragments.auth.RegisterFragment;
import com.quizora.app.fragments.auth.ResetPasswordFragment;

public class AuthActivity extends AppCompatActivity {
    public static final String EXTRA_ACCOUNT_STATUS = "extra_account_status";
    public static final String EXTRA_STATUS_MESSAGE = "extra_status_message";
    private ActivityAuthBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        if (savedInstanceState == null) {
            String initialStatus = getIntent().getStringExtra(EXTRA_ACCOUNT_STATUS);
            String initialMsg = getIntent().getStringExtra(EXTRA_STATUS_MESSAGE);
            if ("SESSION_EXPIRED".equalsIgnoreCase(initialStatus)) {
                AuthInterceptor.resetSessionExpiredFlag();
                showLogin();
            } else if (initialStatus != null) {
                showAccountStatus(initialStatus, initialMsg);
            } else {
                showLogin();
            }
        }
    }

    public void showLogin() {
        replaceFragment(new LoginFragment(), false);
    }

    public void showRegister() {
        replaceFragment(new RegisterFragment(), true);
    }

    public void showOtp(String email) {
        OtpFragment fragment = OtpFragment.newInstance(email);
        replaceFragment(fragment, true);
    }

    public void showAccountStatus(String status, String message) {
        showAccountStatus(status, message, null, null);
    }

    public void showAccountStatus(String status, String message, String email, String password) {
        AccountStatusFragment fragment = AccountStatusFragment.newInstance(status, message, email, password);
        replaceFragment(fragment, false);
    }

    public void showForgotPassword() {
        replaceFragment(ForgotPasswordFragment.newInstance(), true);
    }

    public void showResetPassword(String email) {
        replaceFragment(ResetPasswordFragment.newInstance(email), true);
    }

    private void replaceFragment(Fragment fragment, boolean addToBackStack) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction().replace(R.id.authFragmentContainer, fragment);
        if (addToBackStack) {
            transaction.addToBackStack(null);
        }
        transaction.commit();
    }
}
