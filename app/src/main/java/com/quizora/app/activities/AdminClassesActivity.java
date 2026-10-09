package com.quizora.app.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.quizora.app.R;
import com.quizora.app.databinding.ActivityAdminClassesBinding;
import com.quizora.app.fragments.admin.AdminClassesFragment;

public class AdminClassesActivity extends AppCompatActivity {

    private ActivityAdminClassesBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminClassesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarAdminClasses.setNavigationOnClickListener(v -> finish());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.containerClassesFragment, new AdminClassesFragment())
                    .commit();
        }
    }
}
