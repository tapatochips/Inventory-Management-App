package com.inventory.app.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.inventory.app.R;
import com.inventory.app.database.DatabaseHelper;
import com.inventory.app.models.User;
import com.inventory.app.utils.SessionManager;
import com.inventory.app.utils.SmsHelper;

public class SmsSettingsActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private ImageView ivPermissionIcon;
    private TextView tvPermissionStatus;
    private ImageView ivStatusIndicator;
    private MaterialButton btnRequestPermission;
    
    private SwitchMaterial switchLowStock;
    private SwitchMaterial switchEvents;
    
    private TextInputEditText etPhoneNumber;
    private MaterialButton btnSavePhone;
    private MaterialButton btnTestSms;

    private DatabaseHelper databaseHelper;
    private long currentUserId;
    private User currentUser;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    isGranted -> {
                        if (isGranted) {
                            onPermissionGranted();
                        } else {
                            onPermissionDenied();
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms_settings);

        currentUserId = SessionManager.getCurrentUserId(this);
        databaseHelper = DatabaseHelper.getInstance(this);
        
        loadUserData();

        initializeViews();
        setupToolbar();
        setupClickListeners();
        updatePermissionUI();
        populateUserPreferences();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionUI();
    }

    private void loadUserData() {
        currentUser = databaseHelper.getUserById(currentUserId);
        if (currentUser == null) {
            Toast.makeText(this, "Error loading user data", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        ivPermissionIcon = findViewById(R.id.ivPermissionIcon);
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus);
        ivStatusIndicator = findViewById(R.id.ivStatusIndicator);
        btnRequestPermission = findViewById(R.id.btnRequestPermission);
        
        switchLowStock = findViewById(R.id.switchLowStock);
        switchEvents = findViewById(R.id.switchEvents);
        
        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        btnSavePhone = findViewById(R.id.btnSavePhone);
        btnTestSms = findViewById(R.id.btnTestSms);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void populateUserPreferences() {
        if (currentUser == null) return;
        
        if (currentUser.hasPhoneNumber()) {
            etPhoneNumber.setText(currentUser.getPhoneNumber());
        }
        
        switchLowStock.setChecked(currentUser.isLowStockAlertsEnabled());
        switchEvents.setChecked(currentUser.isEventAlertsEnabled());
    }

    private void setupClickListeners() {
        btnRequestPermission.setOnClickListener(v -> requestSmsPermission());
        btnSavePhone.setOnClickListener(v -> savePhoneNumber());
        btnTestSms.setOnClickListener(v -> sendTestSms());
        
        switchLowStock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationPreferences();
        });
        
        switchEvents.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationPreferences();
        });
    }

    private boolean hasSmsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestSmsPermission() {
        if (hasSmsPermission()) {
            onPermissionGranted();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.SEND_SMS);
        }
    }

    private void onPermissionGranted() {
        currentUser.setSmsEnabled(true);
        saveNotificationPreferences();
        updatePermissionUI();
        Toast.makeText(this, R.string.permission_granted_message, Toast.LENGTH_SHORT).show();
    }

    private void onPermissionDenied() {
        currentUser.setSmsEnabled(false);
        saveNotificationPreferences();
        updatePermissionUI();
        Toast.makeText(this, R.string.permission_denied_message, Toast.LENGTH_LONG).show();
    }

    private void updatePermissionUI() {
        if (hasSmsPermission()) {
            tvPermissionStatus.setText(R.string.permission_granted);
            tvPermissionStatus.setTextColor(ContextCompat.getColor(this, R.color.success));
            
            ivStatusIndicator.setImageResource(R.drawable.ic_check_circle);
            ivStatusIndicator.setColorFilter(ContextCompat.getColor(this, R.color.success));
            
            btnRequestPermission.setText("Permission Granted");
            btnRequestPermission.setEnabled(false);
            
            enableNotificationControls(true);
            
        } else {
            tvPermissionStatus.setText(R.string.permission_not_granted);
            tvPermissionStatus.setTextColor(ContextCompat.getColor(this, R.color.warning));
            
            ivStatusIndicator.setImageResource(R.drawable.ic_warning);
            ivStatusIndicator.setColorFilter(ContextCompat.getColor(this, R.color.warning));
            
            btnRequestPermission.setText(R.string.grant_permission);
            btnRequestPermission.setEnabled(true);
            
            enableNotificationControls(false);
        }
    }

    private void enableNotificationControls(boolean enabled) {
        switchLowStock.setEnabled(enabled);
        switchEvents.setEnabled(enabled);
        btnTestSms.setEnabled(enabled);
        
        float alpha = enabled ? 1.0f : 0.5f;
        switchLowStock.setAlpha(alpha);
        switchEvents.setAlpha(alpha);
    }

    private void savePhoneNumber() {
        String phoneNumber = getPhoneNumber();
        
        if (phoneNumber.isEmpty()) {
            Toast.makeText(this, R.string.enter_phone_number, Toast.LENGTH_SHORT).show();
            return;
        }
        
        currentUser.setPhoneNumber(phoneNumber);
        saveNotificationPreferences();
        
        Toast.makeText(this, R.string.phone_saved, Toast.LENGTH_SHORT).show();
    }

    private void saveNotificationPreferences() {
        if (currentUser == null) return;
        
        String phoneNumber = getPhoneNumber();
        boolean smsEnabled = hasSmsPermission();
        boolean lowStockAlerts = switchLowStock.isChecked();
        boolean eventAlerts = switchEvents.isChecked();
        
        boolean success = databaseHelper.updateUserSmsPreferences(
                currentUserId,
                phoneNumber,
                smsEnabled,
                lowStockAlerts,
                eventAlerts,
                false
        );
        
        if (success) {
            currentUser.setPhoneNumber(phoneNumber);
            currentUser.setSmsEnabled(smsEnabled);
            currentUser.setLowStockAlertsEnabled(lowStockAlerts);
            currentUser.setEventAlertsEnabled(eventAlerts);
            currentUser.setGoalAlertsEnabled(false);
        }
    }

    private void sendTestSms() {
        if (!hasSmsPermission()) {
            Toast.makeText(this, R.string.test_notification_failed, Toast.LENGTH_SHORT).show();
            requestSmsPermission();
            return;
        }
        
        String phoneNumber = getPhoneNumber();
        
        if (phoneNumber.isEmpty()) {
            Toast.makeText(this, R.string.enter_phone_number, Toast.LENGTH_SHORT).show();
            return;
        }
        
        boolean success = SmsHelper.sendTestNotification(this, phoneNumber);
        
        if (success) {
            Toast.makeText(this, R.string.test_notification_sent, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.test_notification_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private String getPhoneNumber() {
        if (etPhoneNumber.getText() != null) {
            return etPhoneNumber.getText().toString().trim();
        }
        return "";
    }
}
