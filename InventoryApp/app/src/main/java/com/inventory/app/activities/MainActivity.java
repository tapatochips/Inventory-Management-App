package com.inventory.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.inventory.app.R;
import com.inventory.app.adapters.InventoryAdapter;
import com.inventory.app.database.DatabaseHelper;
import com.inventory.app.models.InventoryItem;
import com.inventory.app.utils.SessionManager;
import com.inventory.app.utils.SmsHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * MainActivity.java - Main inventory management screen with data grid.
 *
 * This activity provides full CRUD functionality:
 * - CREATE: Add new inventory items via dialog
 * - READ: Display all items in a RecyclerView grid
 * - UPDATE: Edit existing items (quantity, price, etc.)
 * - DELETE: Remove items with confirmation dialog
 * @author Daniel Richmond
 * @version 2.0
 */
public class MainActivity extends AppCompatActivity implements InventoryAdapter.OnItemActionListener {

    // ==================== UI Comps ====================
    
    private Toolbar toolbar;
    private ImageButton btnNotifications;
    private TextView tvTotalItems;
    private TextView tvLowStock;
    private RecyclerView rvInventory;
    private LinearLayout emptyStateView;
    private ExtendedFloatingActionButton fabAddItem;

    // ==================== Data Comps ====================
    
    /** Adapter for displaying inventory items in RecyclerView */
    private InventoryAdapter adapter;
    
    /** List of inventory items - loaded from database */
    private List<InventoryItem> inventoryItems;
    
    /** Database helper for CRUD operations */
    private DatabaseHelper databaseHelper;
    
    /** Current logged-in user's ID */
    private long currentUserId;

    // ==================== Lifecycle Methods ====================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // current user ID from session
        currentUserId = SessionManager.getCurrentUserId(this);
        
        // verify user is logged in
        if (currentUserId == SessionManager.INVALID_USER_ID) {
            // no valid session
            redirectToLogin();
            return;
        }

        // init db helper
        databaseHelper = DatabaseHelper.getInstance(this);

        // init views
        initializeViews();
        
        // toolbar with menu
        setupToolbar();
        
        // RecyclerView for data grid
        setupRecyclerView();
        
        // click listeners
        setupClickListeners();
        
