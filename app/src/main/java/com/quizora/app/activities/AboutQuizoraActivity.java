package com.quizora.app.activities;

import android.content.pm.PackageInfo;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.quizora.app.databinding.ActivityAboutQuizoraBinding;

public class AboutQuizoraActivity extends AppCompatActivity {

    private ActivityAboutQuizoraBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAboutQuizoraBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAboutQuizora.setNavigationOnClickListener(v -> finish());

        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            String version = pInfo.versionName;
            binding.tvAboutVersion.setText("Version " + (version != null ? version : "2.0.0") + " • Native Android");
        } catch (Exception e) {
            binding.tvAboutVersion.setText("Version 2.0.0 • Native Android");
        }
    }
}
