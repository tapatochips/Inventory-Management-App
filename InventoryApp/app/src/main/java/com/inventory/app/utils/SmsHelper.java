package com.inventory.app.utils;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.inventory.app.database.DatabaseHelper;
import com.inventory.app.models.InventoryItem;
import com.inventory.app.models.User;

import java.util.ArrayList;
import java.util.List;

public class SmsHelper {

    private static final String TAG = "SmsHelper";
    public static final int SMS_PERMISSION_REQUEST_CODE = 100;

    public static boolean hasSmsPermission(Context context) {
        int permissionStatus = ContextCompat.checkSelfPermission(
                context, Manifest.permission.SEND_SMS);
        
        boolean hasPermission = (permissionStatus == PackageManager.PERMISSION_GRANTED);
        Log.d(TAG, "SMS permission check: " + (hasPermission ? "GRANTED" : "DENIED"));
        
        return hasPermission;
    }

    public static void requestSmsPermission(Activity activity) {
        Log.d(TAG, "Requesting SMS permission from user");
        
        ActivityCompat.requestPermissions(
                activity,
                new String[]{Manifest.permission.SEND_SMS},
                SMS_PERMISSION_REQUEST_CODE
        );
    }

    public static boolean shouldShowPermissionRationale(Activity activity) {
        return ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.SEND_SMS);
    }

    public static boolean sendSms(Context context, String phoneNumber, String message) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            Log.e(TAG, "Cannot send SMS: phone number is empty");
            return false;
        }
        
        if (message == null || message.trim().isEmpty()) {
            Log.e(TAG, "Cannot send SMS: message is empty");
            return false;
        }
        
        if (!hasSmsPermission(context)) {
            Log.e(TAG, "Cannot send SMS: permission not granted");
            return false;
        }
        
        try {
            SmsManager smsManager = SmsManager.getDefault();
            
            if (message.length() > 160) {
                ArrayList<String> messageParts = smsManager.divideMessage(message);
                smsManager.sendMultipartTextMessage(
                        phoneNumber, 
                        null, 
                        messageParts, 
                        null, 
                        null
                );
                Log.d(TAG, "Sent multipart SMS (" + messageParts.size() + " parts) to " + phoneNumber);
            } else {
                smsManager.sendTextMessage(
                        phoneNumber, 
                        null, 
                        message, 
                        null, 
                        null
                );
                Log.d(TAG, "Sent SMS to " + phoneNumber);
            }
            
            return true;
            
        } catch (Exception e) {
            Log.e(TAG, "Failed to send SMS: " + e.getMessage(), e);
            return false;
        }
    }

    public static boolean sendTestNotification(Context context, String phoneNumber) {
        String message = "This is a Test Notification from Inventory Manager. " +
                "SMS alerts are working correctly!";
        
        return sendSms(context, phoneNumber, message);
    }

    public static boolean sendLowStockAlert(Context context, String phoneNumber, 
                                            InventoryItem item) {
        String message = String.format(
                "⚠️ LOW STOCK ALERT\n\n" +
                "Item: %s\n" +
                "Current Qty: %d\n" +
                "Threshold: %d\n\n" +
                "Please restock soon!",
                item.getName(),
                item.getQuantity(),
                item.getLowStockThreshold()
        );
        
        return sendSms(context, phoneNumber, message);
    }

    public static boolean sendLowStockSummary(Context context, String phoneNumber,
                                              List<InventoryItem> lowStockItems) {
        if (lowStockItems == null || lowStockItems.isEmpty()) {
            Log.d(TAG, "No low stock items to report");
            return false;
        }
        
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append("⚠️ LOW STOCK SUMMARY\n\n");
        messageBuilder.append(lowStockItems.size()).append(" item(s) need restocking:\n\n");
        
        int count = Math.min(lowStockItems.size(), 5);
        for (int i = 0; i < count; i++) {
            InventoryItem item = lowStockItems.get(i);
            messageBuilder.append("• ").append(item.getName())
                    .append(" (").append(item.getQuantity()).append(" left)\n");
        }
        
        if (lowStockItems.size() > 5) {
            messageBuilder.append("\n...and ").append(lowStockItems.size() - 5).append(" more");
        }
        
        return sendSms(context, phoneNumber, messageBuilder.toString());
    }

    public static boolean sendEventReminder(Context context, String phoneNumber,
                                            String eventName, String eventDate) {
        String message = String.format(
                "📅 EVENT REMINDER\n\n" +
                "Event: %s\n" +
                "Date: %s\n\n" +
                "Don't forget to prepare!",
                eventName,
                eventDate
        );
        
        return sendSms(context, phoneNumber, message);
    }

    public static void checkAndNotifyLowStock(Context context, long userId) {
        Log.d(TAG, "Checking low stock for user " + userId);
        
        if (!hasSmsPermission(context)) {
            Log.d(TAG, "SMS permission not granted - skipping notifications");
            return;
        }
        
        DatabaseHelper db = DatabaseHelper.getInstance(context);
        
        User user = db.getUserById(userId);
        if (user == null) {
            Log.e(TAG, "User not found: " + userId);
            return;
        }
        
        if (!user.isSmsEnabled()) {
            Log.d(TAG, "User has SMS notifications disabled");
            return;
        }
        
        if (!user.isLowStockAlertsEnabled()) {
            Log.d(TAG, "User has low stock alerts disabled");
            return;
        }
        
        if (!user.hasPhoneNumber()) {
            Log.d(TAG, "User has no phone number configured");
            return;
        }
        
        List<InventoryItem> lowStockItems = db.getLowStockItems(userId);
        
        if (lowStockItems.isEmpty()) {
            Log.d(TAG, "No low stock items found");
            return;
        }
        
        Log.d(TAG, "Sending low stock notification for " + lowStockItems.size() + " items");
        
        if (lowStockItems.size() == 1) {
            sendLowStockAlert(context, user.getPhoneNumber(), lowStockItems.get(0));
        } else {
            sendLowStockSummary(context, user.getPhoneNumber(), lowStockItems);
        }
    }
}