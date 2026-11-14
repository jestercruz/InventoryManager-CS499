
package com.jestercruz.inventorymanager;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

// Creates InventoryViewModel instances with the required service dependency.
public class InventoryViewModelFactory implements ViewModelProvider.Factory {

    private final InventoryService inventoryService;

    // Receives the service that will be passed to the ViewModel.
    public InventoryViewModelFactory(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {

        // Ensure this factory is being used for InventoryViewModel.
        if (modelClass.isAssignableFrom(InventoryViewModel.class)) {
            return modelClass.cast(new InventoryViewModel(inventoryService));
        }

        // Reject ViewModel types that this factory cannot create.
        throw new IllegalArgumentException("Unknown ViewModel class: " + modelClass.getName());
    }
}
