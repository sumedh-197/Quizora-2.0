package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.quizora.app.databinding.ActivityHelpBinding;

public class HelpActivity extends AppCompatActivity {

    private ActivityHelpBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHelpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarHelp.setNavigationOnClickListener(v -> finish());

        // Launch genuine feedback and suggestions screen
        binding.btnHelpSendFeedback.setOnClickListener(v -> {
            startActivity(new Intent(this, StudentFeedbackActivity.class));
        });
    }
}