        // load inventory data from db and watch fallout
        loadInventoryData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // refresh data when returning to this screen
        loadInventoryData();
    }

    // ==================== Initialization Methods ====================

    /**
     * Initialize all view references from the layout.
     */
    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        btnNotifications = findViewById(R.id.btnNotifications);
        tvTotalItems = findViewById(R.id.tvTotalItems);
        tvLowStock = findViewById(R.id.tvLowStock);
        rvInventory = findViewById(R.id.rvInventory);
        emptyStateView = findViewById(R.id.emptyStateView);
        fabAddItem = findViewById(R.id.fabAddItem);
    }

    /**
     * Setup the toolbar as the action bar.
     */
    private void setupToolbar() {
        setSupportActionBar(toolbar);
        
        // subtitle with username for personalization
        String username = SessionManager.getCurrentUsername(this);
        if (getSupportActionBar() != null && username != null) {
            getSupportActionBar().setSubtitle("Welcome, " + username);
        }
    }

    /**
     * Setup the RecyclerView with adapter and layout manager.
     * Uses LinearLayoutManager for vertical scrolling list.
     */
    private void setupRecyclerView() {
        // init empty [] - will populate from db
        inventoryItems = new ArrayList<>();
        
        // adapter with click listener reference
        adapter = new InventoryAdapter(inventoryItems, this);
        
        // config RecyclerView
        rvInventory.setLayoutManager(new LinearLayoutManager(this));
        rvInventory.setAdapter(adapter);
        
        rvInventory.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
    }

    /**
     * Setup click listeners for interactive elements.
     */
    private void setupClickListeners() {
        // notif bell - opens SMS settings screen
        btnNotifications.setOnClickListener(v -> {
            Intent intent = new Intent(this, SmsSettingsActivity.class);
            startActivity(intent);
        });

        fabAddItem.setOnClickListener(v -> showAddItemDialog());
    }

    // ==================== Menu Methods ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        
        if (itemId == R.id.action_logout) {
            performLogout();
            return true;
        } else if (itemId == R.id.action_settings) {
            // SMS settings
            Intent intent = new Intent(this, SmsSettingsActivity.class);
            startActivity(intent);
            return true;
        } else if (itemId == R.id.action_check_stock) {
            // trigger low stock check
            checkLowStockAndNotify();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    // ==================== Data Operations (CRUD) ====================

    /**
     * READ: Loads all inventory items from the database.
     * Updates the RecyclerView and summary cards.
     */
    private void loadInventoryData() {
        // clear current list
        inventoryItems.clear();
        
        // load items from db for user
        List<InventoryItem> items = databaseHelper.getAllInventoryItems(currentUserId);
        inventoryItems.addAll(items);
        
        // adapter of data change
        adapter.notifyDataSetChanged();
        
        // summary cards
        updateSummaryCards();
        
        // empty state
        updateEmptyState();
    }

    /**
     * CREATE: Shows dialog to add a new inventory item.
     * Collects item details and saves to database.
     */
    private void showAddItemDialog() {
        // show the dialog layout
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_item, null);

        // references to dialog input fields
        TextInputLayout tilItemName = dialogView.findViewById(R.id.tilItemName);
        TextInputLayout tilItemDescription = dialogView.findViewById(R.id.tilItemDescription);
        TextInputLayout tilQuantity = dialogView.findViewById(R.id.tilQuantity);
        TextInputLayout tilPrice = dialogView.findViewById(R.id.tilPrice);
        TextInputLayout tilLowStockThreshold = dialogView.findViewById(R.id.tilLowStockThreshold);
        
        TextInputEditText etItemName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etItemDescription = dialogView.findViewById(R.id.etItemDescription);
        TextInputEditText etQuantity = dialogView.findViewById(R.id.etQuantity);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etPrice);
        TextInputEditText etLowStockThreshold = dialogView.findViewById(R.id.etLowStockThreshold);
        
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnSave = dialogView.findViewById(R.id.btnSave);

        // create and config dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this, R.style.AppDialogTheme)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        // canc btn dismisses dialog
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        // save btn validates and saves item
        btnSave.setOnClickListener(v -> {
            tilItemName.setError(null);
            tilQuantity.setError(null);
            tilPrice.setError(null);

            // input values
            String name = getTextFromInput(etItemName);
            String description = getTextFromInput(etItemDescription);
            String quantityStr = getTextFromInput(etQuantity);
            String priceStr = getTextFromInput(etPrice);
            String thresholdStr = getTextFromInput(etLowStockThreshold);

            // check required fields
            boolean isValid = true;
            
            if (name.isEmpty()) {
                tilItemName.setError("Item name is required");
                isValid = false;
            }
            
            if (quantityStr.isEmpty()) {
                tilQuantity.setError("Quantity is required");
                isValid = false;
            }
            
            if (priceStr.isEmpty()) {
                tilPrice.setError("Price is required");
                isValid = false;
            }

            if (!isValid) return;

            try {
                // parse num values
                int quantity = Integer.parseInt(quantityStr);
                double price = Double.parseDouble(priceStr);
                int threshold = thresholdStr.isEmpty() ? 5 : Integer.parseInt(thresholdStr);

                // new inventory item
                InventoryItem newItem = new InventoryItem();
                newItem.setUserId(currentUserId);
                newItem.setName(name);
                newItem.setDescription(description);
                newItem.setQuantity(quantity);
                newItem.setPrice(price);
                newItem.setLowStockThreshold(threshold);

                // save to db
                long itemId = databaseHelper.addInventoryItem(newItem);
                
                if (itemId != -1) {
                    // success
                    newItem.setId(itemId);
                    Toast.makeText(this, R.string.item_added, Toast.LENGTH_SHORT).show();
                    
                    // reload data to reflect changes
                    loadInventoryData();
                    
                    // chekc if new item triggers low stock alert
                    if (newItem.isLowStock()) {
                        checkLowStockAndNotify();
                    }
                } else {
                    Toast.makeText(this, "Failed to add item", Toast.LENGTH_SHORT).show();
                }

                dialog.dismiss();
                
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Please enter valid numbers", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    /**
     * UPDATE: Shows dialog to edit an existing inventory item.
     * Pre-fills fields with current values.
     * 
     * @param position Position of item in the list
     */
    @Override
    public void onItemClick(int position) {
        if (position < 0 || position >= inventoryItems.size()) return;
        
        InventoryItem item = inventoryItems.get(position);
        showEditItemDialog(item);
    }

    /**
     * Shows edit dialog for an existing item.
     * 
     * @param item The item to edit
     */
    private void showEditItemDialog(InventoryItem item) {
        // show the dialog layout
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_item, null);

        // references to dialog fields
        TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
        TextInputLayout tilItemName = dialogView.findViewById(R.id.tilItemName);
        TextInputLayout tilItemDescription = dialogView.findViewById(R.id.tilItemDescription);
        TextInputLayout tilQuantity = dialogView.findViewById(R.id.tilQuantity);
        TextInputLayout tilPrice = dialogView.findViewById(R.id.tilPrice);
        TextInputLayout tilLowStockThreshold = dialogView.findViewById(R.id.tilLowStockThreshold);
        
        TextInputEditText etItemName = dialogView.findViewById(R.id.etItemName);
        TextInputEditText etItemDescription = dialogView.findViewById(R.id.etItemDescription);
        TextInputEditText etQuantity = dialogView.findViewById(R.id.etQuantity);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etPrice);
        TextInputEditText etLowStockThreshold = dialogView.findViewById(R.id.etLowStockThreshold);
        
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnSave = dialogView.findViewById(R.id.btnSave);

        // change dialog title to "Edit Item"
        tvDialogTitle.setText(R.string.edit_item);
        
        // prefill fields with current item values
        etItemName.setText(item.getName());
        etItemDescription.setText(item.getDescription());
        etQuantity.setText(String.valueOf(item.getQuantity()));
        etPrice.setText(String.valueOf(item.getPrice()));
        etLowStockThreshold.setText(String.valueOf(item.getLowStockThreshold()));

        // dialog
        AlertDialog dialog = new MaterialAlertDialogBuilder(this, R.style.AppDialogTheme)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        // canc btn
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        // save btn
        btnSave.setOnClickListener(v -> {
            tilItemName.setError(null);
            tilQuantity.setError(null);
            tilPrice.setError(null);

            // input values
            String name = getTextFromInput(etItemName);
            String description = getTextFromInput(etItemDescription);
            String quantityStr = getTextFromInput(etQuantity);
            String priceStr = getTextFromInput(etPrice);
            String thresholdStr = getTextFromInput(etLowStockThreshold);

            // check
            boolean isValid = true;
            
            if (name.isEmpty()) {
                tilItemName.setError("Item name is required");
                isValid = false;
            }
            
            if (quantityStr.isEmpty()) {
                tilQuantity.setError("Quantity is required");
                isValid = false;
            }
            
            if (priceStr.isEmpty()) {
                tilPrice.setError("Price is required");
                isValid = false;
            }

            if (!isValid) return;

            try {
                // parse values
                int quantity = Integer.parseInt(quantityStr);
                double price = Double.parseDouble(priceStr);
                int threshold = thresholdStr.isEmpty() ? 5 : Integer.parseInt(thresholdStr);

                // check if item became low stock
                boolean wasLowStock = item.isLowStock();
                
                // update item object
                item.setName(name);
                item.setDescription(description);
                item.setQuantity(quantity);
                item.setPrice(price);
                item.setLowStockThreshold(threshold);

                // update in db
                boolean success = databaseHelper.updateInventoryItem(item);
                
                if (success) {
                    Toast.makeText(this, "Item updated", Toast.LENGTH_SHORT).show();
                    loadInventoryData();
                    
                    // check if update caused low stock condition
                    if (!wasLowStock && item.isLowStock()) {
                        checkLowStockAndNotify();
                    }
                } else {
                    Toast.makeText(this, "Failed to update item", Toast.LENGTH_SHORT).show();
                }

                dialog.dismiss();
                
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Please enter valid numbers", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    /**
     * DELETE: Handles delete button click on an inventory item row.
     * Shows confirmation dialog before deleting.
     * 
     * @param position Position of item in the list
     */
    @Override
    public void onDeleteClick(int position) {
        if (position < 0 || position >= inventoryItems.size()) return;

        InventoryItem item = inventoryItems.get(position);
        
        // confirmation dialog
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_confirmation_title)
                .setMessage(getString(R.string.delete_confirmation_message, item.getName()))
                .setIcon(R.drawable.ic_delete)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    // del from db
                    boolean success = databaseHelper.deleteInventoryItem(item.getId());
                    
                    if (success) {
                        // remove from [] and update UI
                        inventoryItems.remove(position);
                        adapter.notifyItemRemoved(position);
                        
                        // update summary cards
                        updateSummaryCards();
                        updateEmptyState();
                        
                        Toast.makeText(this, R.string.item_deleted, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to delete item", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ==================== UI Update Methods ====================

    /**
     * Updates the summary cards with current counts.
     * Called after any data change.
     */
    private void updateSummaryCards() {
        // get counts from db for accuracy
        int totalItems = databaseHelper.getItemCount(currentUserId);
        int lowStockCount = databaseHelper.getLowStockCount(currentUserId);
        
        // update UI
        tvTotalItems.setText(String.valueOf(totalItems));
        tvLowStock.setText(String.valueOf(lowStockCount));
    }

    /**
     * Shows or hides the empty state view based on item count.
     */
    private void updateEmptyState() {
        if (inventoryItems.isEmpty()) {
            rvInventory.setVisibility(View.GONE);
            emptyStateView.setVisibility(View.VISIBLE);
        } else {
            rvInventory.setVisibility(View.VISIBLE);
            emptyStateView.setVisibility(View.GONE);
        }
    }

    // ==================== SMS Notification Methods ====================

    /**
     * Checks for low stock items and sends SMS notification if applicable.
     * Called when items are added/updated or manually triggered.
     */
    private void checkLowStockAndNotify() {
        // SmsHelper to check and notify
        SmsHelper.checkAndNotifyLowStock(this, currentUserId);
        
        // feedback to user
        int lowStockCount = databaseHelper.getLowStockCount(currentUserId);
        if (lowStockCount > 0 && SmsHelper.hasSmsPermission(this)) {
            Toast.makeText(this, 
                    lowStockCount + " item(s) are low on stock", 
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== Session Methods ====================

    /**
     * Performs logout operation.
     * Clears session and redirects to login screen.
     */
    private void performLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout)
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    SessionManager.logout(this);
                    
                    // to login
                    redirectToLogin();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Redirects to the login screen.
     * Clears the activity stack to prevent back navigation.
     */
    private void redirectToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ==================== Helper Methods ====================

    /**
     * Gets trimmed text from an EditText field.
     * 
     * @param editText The input field
     * @return Trimmed string or empty string if null
     */
    private String getTextFromInput(TextInputEditText editText) {
        return editText.getText() != null ? 
                editText.getText().toString().trim() : "";
    }
}
