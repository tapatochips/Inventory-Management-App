package com.inventory.app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.inventory.app.models.InventoryItem;
import com.inventory.app.models.User;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseHelper.java - SQLite database manager for the Inventory App.
 * 
 * This class handles all database operations including:
 * - Database creation and version management
 * - User authentication (login/registration)
 * - CRUD operations for inventory items
 * - User preference management
 * @author Daniel Richmond
 * @version 2.0
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    // ==================== Constants ====================
    
    /** Tag for logging - helps filter log messages in Logcat */
    private static final String TAG = "DatabaseHelper";

    /** Database file name, stored in app's private directory */
    private static final String DATABASE_NAME = "inventory_manager.db";
    
    /** 
     * Database version, increment this when schema changes
     * onUpgrade() will be called when version increases
     */
    private static final int DATABASE_VERSION = 1;

    // ==================== Table Names ====================
    
    /** Users table,  stores authentication and preferences */
    private static final String TABLE_USERS = "users";
    
    /** Inventory items table, stores inventory data */
    private static final String TABLE_INVENTORY = "inventory_items";

    // ==================== Users Table Columns ====================
    
    private static final String COL_USER_ID = "id";
    private static final String COL_USER_USERNAME = "username";
    private static final String COL_USER_PASSWORD = "password_hash";
    private static final String COL_USER_PHONE = "phone_number";
    private static final String COL_USER_SMS_ENABLED = "sms_enabled";
    private static final String COL_USER_LOW_STOCK_ALERTS = "low_stock_alerts";
    private static final String COL_USER_EVENT_ALERTS = "event_alerts";
    private static final String COL_USER_GOAL_ALERTS = "goal_alerts";
    private static final String COL_USER_CREATED_AT = "created_at";
    private static final String COL_USER_LAST_LOGIN = "last_login_at";

    // ==================== Inventory Table Columns ====================
    
    private static final String COL_ITEM_ID = "id";
    private static final String COL_ITEM_USER_ID = "user_id";
    private static final String COL_ITEM_NAME = "name";
    private static final String COL_ITEM_DESCRIPTION = "description";
    private static final String COL_ITEM_QUANTITY = "quantity";
    private static final String COL_ITEM_PRICE = "price";
    private static final String COL_ITEM_THRESHOLD = "low_stock_threshold";
    private static final String COL_ITEM_CREATED_AT = "created_at";
    private static final String COL_ITEM_UPDATED_AT = "updated_at";

    // ==================== Singleton Instance ====================
    
    /** Single instance of DatabaseHelper */
    private static DatabaseHelper instance;

    /**
     * Gets the singleton instance of DatabaseHelper.
     * Uses application context to prevent memory leaks.
     * @param context Any context (will be converted to application context)
     * @return The singleton DatabaseHelper instance
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            // application context to help avoid memory leaks
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    /**
     * Private constructor, prevents direct instantiation.
     *
     * @param context Application context
     */
    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // ==================== Database Lifecycle Methods ====================

    /**
     * Called when the db is created for the first time.
     * Creates all tables with their schema.
     * 
     * @param The db instance
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d(TAG, "Creating database tables...");
        
        // Users table
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USER_USERNAME + " TEXT UNIQUE NOT NULL, " +
                COL_USER_PASSWORD + " TEXT NOT NULL, " +
                COL_USER_PHONE + " TEXT, " +
                COL_USER_SMS_ENABLED + " INTEGER DEFAULT 0, " +
                COL_USER_LOW_STOCK_ALERTS + " INTEGER DEFAULT 1, " +
                COL_USER_EVENT_ALERTS + " INTEGER DEFAULT 1, " +
                COL_USER_GOAL_ALERTS + " INTEGER DEFAULT 0, " +
                COL_USER_CREATED_AT + " INTEGER, " +
                COL_USER_LAST_LOGIN + " INTEGER" +
                ")";
        
        // Inventory Items table with foreign key to Users
        String createInventoryTable = "CREATE TABLE " + TABLE_INVENTORY + " (" +
                COL_ITEM_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_ITEM_USER_ID + " INTEGER NOT NULL, " +
                COL_ITEM_NAME + " TEXT NOT NULL, " +
                COL_ITEM_DESCRIPTION + " TEXT, " +
                COL_ITEM_QUANTITY + " INTEGER NOT NULL DEFAULT 0, " +
                COL_ITEM_PRICE + " REAL NOT NULL DEFAULT 0.0, " +
                COL_ITEM_THRESHOLD + " INTEGER DEFAULT 5, " +
                COL_ITEM_CREATED_AT + " INTEGER, " +
                COL_ITEM_UPDATED_AT + " INTEGER, " +
                "FOREIGN KEY (" + COL_ITEM_USER_ID + ") REFERENCES " + 
                TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE" +
                ")";
        
        // Execute table creation
        db.execSQL(createUsersTable);
        Log.d(TAG, "Users table created successfully");
        
        db.execSQL(createInventoryTable);
        Log.d(TAG, "Inventory table created successfully");
    }

    /**
     * Called when the database needs to be upgraded.
     * Handles schema migrations between versions.
     * @param db The database instance
     * @param oldVersion Previous database version
     * @param newVersion New database version
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "Upgrading database from version " + oldVersion + " to " + newVersion);
        
        // drop kick existing tables
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_INVENTORY);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        
        // revive tables with new schema
        onCreate(db);
    }

    /**
     * Enable foreign key constraints.
     * Called when database connection is configured.
     * 
     * @param db The database instance
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    // ==================== Password Hashing ====================

    /**
     * Hashes a password using SHA-256 algorithm.
     * @param password Plain text password to hash
     * @return Hexadecimal string representation of the hash
     */
    public String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(password.getBytes());
            
            // convert bytes to hexadecimal string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
            
        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "Error hashing password: SHA-256 not available", e);
            // fallback, this isn't secure but good for debugging and prevents crashes
            return password;
        }
    }

    // ==================== User Operations ====================

    /**
     * Creates a new user account in the database.
     * Password is hashed before storage for security.
     * @param username Unique username for the account
     * @param password Plain text password (will be hashed)
     * @return The newly created User object with ID, or null if creation failed
     */
    public User createUser(String username, String password) {
        // check if username already exists
        if (getUserByUsername(username) != null) {
            Log.w(TAG, "Cannot create user: username '" + username + "' already exists");
            return null;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        
        // prep user data
        ContentValues values = new ContentValues();
        values.put(COL_USER_USERNAME, username);
        values.put(COL_USER_PASSWORD, hashPassword(password));
        values.put(COL_USER_SMS_ENABLED, 0);
        values.put(COL_USER_LOW_STOCK_ALERTS, 1);
        values.put(COL_USER_EVENT_ALERTS, 1);
        values.put(COL_USER_GOAL_ALERTS, 0);
        values.put(COL_USER_CREATED_AT, System.currentTimeMillis());
        values.put(COL_USER_LAST_LOGIN, System.currentTimeMillis());

        // insert and get the new row ID
        long userId = db.insert(TABLE_USERS, null, values);
        
        if (userId == -1) {
            Log.e(TAG, "Failed to create user: " + username);
            return null;
        }

        Log.d(TAG, "User created successfully: " + username + " (ID: " + userId + ")");
        
        // the newly created user
        return getUserById(userId);
    }

    /**
     * Authenticates a user with username and password.
     * Compares password hash against stored hash.
     * Updates last login timestamp on successful authentication.
     * 
     * @param username The username to authenticate
     * @param password Plain text password to verify
     * @return User object if authentication successful, null otherwise
     */
    public User authenticateUser(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        // hash potatos the provided password for comparison
        String passwordHash = hashPassword(password);
        
        // search for matching user
        String[] columns = {COL_USER_ID, COL_USER_USERNAME, COL_USER_PASSWORD,
                COL_USER_PHONE, COL_USER_SMS_ENABLED, COL_USER_LOW_STOCK_ALERTS,
                COL_USER_EVENT_ALERTS, COL_USER_GOAL_ALERTS, COL_USER_CREATED_AT,
                COL_USER_LAST_LOGIN};
        
        String selection = COL_USER_USERNAME + " = ? AND " + COL_USER_PASSWORD + " = ?";
        String[] selectionArgs = {username, passwordHash};
        
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs,
                null, null, null);
        
        User user = null;
        
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
            Log.d(TAG, "User authenticated: " + username);
            
            // update last login timestamp
            updateLastLogin(user.getId());
        } else {
            Log.w(TAG, "Authentication failed for user: " + username);
        }
        
        cursor.close();
        return user;
    }

    /**
     * Retrieves a user by their unique ID.
     * @param userId The user's database ID
     * @return User object if found, null otherwise
     */
    public User getUserById(long userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String[] columns = {COL_USER_ID, COL_USER_USERNAME, COL_USER_PASSWORD,
                COL_USER_PHONE, COL_USER_SMS_ENABLED, COL_USER_LOW_STOCK_ALERTS,
                COL_USER_EVENT_ALERTS, COL_USER_GOAL_ALERTS, COL_USER_CREATED_AT,
                COL_USER_LAST_LOGIN};
        
        String selection = COL_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(userId)};
        
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs,
                null, null, null);
        
        User user = null;
        
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
        }
        
        cursor.close();
        return user;
    }

    /**
     * Retrieves a user by their username.
     * 
     * @param username The username to search for
     * @return User object if found, null otherwise
     */
    public User getUserByUsername(String username) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String[] columns = {COL_USER_ID, COL_USER_USERNAME, COL_USER_PASSWORD,
                COL_USER_PHONE, COL_USER_SMS_ENABLED, COL_USER_LOW_STOCK_ALERTS,
                COL_USER_EVENT_ALERTS, COL_USER_GOAL_ALERTS, COL_USER_CREATED_AT,
                COL_USER_LAST_LOGIN};
        
        String selection = COL_USER_USERNAME + " = ?";
        String[] selectionArgs = {username};
        
        Cursor cursor = db.query(TABLE_USERS, columns, selection, selectionArgs,
                null, null, null);
        
        User user = null;
        
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor);
        }
        
        cursor.close();
        return user;
    }

    /**
     * Updates a user's last login timestamp to current time.
     * 
     * @param userId The user's database ID
     */
    private void updateLastLogin(long userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(COL_USER_LAST_LOGIN, System.currentTimeMillis());
        
        db.update(TABLE_USERS, values, COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    /**
     * Updates user's SMS preferences.
     * 
     * @param userId The user's database ID
     * @param phoneNumber Phone number for SMS notifications
     * @param smsEnabled Master SMS toggle
     * @param lowStockAlerts Low stock alert preference
     * @param eventAlerts Event alert preference
     * @param goalAlerts Goal achievement alert preference
     * @return true if update successful, false otherwise
     */
    public boolean updateUserSmsPreferences(long userId, String phoneNumber,
                                            boolean smsEnabled, boolean lowStockAlerts,
                                            boolean eventAlerts, boolean goalAlerts) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(COL_USER_PHONE, phoneNumber);
        values.put(COL_USER_SMS_ENABLED, smsEnabled ? 1 : 0);
        values.put(COL_USER_LOW_STOCK_ALERTS, lowStockAlerts ? 1 : 0);
        values.put(COL_USER_EVENT_ALERTS, eventAlerts ? 1 : 0);
        values.put(COL_USER_GOAL_ALERTS, goalAlerts ? 1 : 0);
        
        int rowsAffected = db.update(TABLE_USERS, values, COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
        
        Log.d(TAG, "Updated SMS preferences for user " + userId + ": " + rowsAffected + " row(s)");
        return rowsAffected > 0;
    }

    /**
     * Converts a database cursor to a User object.
     * Helper method to avoid code duplication.
     * 
     * @param cursor Cursor positioned at a user row
     * @return User object populated with cursor data
     */
    private User cursorToUser(Cursor cursor) {
        User user = new User();
        
        user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)));
        user.setUsername(cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_USERNAME)));
        user.setPasswordHash(cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_PASSWORD)));
        user.setPhoneNumber(cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_PHONE)));
        user.setSmsEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_SMS_ENABLED)) == 1);
        user.setLowStockAlertsEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_LOW_STOCK_ALERTS)) == 1);
        user.setEventAlertsEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_EVENT_ALERTS)) == 1);
        user.setGoalAlertsEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_GOAL_ALERTS)) == 1);
        user.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_CREATED_AT)));
        user.setLastLoginAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_LAST_LOGIN)));
        
        return user;
    }

    // ==================== Inventory CRUD Operations ====================

    /**
     * CREATE: Adds a new inventory item to the database.
     * 
     * @param item The InventoryItem to add (id field is ignored)
     * @return The ID of the newly created item, or -1 if creation failed
     */
    public long addInventoryItem(InventoryItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        long currentTime = System.currentTimeMillis();
        
        ContentValues values = new ContentValues();
        values.put(COL_ITEM_USER_ID, item.getUserId());
        values.put(COL_ITEM_NAME, item.getName());
        values.put(COL_ITEM_DESCRIPTION, item.getDescription());
        values.put(COL_ITEM_QUANTITY, item.getQuantity());
        values.put(COL_ITEM_PRICE, item.getPrice());
        values.put(COL_ITEM_THRESHOLD, item.getLowStockThreshold());
        values.put(COL_ITEM_CREATED_AT, currentTime);
        values.put(COL_ITEM_UPDATED_AT, currentTime);
        
        long itemId = db.insert(TABLE_INVENTORY, null, values);
        
        if (itemId != -1) {
            Log.d(TAG, "Inventory item created: " + item.getName() + " (ID: " + itemId + ")");
        } else {
            Log.e(TAG, "Failed to create inventory item: " + item.getName());
        }
        
        return itemId;
    }

    /**
     * READ: Retrieves a single inventory item by its ID.
     * 
     * @param itemId The item's database ID
     * @return InventoryItem if found, null otherwise
     */
    public InventoryItem getInventoryItem(long itemId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String[] columns = {COL_ITEM_ID, COL_ITEM_USER_ID, COL_ITEM_NAME,
                COL_ITEM_DESCRIPTION, COL_ITEM_QUANTITY, COL_ITEM_PRICE,
                COL_ITEM_THRESHOLD, COL_ITEM_CREATED_AT, COL_ITEM_UPDATED_AT};
        
        String selection = COL_ITEM_ID + " = ?";
        String[] selectionArgs = {String.valueOf(itemId)};
        
        Cursor cursor = db.query(TABLE_INVENTORY, columns, selection, selectionArgs,
                null, null, null);
        
        InventoryItem item = null;
        
        if (cursor.moveToFirst()) {
            item = cursorToInventoryItem(cursor);
        }
        
        cursor.close();
        return item;
    }

    /**
     * READ: Retrieves all inventory items for a specific user.
     * Items are ordered by name alphabetically.
     * 
     * @param userId The user's database ID
     * @return List of InventoryItem objects (empty list if none found)
     */
    public List<InventoryItem> getAllInventoryItems(long userId) {
        List<InventoryItem> items = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        String[] columns = {COL_ITEM_ID, COL_ITEM_USER_ID, COL_ITEM_NAME,
                COL_ITEM_DESCRIPTION, COL_ITEM_QUANTITY, COL_ITEM_PRICE,
                COL_ITEM_THRESHOLD, COL_ITEM_CREATED_AT, COL_ITEM_UPDATED_AT};
        
        String selection = COL_ITEM_USER_ID + " = ?";
        String[] selectionArgs = {String.valueOf(userId)};
        String orderBy = COL_ITEM_NAME + " ASC";
        
        Cursor cursor = db.query(TABLE_INVENTORY, columns, selection, selectionArgs,
                null, null, orderBy);
        
        // loop through rows
        while (cursor.moveToNext()) {
            items.add(cursorToInventoryItem(cursor));
        }
        
        cursor.close();
        Log.d(TAG, "Retrieved " + items.size() + " inventory items for user " + userId);
        
        return items;
    }

    /**
     * READ: Retrieves all low stock items for a specific user.
     * Low stock is defined as quantity <= low_stock_threshold.
     * 
     * @param userId The user's database ID
     * @return List of low stock InventoryItem objects
     */
    public List<InventoryItem> getLowStockItems(long userId) {
        List<InventoryItem> items = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        
        // search where quantity is less than or equal to threshold
        String query = "SELECT * FROM " + TABLE_INVENTORY + 
                " WHERE " + COL_ITEM_USER_ID + " = ? AND " +
                COL_ITEM_QUANTITY + " <= " + COL_ITEM_THRESHOLD +
                " ORDER BY " + COL_ITEM_QUANTITY + " ASC";
        
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        
        while (cursor.moveToNext()) {
            items.add(cursorToInventoryItem(cursor));
        }
        
        cursor.close();
        Log.d(TAG, "Found " + items.size() + " low stock items for user " + userId);
        
        return items;
    }

    /**
     * UPDATE: Updates an existing inventory item in the database.
     * Updates all fields except id, userId, and createdAt.
     * 
     * @param item The InventoryItem with updated values
     * @return true if update successful, false otherwise
     */
    public boolean updateInventoryItem(InventoryItem item) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(COL_ITEM_NAME, item.getName());
        values.put(COL_ITEM_DESCRIPTION, item.getDescription());
        values.put(COL_ITEM_QUANTITY, item.getQuantity());
        values.put(COL_ITEM_PRICE, item.getPrice());
        values.put(COL_ITEM_THRESHOLD, item.getLowStockThreshold());
        values.put(COL_ITEM_UPDATED_AT, System.currentTimeMillis());
        
        int rowsAffected = db.update(TABLE_INVENTORY, values, 
                COL_ITEM_ID + " = ?",
                new String[]{String.valueOf(item.getId())});
        
        if (rowsAffected > 0) {
            Log.d(TAG, "Inventory item updated: " + item.getName() + " (ID: " + item.getId() + ")");
        } else {
            Log.w(TAG, "No inventory item found with ID: " + item.getId());
        }
        
        return rowsAffected > 0;
    }

    /**
     * UPDATE: Updates only the quantity of an inventory item.
     * Useful for quick stock adjustments.
     * 
     * @param itemId The item's database ID
     * @param newQuantity The new quantity value
     * @return true if update successful, false otherwise
     */
    public boolean updateItemQuantity(long itemId, int newQuantity) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        ContentValues values = new ContentValues();
        values.put(COL_ITEM_QUANTITY, newQuantity);
        values.put(COL_ITEM_UPDATED_AT, System.currentTimeMillis());
        
        int rowsAffected = db.update(TABLE_INVENTORY, values,
                COL_ITEM_ID + " = ?",
                new String[]{String.valueOf(itemId)});
        
        Log.d(TAG, "Updated quantity for item " + itemId + " to " + newQuantity);
        return rowsAffected > 0;
    }

    /**
     * DELETE: Removes an inventory item from the database.
     * 
     * @param itemId The item's database ID
     * @return true if deletion successful, false otherwise
     */
    public boolean deleteInventoryItem(long itemId) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        int rowsDeleted = db.delete(TABLE_INVENTORY,
                COL_ITEM_ID + " = ?",
                new String[]{String.valueOf(itemId)});
        
        if (rowsDeleted > 0) {
            Log.d(TAG, "Inventory item deleted (ID: " + itemId + ")");
        } else {
            Log.w(TAG, "No inventory item found to delete with ID: " + itemId);
        }
        
        return rowsDeleted > 0;
    }

    /**
     * DELETE: Removes all inventory items for a specific user.
     * Use with caution - this is irreversible.
     * 
     * @param userId The user's database ID
     * @return Number of items deleted
     */
    public int deleteAllUserItems(long userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        
        int rowsDeleted = db.delete(TABLE_INVENTORY,
                COL_ITEM_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
        
        Log.d(TAG, "Deleted " + rowsDeleted + " items for user " + userId);
        return rowsDeleted;
    }

    /**
     * Counts the total number of inventory items for a user.
     * 
     * @param userId The user's database ID
     * @return Total count of inventory items
     */
    public int getItemCount(long userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT COUNT(*) FROM " + TABLE_INVENTORY +
                " WHERE " + COL_ITEM_USER_ID + " = ?";
        
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }

    /**
     * Counts the number of low stock items for a user.
     * 
     * @param userId The user's database ID
     * @return Count of low stock items
     */
    public int getLowStockCount(long userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        
        String query = "SELECT COUNT(*) FROM " + TABLE_INVENTORY +
                " WHERE " + COL_ITEM_USER_ID + " = ? AND " +
                COL_ITEM_QUANTITY + " <= " + COL_ITEM_THRESHOLD;
        
        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        
        cursor.close();
        return count;
    }

    /**
     * Converts a database cursor to an InventoryItem object.
     * Helper method to avoid code duplication.
     * 
     * @param cursor Cursor positioned at an inventory item row
     * @return InventoryItem object populated with cursor data
     */
    private InventoryItem cursorToInventoryItem(Cursor cursor) {
        return new InventoryItem(
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ITEM_ID)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ITEM_USER_ID)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_NAME)),
                cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_DESCRIPTION)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_ITEM_QUANTITY)),
                cursor.getDouble(cursor.getColumnIndexOrThrow(COL_ITEM_PRICE)),
                cursor.getInt(cursor.getColumnIndexOrThrow(COL_ITEM_THRESHOLD)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ITEM_CREATED_AT)),
                cursor.getLong(cursor.getColumnIndexOrThrow(COL_ITEM_UPDATED_AT))
        );
    }
}
