package com.quizora.app.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.quizora.app.databinding.ActivityAppVersionBinding;

public class AppVersionActivity extends AppCompatActivity {

    private ActivityAppVersionBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAppVersionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAppVersion.setNavigationOnClickListener(v -> finish());

        binding.tvVersionNumber.setText("2.0.0");
        binding.tvBuildNumber.setText("2026.1 (Production)");
        binding.tvEnvironment.setText("Stable");
        binding.tvAppStatus.setText("Up to date");
    }
}
