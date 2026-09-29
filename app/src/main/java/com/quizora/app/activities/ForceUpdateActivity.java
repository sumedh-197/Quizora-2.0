package com.quizora.app.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import com.quizora.app.databinding.ActivityForceUpdateBinding;

/* loaded from: classes14.dex */
public class ForceUpdateActivity extends AppCompatActivity {
    public static final String EXTRA_RELEASE_NOTES = "extra_release_notes";
    public static final String EXTRA_UPDATE_URL = "extra_update_url";
    private ActivityForceUpdateBinding binding;
    private String updateUrl;

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityForceUpdateBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        this.updateUrl = getIntent().getStringExtra(EXTRA_UPDATE_URL);
        String releaseNotes = getIntent().getStringExtra(EXTRA_RELEASE_NOTES);
        if (releaseNotes != null && !releaseNotes.trim().isEmpty()) {
            this.binding.tvUpdateMessage.setText(releaseNotes);
        }
        this.binding.btnUpdateNow.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.ForceUpdateActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ForceUpdateActivity.this.m7382xbea97a2c(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7382xbea97a2c(View v) {
        if (this.updateUrl != null && !this.updateUrl.trim().isEmpty()) {
            Intent browserIntent = new Intent("android.intent.action.VIEW", Uri.parse(this.updateUrl));
            startActivity(browserIntent);
        }
    }

    @Override // androidx.activity.ComponentActivity, android.app.Activity
    public void onBackPressed() {
        finishAffinity();
    }
}
