package com.quizora.app.fragments.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.activities.AdminResultReviewActivity;
import com.quizora.app.adapters.AdminSubmissionAdapter;
import com.quizora.app.databinding.FragmentAdminResultsBinding;
import com.quizora.app.models.AdminAttemptModel;
import com.quizora.app.models.AdminTestAttemptsResponse;
import com.quizora.app.models.AdminTestModel;
import com.quizora.app.repository.AdminRepository;

import java.util.ArrayList;
import java.util.List;

public class AdminResultsFragment extends Fragment {

    private FragmentAdminResultsBinding binding;
    private AdminRepository adminRepository;
    private AdminSubmissionAdapter submissionAdapter;
    private final List<AdminTestModel> testsList = new ArrayList<>();
    private int selectedTestId = 0;
    private String selectedFilter = "ALL";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminResultsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adminRepository = new AdminRepository(requireContext());

        submissionAdapter = new AdminSubmissionAdapter(attempt -> {
            if (attempt != null && attempt.getAttemptId() > 0) {
                Intent intent = new Intent(requireContext(), AdminResultReviewActivity.class);
                intent.putExtra(AdminResultReviewActivity.EXTRA_ATTEMPT_ID, attempt.getAttemptId());
                startActivity(intent);
            } else {
                Toast.makeText(requireContext(), "No attempt details available to review.", Toast.LENGTH_SHORT).show();
            }
        });

        binding.rvSubmissionsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSubmissionsList.setAdapter(submissionAdapter);

        setupFilters();
        setupSearch();

        binding.btnRetryResults.setOnClickListener(v -> {
            if (selectedTestId > 0) {
                loadSubmissions(selectedTestId);
            } else {
                loadTests();
            }
        });

        loadTests();
    }

    private void setupFilters() {
        binding.chipGroupSubmissionStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipStatusCompleted) {
                selectedFilter = "COMPLETED";
            } else if (checkedId == R.id.chipStatusInProgress) {
                selectedFilter = "IN_PROGRESS";
            } else if (checkedId == R.id.chipStatusTimedOut) {
                selectedFilter = "TIMED_OUT";
            } else {
                selectedFilter = "ALL";
            }
            applyFilters();
        });
    }

    private void setupSearch() {
        binding.etSearchSubmissions.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void applyFilters() {
        String query = binding.etSearchSubmissions.getText() != null
                ? binding.etSearchSubmissions.getText().toString() : "";
        submissionAdapter.filter(selectedFilter, query);

        if (submissionAdapter.getItemCount() == 0) {
            binding.layoutEmptyResults.setVisibility(View.VISIBLE);
            binding.rvSubmissionsList.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyResults.setVisibility(View.GONE);
            binding.rvSubmissionsList.setVisibility(View.VISIBLE);
        }
    }

    private void loadTests() {
        binding.pbResultsLoading.setVisibility(View.VISIBLE);
        binding.layoutErrorResults.setVisibility(View.GONE);
        binding.layoutEmptyResults.setVisibility(View.GONE);

        adminRepository.getTests(new AdminRepository.ApiCallback<List<AdminTestModel>>() {
            @Override
            public void onSuccess(List<AdminTestModel> data, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);

                testsList.clear();
                if (data != null && !data.isEmpty()) {
                    testsList.addAll(data);

                    List<String> testTitles = new ArrayList<>();
                    for (AdminTestModel t : testsList) {
                        testTitles.add(t.getTitle() + " (" + t.getStatus() + ")");
                    }

                    ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                            requireContext(),
                            android.R.layout.simple_spinner_dropdown_item,
                            testTitles
                    );
                    binding.spinnerResultsTest.setAdapter(spinnerAdapter);

                    binding.spinnerResultsTest.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                            if (position >= 0 && position < testsList.size()) {
                                AdminTestModel selected = testsList.get(position);
                                selectedTestId = selected.getId();
                                loadSubmissions(selectedTestId);
                            }
                        }

                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {}
                    });

                    if (selectedTestId == 0 && !testsList.isEmpty()) {
                        selectedTestId = testsList.get(0).getId();
                        loadSubmissions(selectedTestId);
                    }
                } else {
                    binding.layoutEmptyResults.setVisibility(View.VISIBLE);
                    binding.tvEmptyResultsTitle.setText("No Assessments Found");
                    binding.tvEmptyResultsSubtitle.setText("Create tests to view student submissions and performance metrics.");
                }
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);
                binding.layoutErrorResults.setVisibility(View.VISIBLE);
                binding.tvResultsErrorMessage.setText(message != null ? message : "Failed to load tests list.");
            }
        });
    }

    private void loadSubmissions(int testId) {
        binding.pbResultsLoading.setVisibility(View.VISIBLE);
        binding.layoutErrorResults.setVisibility(View.GONE);
        binding.layoutEmptyResults.setVisibility(View.GONE);

        adminRepository.getTestAttempts(testId, new AdminRepository.ApiCallback<AdminTestAttemptsResponse>() {
            @Override
            public void onSuccess(AdminTestAttemptsResponse data, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);

                if (data != null && data.getTest() != null) {
                    binding.layoutTestStats.setVisibility(View.VISIBLE);
                    boolean isPublished = data.getTest().isResultPublished();
                    if (isPublished) {
                        binding.tvResultsPublishStatus.setText("Results Released");
                        binding.tvResultsPublishStatus.setBackgroundResource(R.drawable.bg_badge_success);
                        binding.tvResultsPublishStatus.setTextColor(getResources().getColor(R.color.status_success));
                    } else {
                        binding.tvResultsPublishStatus.setText("Results Hidden");
                        binding.tvResultsPublishStatus.setBackgroundResource(R.drawable.bg_badge_info);
                        binding.tvResultsPublishStatus.setTextColor(getResources().getColor(R.color.brand_primary));
                    }

                } else {
                    binding.layoutTestStats.setVisibility(View.GONE);
                }

                List<AdminAttemptModel> attempts = (data != null && data.getAttempts() != null)
                        ? data.getAttempts() : new ArrayList<>();

                int total = attempts.size();
                int completed = 0;
                for (AdminAttemptModel a : attempts) {
                    String st = a.getStatus();
                    if ("SUBMITTED".equalsIgnoreCase(st) || "TIMED_OUT".equalsIgnoreCase(st) || "COMPLETED".equalsIgnoreCase(st)) {
                        completed++;
                    }
                }
                binding.tvTotalSubmissionsCount.setText("Submissions: " + completed + " / " + total);

                submissionAdapter.setAttempts(attempts);
                applyFilters();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (!isAdded()) return;
                binding.pbResultsLoading.setVisibility(View.GONE);
                binding.layoutErrorResults.setVisibility(View.VISIBLE);
                binding.tvResultsErrorMessage.setText(message != null ? message : "Failed to load submissions.");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
