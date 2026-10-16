package com.quizora.app.fragments.student;

import android.content.Intent;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.quizora.app.R;
import com.quizora.app.activities.TestAttemptActivity;
import com.quizora.app.activities.TestInstructionsActivity;
import com.quizora.app.activities.TestResultActivity;
import com.quizora.app.adapters.StudentTestsAdapter;
import com.quizora.app.databinding.FragmentStudentTestsBinding;
import com.quizora.app.models.TestModel;
import com.quizora.app.repository.StudentRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StudentTestsFragment extends Fragment {

    private FragmentStudentTestsBinding binding;
    private StudentRepository studentRepository;
    private StudentTestsAdapter testsAdapter;
    private final List<TestModel> allMasterTests = new ArrayList<>();
    private String currentSearchQuery = "";
    private int currentFilterId = R.id.chipFilterAll;
    private boolean isFirstResume = true;
    private boolean isLoading = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentTestsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        studentRepository = new StudentRepository(requireContext());

        testsAdapter = new StudentTestsAdapter(test -> {
            if (test.isHasAttempt()) {
                if ("IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus()) || test.isCanResume()) {
                    // Resume active test attempt
                    Intent intent = new Intent(requireContext(), TestAttemptActivity.class);
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_ID, test.getId());
                    intent.putExtra(TestAttemptActivity.EXTRA_TEST_TITLE, test.getTitle());
                    startActivity(intent);
                } else {
                    // Completed / Submitted test -> Open results
                    Intent intent = new Intent(requireContext(), TestResultActivity.class);
                    if (test.getAttemptId() != null) {
                        intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, test.getAttemptId());
                    }
                    intent.putExtra(TestResultActivity.EXTRA_TEST_ID, test.getId());
                    startActivity(intent);
                }
            } else {
                // Open test instructions/details (Available, Upcoming, or Window Closed)
                Intent intent = new Intent(requireContext(), TestInstructionsActivity.class);
                intent.putExtra(TestInstructionsActivity.EXTRA_TEST_ID, test.getId());
                startActivity(intent);
            }
        });

        binding.rvTests.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTests.setAdapter(testsAdapter);

        // Clear Search Button
        binding.btnClearSearch.setOnClickListener(v -> binding.etSearchTests.setText(""));

        // Search Input Listener
        binding.etSearchTests.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString().trim() : "";
                if (binding != null) {
                    binding.btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                }
                applyFilterAndSearch();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Filter Chips Listener
        binding.chipGroupTestFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == View.NO_ID) {
                binding.chipFilterAll.setChecked(true);
                currentFilterId = R.id.chipFilterAll;
            } else {
                currentFilterId = checkedId;
            }
            applyFilterAndSearch();
        });

        binding.btnRetryTests.setOnClickListener(v -> loadTests());

        isFirstResume = true;
        loadTests();
    }

    private void loadTests() {
        if (binding == null || isLoading) return;
        isLoading = true;
        binding.pbTestsLoading.setVisibility(View.VISIBLE);
        binding.errorViewTests.setVisibility(View.GONE);
        binding.emptyViewTests.setVisibility(View.GONE);

        studentRepository.getTests(new StudentRepository.ApiCallback<Map<String, List<TestModel>>>() {
            @Override
            public void onSuccess(Map<String, List<TestModel>> data, String message) {
                isLoading = false;
                if (!isAdded() || binding == null) return;

                binding.pbTestsLoading.setVisibility(View.GONE);
                binding.errorViewTests.setVisibility(View.GONE);

                allMasterTests.clear();
                if (data != null) {
                    List<TestModel> available = data.get("available_tests");
                    List<TestModel> completed = data.get("completed_tests");
                    if (available != null) allMasterTests.addAll(available);
                    if (completed != null) allMasterTests.addAll(completed);
                }

                // Deterministic chronological sorting by schedule start_time (descending), secondary key id
                Collections.sort(allMasterTests, (t1, t2) -> {
                    String s1 = t1.getStartTime() != null ? t1.getStartTime() : "";
                    String s2 = t2.getStartTime() != null ? t2.getStartTime() : "";
                    int cmp = s2.compareTo(s1);
                    if (cmp != 0) return cmp;
                    return Integer.compare(t2.getId(), t1.getId());
                });

                applyFilterAndSearch();
            }

            @Override
            public void onError(String errorCode, String message) {
                isLoading = false;
                if (!isAdded() || binding == null) return;

                binding.pbTestsLoading.setVisibility(View.GONE);
                binding.rvTests.setVisibility(View.GONE);
                binding.emptyViewTests.setVisibility(View.GONE);
                binding.errorViewTests.setVisibility(View.VISIBLE);
                binding.tvTestsErrorMessage.setText(message != null ? message : "Failed to load assessments.");
            }
        });
    }

    private void applyFilterAndSearch() {
        if (binding == null) return;

        List<TestModel> filtered = new ArrayList<>();
        String query = currentSearchQuery.toLowerCase(Locale.US);

        for (TestModel test : allMasterTests) {
            // Category Chip Filter
            boolean matchesFilter = false;
            if (currentFilterId == R.id.chipFilterAll) {
                matchesFilter = true;
            } else if (currentFilterId == R.id.chipFilterAvailable) {
                matchesFilter = test.isCanStart() || test.isCanResume()
                        || (!test.isUpcoming() && !test.isExpired() && !test.isHasAttempt())
                        || (test.isHasAttempt() && "IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus()));
            } else if (currentFilterId == R.id.chipFilterUpcoming) {
                matchesFilter = test.isUpcoming();
            } else if (currentFilterId == R.id.chipFilterCompleted) {
                matchesFilter = (test.isHasAttempt() && !"IN_PROGRESS".equalsIgnoreCase(test.getAttemptStatus()))
                        || test.isExpired();
            }

            if (!matchesFilter) {
                continue;
            }

            // Search Query Filter
            if (!query.isEmpty()) {
                String title = test.getTitle() != null ? test.getTitle().toLowerCase(Locale.US) : "";
                String subject = test.getSubject() != null ? test.getSubject().toLowerCase(Locale.US) : "";
                if (!title.contains(query) && !subject.contains(query)) {
                    continue;
                }
            }

            filtered.add(test);
        }

        // For Upcoming filter: sort chronologically ascending (earliest upcoming test first)
        if (currentFilterId == R.id.chipFilterUpcoming) {
            Collections.sort(filtered, (t1, t2) -> {
                String s1 = t1.getStartTime() != null ? t1.getStartTime() : "";
                String s2 = t2.getStartTime() != null ? t2.getStartTime() : "";
                int cmp = s1.compareTo(s2);
                if (cmp != 0) return cmp;
                return Integer.compare(t1.getId(), t2.getId());
            });
        }

        if (filtered.isEmpty()) {
            binding.rvTests.setVisibility(View.GONE);
            binding.emptyViewTests.setVisibility(View.VISIBLE);
            if (!query.isEmpty()) {
                binding.tvEmptyTitle.setText("No Matching Assessments");
                binding.tvEmptySubtitle.setText("No assessments found matching \"" + currentSearchQuery + "\".");
            } else {
                binding.tvEmptyTitle.setText("No Assessments Found");
                binding.tvEmptySubtitle.setText("No assessments in this category.");
            }
        } else {
            Parcelable scrollState = null;
            if (binding.rvTests.getLayoutManager() != null) {
                scrollState = binding.rvTests.getLayoutManager().onSaveInstanceState();
            }
            testsAdapter.setItems(filtered);
            if (scrollState != null && binding.rvTests.getLayoutManager() != null) {
                binding.rvTests.getLayoutManager().onRestoreInstanceState(scrollState);
            }
            binding.emptyViewTests.setVisibility(View.GONE);
            binding.rvTests.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadTests();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
