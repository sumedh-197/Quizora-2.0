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

import com.quizora.app.activities.TestResultActivity;
import com.quizora.app.adapters.StudentHistoryAdapter;
import com.quizora.app.databinding.FragmentStudentHistoryBinding;
import com.quizora.app.models.HistoryAttemptModel;
import com.quizora.app.repository.StudentRepository;

import android.text.Editable;
import android.text.TextWatcher;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class StudentHistoryFragment extends Fragment {

    private FragmentStudentHistoryBinding binding;
    private StudentRepository studentRepository;
    private StudentHistoryAdapter historyAdapter;
    private final List<HistoryAttemptModel> allHistoryList = new ArrayList<>();
    private String currentSearchQuery = "";
    private boolean isFirstResume = true;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStudentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        studentRepository = new StudentRepository(requireContext());

        historyAdapter = new StudentHistoryAdapter(item -> {
            Intent intent = new Intent(requireContext(), TestResultActivity.class);
            intent.putExtra(TestResultActivity.EXTRA_ATTEMPT_ID, item.getAttemptId());
            intent.putExtra(TestResultActivity.EXTRA_TEST_ID, item.getTestId());
            startActivity(intent);
        });

        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(historyAdapter);

        // Clear Search buttons
        binding.btnClearSearchHistory.setOnClickListener(v -> binding.etSearchHistory.setText(""));
        binding.btnHistoryClearSearch.setOnClickListener(v -> binding.etSearchHistory.setText(""));

        // Search text watcher
        binding.etSearchHistory.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString().trim() : "";
                if (binding != null) {
                    binding.btnClearSearchHistory.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                }
                applyFilterAndSearch();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnRetryHistory.setOnClickListener(v -> loadHistory());

        isFirstResume = true;
        loadHistory();
    }

    private boolean isLoading = false;

    private void loadHistory() {
        if (binding == null || isLoading) return;
        isLoading = true;
        binding.pbHistoryLoading.setVisibility(View.VISIBLE);
        binding.errorViewHistory.setVisibility(View.GONE);
        binding.emptyViewHistory.setVisibility(View.GONE);
        binding.emptySearchViewHistory.setVisibility(View.GONE);
        binding.rvHistory.setVisibility(View.GONE);

        studentRepository.getHistory(new StudentRepository.ApiCallback<List<HistoryAttemptModel>>() {
            @Override
            public void onSuccess(List<HistoryAttemptModel> data, String message) {
                isLoading = false;
                if (!isAdded() || binding == null) return;

                binding.pbHistoryLoading.setVisibility(View.GONE);
                binding.errorViewHistory.setVisibility(View.GONE);

                allHistoryList.clear();
                if (data != null && !data.isEmpty()) {
                    Collections.sort(data, (h1, h2) -> {
                        String s1 = h1.getSubmissionTime() != null ? h1.getSubmissionTime() : "";
                        String s2 = h2.getSubmissionTime() != null ? h2.getSubmissionTime() : "";
                        int cmp = s2.compareTo(s1);
                        if (cmp != 0) return cmp;
                        return Integer.compare(h2.getAttemptId(), h1.getAttemptId());
                    });
                    allHistoryList.addAll(data);
                }
                applyFilterAndSearch();
            }

            @Override
            public void onError(String errorCode, String message) {
                isLoading = false;
                if (!isAdded() || binding == null) return;

                binding.pbHistoryLoading.setVisibility(View.GONE);
                binding.rvHistory.setVisibility(View.GONE);
                binding.emptyViewHistory.setVisibility(View.GONE);
                binding.emptySearchViewHistory.setVisibility(View.GONE);
                binding.errorViewHistory.setVisibility(View.VISIBLE);
                binding.tvHistoryErrorMessage.setText(message != null ? message : "Failed to load history.");
            }
        });
    }

    private void applyFilterAndSearch() {
        if (binding == null) return;

        if (allHistoryList.isEmpty()) {
            historyAdapter.setItems(null);
            binding.rvHistory.setVisibility(View.GONE);
            binding.emptySearchViewHistory.setVisibility(View.GONE);
            binding.emptyViewHistory.setVisibility(View.VISIBLE);
            return;
        }

        if (currentSearchQuery.isEmpty()) {
            historyAdapter.setItems(allHistoryList);
            binding.rvHistory.setVisibility(View.VISIBLE);
            binding.emptySearchViewHistory.setVisibility(View.GONE);
            binding.emptyViewHistory.setVisibility(View.GONE);
            return;
        }

        String lowerQuery = currentSearchQuery.toLowerCase(Locale.US);
        List<HistoryAttemptModel> filtered = new ArrayList<>();
        for (HistoryAttemptModel item : allHistoryList) {
            boolean matches = false;
            if (item.getTitle() != null && item.getTitle().toLowerCase(Locale.US).contains(lowerQuery)) {
                matches = true;
            }
            if (item.getSubject() != null && item.getSubject().toLowerCase(Locale.US).contains(lowerQuery)) {
                matches = true;
            }
            if (matches) {
                filtered.add(item);
            }
        }

        if (filtered.isEmpty()) {
            historyAdapter.setItems(null);
            binding.rvHistory.setVisibility(View.GONE);
            binding.emptyViewHistory.setVisibility(View.GONE);
            binding.emptySearchViewHistory.setVisibility(View.VISIBLE);
            binding.tvEmptySearchQuery.setText("No completed assessments match \"" + currentSearchQuery + "\".");
        } else {
            historyAdapter.setItems(filtered);
            binding.rvHistory.setVisibility(View.VISIBLE);
            binding.emptySearchViewHistory.setVisibility(View.GONE);
            binding.emptyViewHistory.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isFirstResume) {
            isFirstResume = false;
        } else {
            loadHistory();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
