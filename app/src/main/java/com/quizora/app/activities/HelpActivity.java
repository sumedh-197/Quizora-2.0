package com.quizora.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.adapters.HelpFaqAdapter;
import com.quizora.app.databinding.ActivityHelpBinding;
import com.quizora.app.models.HelpFaqModel;
import com.quizora.app.models.NotificationModel;
import com.quizora.app.repository.StudentRepository;
import com.quizora.app.repository.SupportRepository;

import java.util.List;

public class HelpActivity extends AppCompatActivity {

    private ActivityHelpBinding binding;
    private SupportRepository supportRepository;
    private StudentRepository studentRepository;
    private HelpFaqAdapter faqAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHelpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        supportRepository = new SupportRepository(this);
        studentRepository = new StudentRepository(this);

        // Standardized Secondary Toolbar back button
        binding.toolbarHelp.setNavigationOnClickListener(v -> finish());

        // Notifications action
        binding.btnHelpNotifications.setOnClickListener(v -> {
            startActivity(new Intent(HelpActivity.this, NotificationsActivity.class));
        });

        // 1. Launch AI Chat Support
        View.OnClickListener startChatListener = v -> {
            startActivity(new Intent(HelpActivity.this, HelpChatActivity.class));
        };
        binding.btnStartChat.setOnClickListener(startChatListener);
        binding.cardStartChat.setOnClickListener(startChatListener);

        // 2. Launch Track Complaints
        View.OnClickListener trackComplaintsListener = v -> {
            startActivity(new Intent(HelpActivity.this, StudentComplaintsActivity.class));
        };
        binding.btnTrackComplaints.setOnClickListener(trackComplaintsListener);
        binding.cardTrackComplaints.setOnClickListener(trackComplaintsListener);

        // 3. Give Feedback
        binding.btnHelpGiveFeedback.setOnClickListener(v -> {
            startActivity(new Intent(HelpActivity.this, StudentFeedbackActivity.class));
        });

        // 4. Setup FAQs RecyclerView & Search
        setupFaqs();

        // Check unread notifications dot
        checkUnreadNotifications();
    }

    private void setupFaqs() {
        faqAdapter = new HelpFaqAdapter();
        binding.rvHelpFaqs.setLayoutManager(new LinearLayoutManager(this));
        binding.rvHelpFaqs.setAdapter(faqAdapter);

        binding.etSearchFaqs.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (faqAdapter != null) {
                    faqAdapter.filter(s != null ? s.toString() : "");
                    binding.tvEmptyFaqs.setVisibility(faqAdapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadFaqs();
    }

    private void loadFaqs() {
        binding.pbHelpFaqs.setVisibility(View.VISIBLE);
        binding.tvEmptyFaqs.setVisibility(View.GONE);

        supportRepository.getHelpFaqs("en", new SupportRepository.ApiCallback<List<HelpFaqModel>>() {
            @Override
            public void onSuccess(List<HelpFaqModel> data, String message) {
                binding.pbHelpFaqs.setVisibility(View.GONE);
                if (data != null && !data.isEmpty()) {
                    faqAdapter.setFaqs(data);
                    binding.tvEmptyFaqs.setVisibility(View.GONE);
                } else {
                    binding.tvEmptyFaqs.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.pbHelpFaqs.setVisibility(View.GONE);
                // Fallback will display if network issue
                if (faqAdapter.getItemCount() == 0) {
                    binding.tvEmptyFaqs.setText("Failed to load FAQs: " + message);
                    binding.tvEmptyFaqs.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void checkUnreadNotifications() {
        studentRepository.getNotifications(new StudentRepository.ApiCallback<List<NotificationModel>>() {
            @Override
            public void onSuccess(List<NotificationModel> data, String message) {
                int unread = 0;
                if (data != null) {
                    for (NotificationModel n : data) {
                        if (!n.isRead()) unread++;
                    }
                }
                binding.dotHelpNotificationBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String errorCode, String message) {
                binding.dotHelpNotificationBadge.setVisibility(View.GONE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkUnreadNotifications();
    }
}
