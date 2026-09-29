package com.quizora.app.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.DatePicker;
import android.widget.RadioGroup;
import android.widget.TimePicker;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.quizora.app.databinding.ActivityCreateTestBinding;
import com.quizora.app.repository.AdminRepository;
import android.content.Intent;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

/* loaded from: classes14.dex */
public class CreateTestActivity extends AppCompatActivity {
    private AdminRepository adminRepository;
    private ActivityCreateTestBinding binding;
    private Calendar endCalendar;
    private Calendar startCalendar;
    private String scheduleMode = "FIXED";
    private final TimeZone kolkataZone = TimeZone.getTimeZone("Asia/Kolkata");
    private final SimpleDateFormat displaySdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US);
    private final SimpleDateFormat apiSdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.binding = ActivityCreateTestBinding.inflate(getLayoutInflater());
        setContentView(this.binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(this.binding.getRoot(), new OnApplyWindowInsetsListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda4
            @Override // androidx.core.view.OnApplyWindowInsetsListener
            public final WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat windowInsetsCompat) {
                return CreateTestActivity.lambda$onCreate$0(view, windowInsetsCompat);
            }
        });
        this.adminRepository = new AdminRepository(this);
        this.displaySdf.setTimeZone(this.kolkataZone);
        this.apiSdf.setTimeZone(this.kolkataZone);
        this.startCalendar = Calendar.getInstance(this.kolkataZone);
        this.startCalendar.add(11, 1);
        this.startCalendar.set(12, 0);
        this.startCalendar.set(13, 0);
        this.endCalendar = Calendar.getInstance(this.kolkataZone);
        this.endCalendar.setTimeInMillis(this.startCalendar.getTimeInMillis());
        this.endCalendar.add(11, 2);
        this.binding.etCreateTestStartTime.setText(this.displaySdf.format(this.startCalendar.getTime()));
        this.binding.etCreateTestEndTime.setText(this.displaySdf.format(this.endCalendar.getTime()));
        this.binding.etCreateTestDuration.setText("60");
        this.binding.btnBackCreateTest.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CreateTestActivity.this.m7374x4c2ff673(view);
            }
        });
        this.binding.etCreateTestStartTime.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CreateTestActivity.this.m7376x2f8342b1(view);
            }
        });
        this.binding.etCreateTestEndTime.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CreateTestActivity.this.m7378x12d68eef(view);
            }
        });
        this.binding.etCreateTestDuration.addTextChangedListener(new TextWatcher() { // from class: com.quizora.app.activities.CreateTestActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                CreateTestActivity.this.updateCalculatedEndTime();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable s) {
            }
        });
        this.binding.rgScheduleMode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda8
            @Override // android.widget.RadioGroup.OnCheckedChangeListener
            public final void onCheckedChanged(RadioGroup radioGroup, int i) {
                CreateTestActivity.this.m7379x480350e(radioGroup, i);
            }
        });
        updateCalculatedEndTime();
        this.binding.btnSubmitCreateTest.setOnClickListener(new View.OnClickListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CreateTestActivity.this.m7380xf629db2d(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ WindowInsetsCompat lambda$onCreate$0(View v, WindowInsetsCompat insets) {
        Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
        v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
        return insets;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7374x4c2ff673(View v) {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7376x2f8342b1(View v) {
        showDateTimePicker(this.startCalendar, new Runnable() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                CreateTestActivity.this.m7375x3dd99c92();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7375x3dd99c92() {
        this.binding.etCreateTestStartTime.setText(this.displaySdf.format(this.startCalendar.getTime()));
        updateCalculatedEndTime();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7378x12d68eef(View v) {
        showDateTimePicker(this.endCalendar, new Runnable() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CreateTestActivity.this.m7377x212ce8d0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7377x212ce8d0() {
        this.binding.etCreateTestEndTime.setText(this.displaySdf.format(this.endCalendar.getTime()));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7379x480350e(RadioGroup group, int checkedId) {
        if (checkedId == this.binding.rbScheduleFlexible.getId()) {
            this.scheduleMode = "FLEXIBLE";
            this.binding.tilCreateTestEndTime.setVisibility(0);
            this.binding.cardCalculatedEndTime.setVisibility(8);
        } else {
            this.scheduleMode = "FIXED";
            this.binding.tilCreateTestEndTime.setVisibility(8);
            this.binding.cardCalculatedEndTime.setVisibility(0);
            updateCalculatedEndTime();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7380xf629db2d(View v) {
        attemptCreateTest();
    }

    private void showDateTimePicker(final Calendar targetCalendar, final Runnable onSelected) {
        int year = targetCalendar.get(1);
        int month = targetCalendar.get(2);
        int day = targetCalendar.get(5);
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda2
            @Override // android.app.DatePickerDialog.OnDateSetListener
            public final void onDateSet(DatePicker datePicker, int i, int i2, int i3) {
                CreateTestActivity.this.m7381x32712120(targetCalendar, onSelected, datePicker, i, i2, i3);
            }
        }, year, month, day);
        datePickerDialog.setTitle("Select Date");
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public /* synthetic */ void m7381x32712120(final Calendar targetCalendar, final Runnable onSelected, DatePicker view, int pickedYear, int pickedMonth, int pickedDay) {
        targetCalendar.set(1, pickedYear);
        targetCalendar.set(2, pickedMonth);
        targetCalendar.set(5, pickedDay);
        int hour = targetCalendar.get(11);
        int minute = targetCalendar.get(12);
        TimePickerDialog timePickerDialog = new TimePickerDialog(this, new TimePickerDialog.OnTimeSetListener() { // from class: com.quizora.app.activities.CreateTestActivity$$ExternalSyntheticLambda0
            @Override // android.app.TimePickerDialog.OnTimeSetListener
            public final void onTimeSet(TimePicker timePicker, int i, int i2) {
                CreateTestActivity.lambda$showDateTimePicker$8(targetCalendar, onSelected, timePicker, i, i2);
            }
        }, hour, minute, false);
        timePickerDialog.setTitle("Select Time (Asia/Kolkata)");
        timePickerDialog.show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$showDateTimePicker$8(Calendar targetCalendar, Runnable onSelected, TimePicker timeView, int pickedHour, int pickedMinute) {
        targetCalendar.set(11, pickedHour);
        targetCalendar.set(12, pickedMinute);
        targetCalendar.set(13, 0);
        if (onSelected != null) {
            onSelected.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCalculatedEndTime() {
        if ("FIXED".equalsIgnoreCase(this.scheduleMode)) {
            String durStr = this.binding.etCreateTestDuration.getText().toString().trim();
            int duration = 0;
            try {
                duration = Integer.parseInt(durStr);
            } catch (NumberFormatException e) {
            }
            if (duration > 0 && this.startCalendar != null) {
                long calculatedEndMillis = this.startCalendar.getTimeInMillis() + (duration * 60 * 1000);
                Calendar calEnd = Calendar.getInstance(this.kolkataZone);
                calEnd.setTimeInMillis(calculatedEndMillis);
                this.binding.tvCalculatedEndTime.setText(this.displaySdf.format(calEnd.getTime()) + " (Asia/Kolkata)");
                return;
            }
            this.binding.tvCalculatedEndTime.setText("Enter valid duration to calculate end time");
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:18:0x00c4  */
    /* JADX WARN: Removed duplicated region for block: B:21:0x00e8  */
    /* JADX WARN: Removed duplicated region for block: B:27:0x0195  */
    /* JADX WARN: Removed duplicated region for block: B:29:0x0198 A[RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:31:0x0199  */
    /* JADX WARN: Removed duplicated region for block: B:40:0x0178 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:56:0x0152  */
    /* JADX WARN: Removed duplicated region for block: B:57:0x00cd  */
    private void attemptCreateTest() {
        String title = this.binding.etCreateTestTitle.getText() != null ? this.binding.etCreateTestTitle.getText().toString().trim() : "";
        String subject = this.binding.etCreateTestSubject.getText() != null ? this.binding.etCreateTestSubject.getText().toString().trim() : "";
        String description = this.binding.etCreateTestDescription.getText() != null ? this.binding.etCreateTestDescription.getText().toString().trim() : "";
        String durationStr = this.binding.etCreateTestDuration.getText() != null ? this.binding.etCreateTestDuration.getText().toString().trim() : "";
        String negMarksStr = this.binding.etCreateTestNegativeMark.getText() != null ? this.binding.etCreateTestNegativeMark.getText().toString().trim() : "";

        if (title.isEmpty()) {
            this.binding.tilCreateTestTitle.setError("Test title is required");
            return;
        }
        this.binding.tilCreateTestTitle.setError(null);

        if (subject.isEmpty()) {
            this.binding.tilCreateTestSubject.setError("Subject name is required");
            return;
        }
        this.binding.tilCreateTestSubject.setError(null);

        int duration = 0;
        try {
            duration = Integer.parseInt(durationStr);
        } catch (NumberFormatException e) {
            duration = 0;
        }
        if (duration <= 0 || duration > 1440) {
            this.binding.tilCreateTestDuration.setError("Duration must be between 1 and 1440 minutes");
            return;
        }
        this.binding.tilCreateTestDuration.setError(null);

        double negMarks = 0.0;
        if (!negMarksStr.isEmpty()) {
            try {
                negMarks = Double.parseDouble(negMarksStr);
            } catch (NumberFormatException e) {
                this.binding.tilCreateTestNegativeMark.setError("Invalid negative marking value");
                return;
            }
        }
        this.binding.tilCreateTestNegativeMark.setError(null);

        if (this.startCalendar == null) {
            Toast.makeText(this, "Please select start date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        this.apiSdf.setTimeZone(this.kolkataZone);
        String startTime = this.apiSdf.format(this.startCalendar.getTime());
        String endTime = null;

        if ("FLEXIBLE".equalsIgnoreCase(this.scheduleMode)) {
            if (this.endCalendar == null) {
                Toast.makeText(this, "Please select end date and time for flexible schedule", Toast.LENGTH_SHORT).show();
                return;
            }
            if (this.endCalendar.getTimeInMillis() <= this.startCalendar.getTimeInMillis()) {
                this.binding.tilCreateTestEndTime.setError("End time must be after start time");
                return;
            }
            this.binding.tilCreateTestEndTime.setError(null);
            endTime = this.apiSdf.format(this.endCalendar.getTime());
        }

        String resultMode = "MANUAL";
        if (this.binding.rbResultInstant != null && this.binding.rbResultInstant.isChecked()) {
            resultMode = "INSTANT";
        }

        setLoading(true);
        this.adminRepository.createTest(title, description, subject, this.scheduleMode, startTime, endTime, duration, negMarks, resultMode, new AdminRepository.ApiCallback<Map<String, Object>>() {
            @Override
            public void onSuccess(Map<String, Object> data, String message) {
                if (CreateTestActivity.this.isFinishing()) return;
                CreateTestActivity.this.setLoading(false);
                Toast.makeText(CreateTestActivity.this, message != null ? message : "Test created successfully!", Toast.LENGTH_SHORT).show();

                int createdTestId = 0;
                if (data != null && data.containsKey("test_id")) {
                    Object idObj = data.get("test_id");
                    if (idObj instanceof Number) {
                        createdTestId = ((Number) idObj).intValue();
                    }
                }

                if (createdTestId > 0) {
                    Intent intent = new Intent(CreateTestActivity.this, TestDetailsActivity.class);
                    intent.putExtra(AdminTestPreviewActivity.EXTRA_TEST_ID, createdTestId);
                    CreateTestActivity.this.startActivity(intent);
                }
                CreateTestActivity.this.finish();
            }

            @Override
            public void onError(String errorCode, String message) {
                if (CreateTestActivity.this.isFinishing()) return;
                CreateTestActivity.this.setLoading(false);
                Toast.makeText(CreateTestActivity.this, "Failed to create test: " + message, Toast.LENGTH_LONG).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLoading(boolean loading) {
        this.binding.pbCreateTestLoading.setVisibility(loading ? 0 : 8);
        this.binding.btnSubmitCreateTest.setEnabled(!loading);
    }
}
