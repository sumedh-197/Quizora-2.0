package com.quizora.app.fragments.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.activities.StudentMainActivity;
import com.quizora.app.activities.TestAttemptActivity;
import com.quizora.app.activities.TestResultActivity;
import com.quizora.app.adapters.RecentAttemptsAdapter;
import com.quizora.app.databinding.FragmentStudentHomeBinding;
import com.quizora.app.models.StudentDashboardModel;
import com.quizora.app.repository.StudentRepository;

import java.util.Calendar;

public class StudentHomeFragment extends Fragment {

    private FragmentStudentHomeBinding binding;
    private StudentRepository studentRepository;
    private RecentAttemptsAdapter recentAdapter;
    private boolean isFirstResume = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        studentRepository = new StudentRepository(requireContext());

        recentAdapter = new RecentAttemptsAdapter(item -> {
            Intent intent = new Intent(requireContext(), TestResultActivity.class);
            intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, item.getAttemptId());
            intent.putExtra(TestResultActivity.EXTRA_TEST_ID, item.getTestId());
            startActivity(intent);
        });

        binding.rvRecentAttempts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentAttempts.setAdapter(recentAdapter);

        binding.cardAvailableTests.setOnClickListener(v -> {
            if (getActivity() instanceof StudentMainActivity) {
                ((StudentMainActivity) getActivity()).navigateToTab(R.id.nav_student_tests);
            }
        });

        binding.cardCompletedTests.setOnClickListener(v -> {
            if (getActivity() instanceof StudentMainActivity) {
                ((StudentMainActivity) getActivity()).navigateToTab(R.id.nav_student_history);
            }
        });

        binding.btnRetryHome.setOnClickListener(v -> loadDashboard());

        isFirstResume = true;
        loadDashboard();
    }

    private void loadDashboard() {
        if (binding == null) return;
        binding.pbHomeLoading.setVisibility(View.VISIBLE);
        binding.errorViewHome.setVisibility(View.GONE);
        binding.scrollHomeContent.setVisibility(View.GONE);

        studentRepository.getDashboard(new StudentRepository.ApiCallback<StudentDashboardModel>() {
            @Override
            public void onSuccess(StudentDashboardModel data, String message) {
                if (!isAdded() || binding == null) return;

                binding.pbHomeLoading.setVisibility(View.GONE);
                binding.errorViewHome.setVisibility(View.GONE);
                binding.scrollHomeContent.setVisibility(View.VISIBLE);

                if (data.getStudent() != null) {
                    int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                    String greeting;
                    if (hour < 12) {
                        greeting = "Good morning";
                    } else if (hour < 17) {
                        greeting = "Good afternoon";
                    } else {
                        greeting = "Good evening";
                    }
                    String rawName = data.getStudent().getName();
                    String firstName = (rawName != null && !rawName.trim().isEmpty()) ? rawName.trim().split("\\s+")[0] : "Student";
                    binding.tvStudentGreeting.setText(greeting + ", " + firstName);
                    binding.tvStudentClass.setText("Class: " + data.getStudent().getClassName());
                }

                if (data.getStats() != null) {
                    binding.tvAvailableCount.setText(String.valueOf(data.getStats().getAvailableTestsCount()));
                    binding.tvCompletedCount.setText(String.valueOf(data.getStats().getCompletedTestsCount()));

                    if (getActivity() instanceof StudentMainActivity) {
                        ((StudentMainActivity) getActivity()).updateNotificationBadge(data.getStats().getUnreadNotifications());
                    }
                }

                if (data.getActiveTest() != null && data.getActiveTest().getAttemptId() > 0) {
                    StudentDashboardModel.ActiveAttempt active = data.getActiveTest();
                    binding.tvActiveTestTitle.setText(active.getTitle() + " (" + active.getSubject() + ")");
                    binding.tvActiveDeadline.setText("Server Deadline: " + active.getServerDeadline());
                    binding.btnResumeActiveTest.setOnClickListener(v -> {
                        Intent intent = new Intent(requireContext(), TestAttemptActivity.class);
                        intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, active.getTestId());
                        intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, active.getTitle());
                        startActivity(intent);
                    });
                    binding.cardActiveTest.setVisibility(View.VISIBLE);
                } else {
                    binding.cardActiveTest.setVisibility(View.GONE);
                }

                if (data.getRecentAttempts() != null && !data.getRecentAttempts().isEmpty()) {
                    recentAdapter.setItems(data.getRecentAttempts());
                    binding.rvRecentAttempts.setVisibility(View.VISIBLE);
                    binding.tvEmptyRecent.setVisibility(View.GONE);
                } else {
                    recentAdapter.setItems(null);
                    binding.rvRecentAttempts.setVisibility(View.GONE);
                    binding.tvEmptyRecent.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded() || binding == null) return;

                binding.pbHomeLoading.setVisibility(View.GONE);
                binding.scrollHomeContent.setVisibility(View.GONE);
                binding.errorViewHome.setVisibility(View.VISIBLE);
                binding.tvHomeErrorMessage.setText(message != null ? message : "Failed to load dashboard.");
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Prevent duplicate network request on initial screen entry where onViewCreated() just executed loadDashboard()
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadDashboard();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
