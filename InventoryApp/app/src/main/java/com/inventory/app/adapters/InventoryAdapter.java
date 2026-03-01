package com.inventory.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.inventory.app.R;
import com.inventory.app.models.InventoryItem;

import java.util.List;

/**
 * InventoryAdapter.java - RecyclerView adapter for displaying inventory items.
 * 
 * This adapter displays inventory items in a grid/list format with:
 * - Item name and description
 * - Current quantity with low stock indicator
 * - Formatted price
 * - Delete button for each row
 * @author Daniel Richmond
 * @version 2.0
 */
public class InventoryAdapter extends RecyclerView.Adapter<InventoryAdapter.ViewHolder> {

    // ==================== Fields ====================
    
    /** [] of inventory items to display */
    private final List<InventoryItem> items;
    
    /** Callback listener for item actions (click, delete) */
    private final OnItemActionListener listener;

    // ==================== Interface ====================

    /**
     * Interface for handling item actions.
     * Implemented by the hosting Activity to respond to user interactions.
     */
    public interface OnItemActionListener {
        /**
         * Called when a row is clicked.
         * Used to open edit dialog.
         * 
         * @param position Position of clicked item in the list
         */
        void onItemClick(int position);
        
        /**
         * Called when delete button is clicked.
         * Used to show delete confirmation.
         * 
         * @param position Position of item to delete
         */
        void onDeleteClick(int position);
    }

    // ==================== Constructor ====================

    /**
     * Creates a new InventoryAdapter.
     * 
     * @param items [] of inventory items to display
     * @param listener Callback listener for item actions
     */
    public InventoryAdapter(List<InventoryItem> items, OnItemActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    // ==================== Adapter Methods ====================

    /**
     * Creates a new ViewHolder when RecyclerView needs a new item view.
     * Inflates the item layout and creates a ViewHolder.
     * 
     * @param parent Parent ViewGroup (the RecyclerView)
     * @param viewType Type of view (not used - single view type)
     * @return New ViewHolder instance
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // show the item layout
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inventory_row, parent, false);
        
        return new ViewHolder(view);
    }

    /**
     * Binds data to a ViewHolder when it needs to display an item.
     * Called by RecyclerView to update the item view.
     * 
     * @param holder ViewHolder to bind data to
     * @param position Position of item in the data list
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        InventoryItem item = items.get(position);
        holder.bind(item, position);
    }

    /**
     * Returns the total number of items in the data list.
     * 
     * @return Number of items
     */
    @Override
    public int getItemCount() {
        return items.size();
    }

    // ==================== ViewHolder Class ====================

    /**
     * ViewHolder class for inventory item rows.
     * 
     * Holds references to views within the item layout and handles
     * binding data to those views.
     */
    class ViewHolder extends RecyclerView.ViewHolder {
        
        // references
        private final TextView tvItemName;
        private final TextView tvItemDescription;
        private final TextView tvQuantity;
        private final TextView tvLowStockBadge;
        private final TextView tvPrice;
        private final ImageButton btnDeleteRow;

        /**
         * Creates a ViewHolder for an item view.
         * Finds and stores references to all child views.
         * 
         * @param itemView The inflated item layout
         */
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            
            // views by ID
            tvItemName = itemView.findViewById(R.id.tvItemName);
            tvItemDescription = itemView.findViewById(R.id.tvItemDescription);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvLowStockBadge = itemView.findViewById(R.id.tvLowStockBadge);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            btnDeleteRow = itemView.findViewById(R.id.btnDeleteRow);
        }

        /**
         * Binds an InventoryItem's data to the views.
         * Sets text, visibility, and click listeners.
         * 
         * @param item The InventoryItem to display
         * @param position Position in the adapter
         */
        void bind(InventoryItem item, int position) {
            // set item name
            tvItemName.setText(item.getName());
            
            // description
            if (item.hasDescription()) {
                tvItemDescription.setText(item.getDescription());
                tvItemDescription.setVisibility(View.VISIBLE);
            } else {
                tvItemDescription.setVisibility(View.GONE);
            }
            
            // quantity
            tvQuantity.setText(String.valueOf(item.getQuantity()));
            
            // show/hide low stock badge based on threshold
            if (item.isLowStock()) {
                tvLowStockBadge.setVisibility(View.VISIBLE);
            } else {
                tvLowStockBadge.setVisibility(View.GONE);
            }
            
            // formatted price (e.g., "$99.99")
            tvPrice.setText(item.getFormattedPrice());
            
            // del btn
            btnDeleteRow.setOnClickListener(v -> {
                if (listener != null) {
                    // getAdapterPosition() for accurate position
                    int adapterPosition = getAdapterPosition();
                    if (adapterPosition != RecyclerView.NO_POSITION) {
                        listener.onDeleteClick(adapterPosition);
                    }
                }
            });
            
            // row click listener for editing
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    int adapterPosition = getAdapterPosition();
                    if (adapterPosition != RecyclerView.NO_POSITION) {
                        listener.onItemClick(adapterPosition);
                    }
                }
            });
        }
    }

    // ==================== Utility Methods ====================

    /**
     * Updates the data list and refreshes the display.
     * Call this when the underlying data changes.
     * 
     * @param newItems New list of items to display
     */
    public void updateItems(List<InventoryItem> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    /**
     * Adds a single item to the list.
     * 
     * @param item Item to add
     */
    public void addItem(InventoryItem item) {
        items.add(item);
        notifyItemInserted(items.size() - 1);
    }

    /**
     * Removes an item at the specified position.
     * 
     * @param position Position of item to remove
     */
    public void removeItem(int position) {
        if (position >= 0 && position < items.size()) {
            items.remove(position);
            notifyItemRemoved(position);
        }
    }

    /**
     * Updates an item at the specified position.
     * 
     * @param position Position of item to update
     * @param item Updated item data
     */
    public void updateItem(int position, InventoryItem item) {
        if (position >= 0 && position < items.size()) {
            items.set(position, item);
            notifyItemChanged(position);
        }
    }
}
