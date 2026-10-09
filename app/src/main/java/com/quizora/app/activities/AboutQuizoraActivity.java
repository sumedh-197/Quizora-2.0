package com.quizora.app.activities;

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
    }
}
