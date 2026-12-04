package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception;

import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.function.Consumer;

// TODO(port): energy - team.reborn.energy is not available on Fabric, so there is no EnergyHandler to aggregate over the sub backpacks.
// This keeps the refresh/invalidation plumbing so that it can be completed once an energy API is chosen.
public class InceptionEnergyStorage implements InceptionHandler {
	@Nullable
	private final Object wrappedEnergyStorage;
	private final InventoryOrder inventoryOrder;
	private final SubBackpacksHandler subBackpacksHandler;

	private final Consumer<Collection<IStorageWrapper>> refreshListener = subBackpacks -> {
	};
	private final Runnable upgradeCachesInvalidatedListener = () -> {
	};

	public InceptionEnergyStorage(@Nullable Object wrappedEnergyStorage, InventoryOrder inventoryOrder, SubBackpacksHandler subBackpacksHandler) {
		this.wrappedEnergyStorage = wrappedEnergyStorage;
		this.inventoryOrder = inventoryOrder;
		this.subBackpacksHandler = subBackpacksHandler;
		subBackpacksHandler.addRefreshListener(refreshListener);
		subBackpacksHandler.addUpgradeCachesInvalidatedListener(upgradeCachesInvalidatedListener);
	}

	@Nullable
	public Object getWrappedEnergyStorage() {
		return wrappedEnergyStorage;
	}

	public InventoryOrder getInventoryOrder() {
		return inventoryOrder;
	}

	@Override
	public void onBeforeDeconstruct() {
		subBackpacksHandler.removeRefreshListener(refreshListener);
		subBackpacksHandler.removeUpgradeCachesInvalidatedListener(upgradeCachesInvalidatedListener);
	}
}
