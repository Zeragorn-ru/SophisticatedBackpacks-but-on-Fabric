package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

public class InceptionFluidHandler implements IStorageFluidHandler, InceptionHandler {
	@Nullable
	private final IStorageFluidHandler wrappedFluidHandler;
	private final InventoryOrder inventoryOrder;
	private final SubBackpacksHandler subBackpacksHandler;
	private IStorageFluidHandler[] fluidHandlers;
	protected int[] baseIndex;
	protected int tankCount;
	private boolean handlersInvalidated;
	private final Consumer<Collection<IStorageWrapper>> refreshListener = subBackpacks -> refreshHandlers();
	private final Runnable upgradeCachesInvalidatedListener = () -> handlersInvalidated = true;

	public InceptionFluidHandler(@Nullable IStorageFluidHandler wrappedFluidHandler, InventoryOrder inventoryOrder, SubBackpacksHandler subBackpacksHandler) {
		this.wrappedFluidHandler = wrappedFluidHandler;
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
		List<IStorageFluidHandler> handlers = new ArrayList<>();
		if (wrappedFluidHandler != null && inventoryOrder == InventoryOrder.MAIN_FIRST) {
			handlers.add(wrappedFluidHandler);
		}
		subBackpacksHandler.getSubBackpacks().forEach(sbp -> sbp.getFluidHandler().ifPresent(handlers::add));
		if (wrappedFluidHandler != null && inventoryOrder == InventoryOrder.INCEPTED_FIRST) {
			handlers.add(wrappedFluidHandler);
		}
		fluidHandlers = handlers.toArray(new IStorageFluidHandler[]{});
		baseIndex = new int[fluidHandlers.length];
		int index = 0;
		for (int i = 0; i < fluidHandlers.length; i++) {
			index += fluidHandlers[i].size();
			baseIndex[i] = index;
		}
		tankCount = index;
		handlersInvalidated = false;
	}

	private void refreshHandlersIfNeeded() {
		if (handlersInvalidated) {
			refreshHandlers();
		}
	}

	@Override
	public int getSlotCount() {
		refreshHandlersIfNeeded();
		return tankCount;
	}

	@Override
	public Iterator<StorageView<FluidVariant>> iterator() {
		List<StorageView<FluidVariant>> views = new ArrayList<>();
		for (int i = 0; i < getSlotCount(); i++) {
			views.add(getSlot(i));
		}
		return views.iterator();
	}

	private int getHandlerIndexForTank(int slot) {
		refreshHandlersIfNeeded();
		if (slot < 0) {
			return -1;
		}

		for (int i = 0; i < baseIndex.length; i++) {
			if (slot - baseIndex[i] < 0) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public SingleSlotStorage<FluidVariant> getSlot(int slot) {
		int handlerIndex = getHandlerIndexForTank(slot);
		if (handlerIndex < 0 || handlerIndex >= fluidHandlers.length) {
			throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + getSlotCount() + ")");
		}
		return fluidHandlers[handlerIndex].getSlot(getIndexInHandler(slot, handlerIndex));
	}

	protected int getIndexInHandler(int overallIndex, int handlerIndex) {
		if (handlerIndex <= 0 || handlerIndex >= baseIndex.length) {
			return overallIndex;
		}
		return overallIndex - baseIndex[handlerIndex - 1];
	}

	@Override
	public long insert(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		int handlerIndex = getHandlerIndexForTank(index);
		if (handlerIndex < 0 || handlerIndex >= fluidHandlers.length) {
			return 0;
		}
		return fluidHandlers[handlerIndex].insert(getIndexInHandler(index, handlerIndex), resource, amount, tx, ignoreInOutLimit);
	}

	@Override
	public long extract(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		int handlerIndex = getHandlerIndexForTank(index);
		if (handlerIndex < 0 || handlerIndex >= fluidHandlers.length) {
			return 0;
		}
		return fluidHandlers[handlerIndex].extract(getIndexInHandler(index, handlerIndex), resource, amount, tx, ignoreInOutLimit);
	}
}
