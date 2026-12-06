package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.jspecify.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

public class InceptionEnergyStorage implements EnergyStorage, InceptionHandler {
	@Nullable
	private final EnergyStorage wrappedEnergyStorage;
	private final InventoryOrder inventoryOrder;
	private final SubBackpacksHandler subBackpacksHandler;

	private EnergyStorage[] energyHandlers;
	private boolean handlersInvalidated;
	private final Consumer<Collection<IStorageWrapper>> refreshListener = subBackpacks -> refreshHandlers();
	private final Runnable upgradeCachesInvalidatedListener = () -> handlersInvalidated = true;

	public InceptionEnergyStorage(@Nullable EnergyStorage wrappedEnergyStorage, InventoryOrder inventoryOrder, SubBackpacksHandler subBackpacksHandler) {
		this.wrappedEnergyStorage = wrappedEnergyStorage;
		this.inventoryOrder = inventoryOrder;
		this.subBackpacksHandler = subBackpacksHandler;
		subBackpacksHandler.addRefreshListener(refreshListener);
		subBackpacksHandler.addUpgradeCachesInvalidatedListener(upgradeCachesInvalidatedListener);
		refreshHandlers();
	}

	@Override
	public void onBeforeDeconstruct() {
		subBackpacksHandler.removeRefreshListener(refreshListener);
		subBackpacksHandler.removeUpgradeCachesInvalidatedListener(upgradeCachesInvalidatedListener);
	}

	private void refreshHandlers() {
		List<EnergyStorage> storages = new ArrayList<>();
		if (wrappedEnergyStorage != null && inventoryOrder == InventoryOrder.MAIN_FIRST) {
			storages.add(wrappedEnergyStorage);
		}
		subBackpacksHandler.getSubBackpacks().forEach(sbp -> sbp.getEnergyHandler().ifPresent(storages::add));
		if (wrappedEnergyStorage != null && inventoryOrder == InventoryOrder.INCEPTED_FIRST) {
			storages.add(wrappedEnergyStorage);
		}
		energyHandlers = storages.toArray(new EnergyStorage[]{});
		handlersInvalidated = false;
	}

	private EnergyStorage[] getEnergyHandlers() {
		if (handlersInvalidated) {
			refreshHandlers();
		}
		return energyHandlers;
	}

	@Override
	public long insert(long maxAmount, TransactionContext tx) {
		long totalInserted = 0;
		for (EnergyStorage storage : getEnergyHandlers()) {
			totalInserted += storage.insert(maxAmount - totalInserted, tx);
			if (totalInserted == maxAmount) {
				break;
			}
		}

		return totalInserted;
	}

	@Override
	public long extract(long maxAmount, TransactionContext tx) {
		long totalExtracted = 0;
		for (EnergyStorage storage : getEnergyHandlers()) {
			totalExtracted += storage.extract(maxAmount - totalExtracted, tx);
			if (totalExtracted == maxAmount) {
				break;
			}
		}
		return totalExtracted;
	}

	@Override
	public long getAmount() {
		long totalEnergyStored = 0;
		for (EnergyStorage storage : getEnergyHandlers()) {
			totalEnergyStored += storage.getAmount();
		}
		return totalEnergyStored;
	}

	@Override
	public long getCapacity() {
		long totalMaxEnergy = 0;
		for (EnergyStorage storage : getEnergyHandlers()) {
			totalMaxEnergy += storage.getCapacity();
		}
		return totalMaxEnergy;
	}
}
