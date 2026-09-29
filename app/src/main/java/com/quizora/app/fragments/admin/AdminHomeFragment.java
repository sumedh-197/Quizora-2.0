package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.activities.AdminMainActivity;
import com.quizora.app.activities.AdminNotificationsActivity;
import com.quizora.app.activities.AdminResultReviewActivity;
import com.quizora.app.activities.StudentDetailsActivity;
import com.quizora.app.adapters.RecentAdminAttemptsAdapter;
import com.quizora.app.adapters.RecentStudentRegAdapter;
import com.quizora.app.databinding.FragmentAdminHomeBinding;
import com.quizora.app.models.AdminDashboardModel;
import com.quizora.app.repository.AdminRepository;
import java.util.Calendar;

public class AdminHomeFragment extends Fragment {

    private FragmentAdminHomeBinding binding;
    private AdminRepository adminRepository;
    private RecentStudentRegAdapter studentAdapter;
    private RecentAdminAttemptsAdapter attemptsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        updateGreeting();

        studentAdapter = new RecentStudentRegAdapter(student -> {
            Intent intent = new Intent(requireContext(), StudentDetailsActivity.class);
            intent.putExtra(StudentDetailsActivity.EXTRA_STUDENT_ID, student.getId());
            startActivity(intent);
        });
        binding.rvRecentRegistrations.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentRegistrations.setAdapter(studentAdapter);

        attemptsAdapter = new RecentAdminAttemptsAdapter(attempt -> {
            if (attempt != null && attempt.getId() > 0) {
                Intent intent = new Intent(requireContext(), AdminResultReviewActivity.class);
                intent.putExtra(AdminResultReviewActivity.EXTRA_ATTEMPT_ID, attempt.getId());
                startActivity(intent);
            }
        });
        binding.rvRecentAdminAttempts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentAdminAttempts.setAdapter(attemptsAdapter);

        binding.btnRetryAdminHome.setOnClickListener(v -> loadDashboard());

        binding.btnHomeNotifications.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AdminNotificationsActivity.class));
        });

        binding.btnViewAllStudents.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToStudentsTab("ALL");
            }
        });

        binding.cardTotalStudents.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToStudentsTab("ALL");
            }
        });

        binding.cardPendingApprovals.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToStudentsTab("PENDING");
            }
        });

        binding.cardTotalTests.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToTestsTab();
            }
        });

        binding.cardPublishedTests.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToTestsTab();
            }
        });

        binding.cardTotalAttempts.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToTestsTab();
            }
        });

        binding.cardFeedback.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                // More tab has feedback & announcements
                Intent intent = new Intent(requireContext(), AdminNotificationsActivity.class);
                startActivity(intent);
            }
        });

        binding.btnAttentionAction.setOnClickListener(v -> {
            if (getActivity() instanceof AdminMainActivity) {
                ((AdminMainActivity) getActivity()).navigateToStudentsTab("PENDING");
            }
        });

        loadDashboard();
    }

    private void updateGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12) {
            greeting = "Good Morning, Admin";
        } else if (hour < 17) {
            greeting = "Good Afternoon, Admin";
        } else {
            greeting = "Good Evening, Admin";
        }
        binding.tvAdminGreeting.setText(greeting);
    }

    private void loadDashboard() {
        binding.pbAdminHomeLoading.setVisibility(View.VISIBLE);
        binding.errorViewAdminHome.setVisibility(View.GONE);
        binding.scrollAdminHome.setVisibility(View.GONE);

        adminRepository.getDashboard(new AdminRepository.ApiCallback<AdminDashboardModel>() {
            @Override
            public void onSuccess(AdminDashboardModel data, String message) {
                if (!isAdded()) return;

                binding.pbAdminHomeLoading.setVisibility(View.GONE);
                binding.errorViewAdminHome.setVisibility(View.GONE);
                binding.scrollAdminHome.setVisibility(View.VISIBLE);

                int pendingApprovals = 0;
                if (data != null && data.getStats() != null) {
                    AdminDashboardModel.DashboardStats stats = data.getStats();
                    pendingApprovals = stats.getPendingApprovals();
                    binding.tvStatTotalStudents.setText(String.valueOf(stats.getTotalStudents()));
                    binding.tvStatPendingApprovals.setText(String.valueOf(stats.getPendingApprovals()));
                    binding.tvStatTotalTests.setText(String.valueOf(stats.getTotalTests()));
                    binding.tvStatPublishedTests.setText(String.valueOf(stats.getPublishedTests()));
                    binding.tvStatTotalAttempts.setText(String.valueOf(stats.getTotalAttempts()));
                    binding.tvStatFeedback.setText(String.valueOf(stats.getUnresolvedFeedback()));
                }

                // Attention Required card dynamic state
                if (pendingApprovals > 0) {
                    binding.cardAttentionRequired.setVisibility(View.VISIBLE);
                    binding.cardAttentionRequired.setStrokeColor(getResources().getColor(com.quizora.app.R.color.status_warning));
                    binding.ivAttentionIcon.setColorFilter(getResources().getColor(com.quizora.app.R.color.status_warning));
                    binding.tvAttentionTitle.setText("Attention Required (" + pendingApprovals + ")");
                    binding.tvAttentionMessage.setText(pendingApprovals + " student registration(s) pending verification and approval.");
                    binding.btnAttentionAction.setVisibility(View.VISIBLE);
                } else {
                    binding.cardAttentionRequired.setVisibility(View.VISIBLE);
                    binding.cardAttentionRequired.setStrokeColor(getResources().getColor(com.quizora.app.R.color.status_success));
                    binding.ivAttentionIcon.setColorFilter(getResources().getColor(com.quizora.app.R.color.status_success));
                    binding.tvAttentionTitle.setText("All Caught Up");
                    binding.tvAttentionMessage.setText("No pending approvals or alerts requiring immediate action.");
                    binding.btnAttentionAction.setVisibility(View.GONE);
                }

                if (data != null && data.getRecentStudents() != null && !data.getRecentStudents().isEmpty()) {
                    studentAdapter.setItems(data.getRecentStudents());
                    binding.tvEmptyRecentRegistrations.setVisibility(View.GONE);
                    binding.rvRecentRegistrations.setVisibility(View.VISIBLE);
                } else {
                    binding.tvEmptyRecentRegistrations.setVisibility(View.VISIBLE);
                    binding.rvRecentRegistrations.setVisibility(View.GONE);
                }

                if (data != null && data.getRecentAttempts() != null && !data.getRecentAttempts().isEmpty()) {
                    attemptsAdapter.setItems(data.getRecentAttempts());
                    binding.tvEmptyRecentSubmissions.setVisibility(View.GONE);
                    binding.rvRecentAdminAttempts.setVisibility(View.VISIBLE);
                } else {
                    binding.tvEmptyRecentSubmissions.setVisibility(View.VISIBLE);
                    binding.rvRecentAdminAttempts.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;

                binding.pbAdminHomeLoading.setVisibility(View.GONE);
                binding.scrollAdminHome.setVisibility(View.GONE);
                binding.errorViewAdminHome.setVisibility(View.VISIBLE);
                binding.tvAdminHomeError.setText(message != null ? message : "Failed to load dashboard metrics.");
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboard();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
