package com.quizora.app.fragments.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.quizora.app.R;
import com.quizora.app.activities.AuthActivity;
import com.quizora.app.databinding.FragmentAccountStatusBinding;
import com.quizora.app.session.SessionManager;

public class AccountStatusFragment extends Fragment {

    private static final String ARG_STATUS = "arg_status";
    private static final String ARG_MESSAGE = "arg_message";

    private FragmentAccountStatusBinding binding;
    private String status;
    private String message;

    public static AccountStatusFragment newInstance(String status, String message) {
        AccountStatusFragment fragment = new AccountStatusFragment();
        Bundle args = new Bundle();
        args.putString(ARG_STATUS, status);
        args.putString(ARG_MESSAGE, message);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAccountStatusBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            status = getArguments().getString(ARG_STATUS);
            message = getArguments().getString(ARG_MESSAGE);
        }

        if ("REJECTED".equalsIgnoreCase(status)) {
            binding.tvStatusTitle.setText(R.string.status_rejected_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));
            binding.tvStatusMessage.setText(message != null && !message.isEmpty() ? message :
                    "Your registration has been rejected by the administrator. Please contact your institution.");
        } else if ("INACTIVE".equalsIgnoreCase(status)) {
            binding.tvStatusTitle.setText(R.string.status_inactive_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_danger));
            binding.tvStatusMessage.setText(R.string.status_inactive_desc);
        } else {
            // Default: PENDING
            binding.tvStatusTitle.setText(R.string.status_pending_title);
            binding.tvStatusTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
            binding.tvStatusMessage.setText(R.string.status_pending_desc);
        }

        binding.btnRefreshStatus.setOnClickListener(v -> {
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });

        binding.btnLogout.setOnClickListener(v -> {
            SessionManager.getInstance(requireContext()).clearSession();
            if (getActivity() instanceof AuthActivity) {
                ((AuthActivity) getActivity()).showLogin();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
