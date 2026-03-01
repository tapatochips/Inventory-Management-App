package com.inventory.app.models;

/**
 * User.java - Model class representing a user account in the inventory system.
 * 
 * This class encapsulates all user-related data including authentication
 * credentials and SMS notification preferences. It follows the JavaBean
 * convention with private fields and public getters/setters.
 * 
 * Database Table: users
 * - id: Primary key, auto-increment
 * - username: Unique identifier for login
 * - password_hash: Hashed password for security
 * - phone_number: Optional phone for SMS notifications
 * - sms_enabled: Whether SMS notifications are enabled
 * - low_stock_alerts: Preference for low stock SMS alerts
 * - event_alerts: Preference for event SMS alerts*
 * @author Daniel Richmond
 * @version 1.0
 */
public class User {

    // ==================== Fields ====================
    
    /** Unique identifier for the user (primary key in database) */
    private long id;
    
    /** Username for authentication - must be unique */
    private String username;
    
    /** Hashed password - never store plain text passwords */
    private String passwordHash;
    
    /** Phone number for receiving SMS notifications */
    private String phoneNumber;
    
    /** Master toggle for SMS notification feature */
    private boolean smsEnabled;
    
    /** Individual preference for low stock alerts */
    private boolean lowStockAlertsEnabled;
    
    /** Individual preference for event reminders */
    private boolean eventAlertsEnabled;
    
    /** Individual preference for goal achievement notifications */
    private boolean goalAlertsEnabled;
    
    /** Timestamp when the account was created */
    private long createdAt;
    
    /** Timestamp of the last successful login */
    private long lastLoginAt;

    // ==================== Constructors ====================
    
    /**
     * Default constructor - initializes with default preference values.
     * SMS is disabled by default, but individual alert types are enabled
     * so they work immediately when the user grants SMS permission.
     */
    public User() {
        this.smsEnabled = false;
        this.lowStockAlertsEnabled = true;
        this.eventAlertsEnabled = true;
        this.goalAlertsEnabled = false;
        this.createdAt = System.currentTimeMillis();
    }

    /**
     * Constructor for creating a new user with credentials.
     * Used during account registration.
     * 
     * @param username The unique username for login
     * @param passwordHash The hashed password (never store plain text!)
     */
    public User(String username, String passwordHash) {
        this();
        this.username = username;
        this.passwordHash = passwordHash;
    }

    /**
     * Full constructor for loading user from database.
     * 
     * @param id Database primary key
     * @param username User's login name
     * @param passwordHash Hashed password
     * @param phoneNumber Phone for SMS (can be null)
     * @param smsEnabled Whether SMS notifications are active
     */
    public User(long id, String username, String passwordHash, 
                String phoneNumber, boolean smsEnabled) {
        this();
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.phoneNumber = phoneNumber;
        this.smsEnabled = smsEnabled;
    }

    // ==================== Getters and Setters ====================

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public boolean isSmsEnabled() {
        return smsEnabled;
    }

    public void setSmsEnabled(boolean smsEnabled) {
        this.smsEnabled = smsEnabled;
    }

    public boolean isLowStockAlertsEnabled() {
        return lowStockAlertsEnabled;
    }

    public void setLowStockAlertsEnabled(boolean lowStockAlertsEnabled) {
        this.lowStockAlertsEnabled = lowStockAlertsEnabled;
    }

    public boolean isEventAlertsEnabled() {
        return eventAlertsEnabled;
    }

    public void setEventAlertsEnabled(boolean eventAlertsEnabled) {
        this.eventAlertsEnabled = eventAlertsEnabled;
    }

    public boolean isGoalAlertsEnabled() {
        return goalAlertsEnabled;
    }

    public void setGoalAlertsEnabled(boolean goalAlertsEnabled) {
        this.goalAlertsEnabled = goalAlertsEnabled;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(long lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    // ==================== Utility Methods ====================

    /**
     * Checks if the user has a valid phone number configured.
     * A valid phone number is non-null and not empty after trimming.
     * 
     * @return true if a phone number is configured, false otherwise
     */
    public boolean hasPhoneNumber() {
        return phoneNumber != null && !phoneNumber.trim().isEmpty();
    }

    /**
     * Determines if SMS notifications can be sent to this user.
     * Both conditions must be met: SMS must be enabled AND a valid
     * phone number must be configured.
     * 
     * @return true if SMS can be sent, false otherwise
     */
    public boolean canReceiveSms() {
        return smsEnabled && hasPhoneNumber();
    }

    /**
     * String representation for debugging purposes.
     * Note: Does NOT include password hash for security.
     * 
     * @return String describing the user
     */
    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", phoneNumber='" + (phoneNumber != null ? "***" : "null") + '\'' +
                ", smsEnabled=" + smsEnabled +
                '}';
    }

    /**
     * Equality check based on database ID.
     * Two users are equal if they have the same ID.
     * 
     * @param o Object to compare
     * @return true if equal, false otherwise
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return id == user.id;
    }

    /**
     * Hash code based on database ID.
     * 
     * @return Hash code value
     */
    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
