package com.quizora.app.utils;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.quizora.app.R;

public class PinAuthDialog {

    public interface OnPinConfirmedListener {
        void onPinConfirmed(String pin);
    }

    public static void show(Context context, String actionSummary, String actionDetails, OnPinConfirmedListener listener) {
        LayoutInflater inflater = LayoutInflater.from(context);
        View dialogView = inflater.inflate(R.layout.dialog_pin_authorization, null, false);

        TextView tvSummary = dialogView.findViewById(R.id.tvPinActionSummary);
        TextView tvDetails = dialogView.findViewById(R.id.tvPinActionDetails);
        TextInputLayout tilPin = dialogView.findViewById(R.id.tilAuthPin);
        TextInputEditText etPin = dialogView.findViewById(R.id.etAuthPin);
        TextView tvError = dialogView.findViewById(R.id.tvAuthPinError);

        tvSummary.setText(actionSummary != null ? actionSummary : "Sensitive Action");
        tvDetails.setText(actionDetails != null ? actionDetails : "Security authorization required");

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(dialogView)
                .setPositiveButton("Verify & Authorize", null)
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .create();

        dialog.setOnShowListener(di -> {
            Button positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveBtn.setEnabled(false);

            etPin.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    boolean isValid = s != null && s.toString().trim().length() == 4;
                    positiveBtn.setEnabled(isValid);
                    if (isValid) {
                        tvError.setVisibility(View.GONE);
                        tilPin.setError(null);
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });

            positiveBtn.setOnClickListener(v -> {
                String pin = etPin.getText() != null ? etPin.getText().toString().trim() : "";
                if (pin.length() != 4) {
                    tilPin.setError("Enter 4-digit security PIN");
                    return;
                }
                dialog.dismiss();
                if (listener != null) {
                    listener.onPinConfirmed(pin);
                }
            });
        });

        dialog.show();
    }
}
