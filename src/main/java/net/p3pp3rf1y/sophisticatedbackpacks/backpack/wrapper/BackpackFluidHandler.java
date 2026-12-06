package net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageFluidHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Amounts are Fabric droplets (FluidConstants.BUCKET = 81000 per bucket).
public class BackpackFluidHandler implements IStorageFluidHandler {
	private final IStorageWrapper backpackWrapper;

	public BackpackFluidHandler(IStorageWrapper backpackWrapper) {
		this.backpackWrapper = backpackWrapper;
	}

	@Override
	public int getSlotCount() {
		return getAllTanks().size();
	}

	@Override
	public SingleSlotStorage<FluidVariant> getSlot(int slot) {
		return new TankSlot(slot);
	}

	@Override
	public Iterator<StorageView<FluidVariant>> iterator() {
		List<StorageView<FluidVariant>> slots = new ArrayList<>();
		for (int i = 0; i < getSlotCount(); i++) {
			slots.add(getSlot(i));
		}
		return slots.iterator();
	}

	@Override
	public FluidVariant getResource(int index) {
		return isInvalidTank(index) ? FluidVariant.blank() : getAllTanks().get(index).getResource();
	}

	@Override
	public long getAmountAsLong(int index) {
		return isInvalidTank(index) ? 0 : getAllTanks().get(index).getAmount();
	}

	private List<TankUpgradeWrapper> getAllTanks() {
		return backpackWrapper.getUpgradeHandler().getTypeWrappers(TankUpgradeItem.TYPE);
	}

	public long getCapacityAsLong(int index, FluidVariant resource) {
		return isInvalidTank(index) || !matches(resource, getAllTanks().get(index)) ? 0 : getAllTanks().get(index).getCapacity();
	}

	public boolean isValid(int index, FluidVariant resource) {
		if (isInvalidTank(index)) {
			return false;
		}

		FluidVariant contents = getAllTanks().get(index).getResource();
		return contents.isBlank() || resource.equals(contents);
	}

	private static boolean matches(FluidVariant resource, TankUpgradeWrapper tank) {
		return resource.equals(tank.getResource());
	}

	@Override
	public long insert(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		if (shouldVoid(resource, VoidType.ALWAYS)) {
			return amount;
		}

		if (shouldVoid(resource, VoidType.SLOT_OVERFLOW)) {
			insertOneTank(resource, amount, tx, ignoreInOutLimit);
			return amount;
		}

		long inserted = insertAllTanks(resource, amount, tx, ignoreInOutLimit);
		return inserted == amount || !shouldVoid(resource, VoidType.STORAGE_OVERFLOW) ? inserted : amount;
	}

	@Override
	public long insert(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		return insert(resource, amount, tx, ignoreInOutLimit);
	}

	@Override
	public long extract(int index, FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		return extract(resource, amount, tx, ignoreInOutLimit);
	}

	@Override
	public long extract(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long extracted = 0;
		long toExtract = amount;
		for (TankUpgradeWrapper tank : getAllTanks()) {
			extracted += tank.extract(resource, toExtract, tx, ignoreInOutLimit);
			if (extracted >= amount) {
				return amount;
			}
			toExtract = amount - extracted;
		}
		return extracted;
	}

	private boolean isInvalidTank(int tank) {
		return tank < 0 || tank >= getSlotCount();
	}

	private long insertOneTank(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		for (TankUpgradeWrapper tank : getAllTanks()) {
			if (matches(resource, tank)) {
				return tank.insert(resource, amount, tx, ignoreInOutLimit);
			}
		}
		for (TankUpgradeWrapper tank : getAllTanks()) {
			if (tank.getResource().isBlank()) {
				return tank.insert(resource, amount, tx, ignoreInOutLimit);
			}
		}
		return 0;
	}

	private long insertAllTanks(FluidVariant resource, long amount, TransactionContext tx, boolean ignoreInOutLimit) {
		long inserted = 0;
		for (TankUpgradeWrapper tank : getAllTanks()) {
			inserted += tank.insert(resource, amount - inserted, tx, ignoreInOutLimit);
			if (inserted == amount) {
				return amount;
			}
		}
		return inserted;
	}

	private boolean shouldVoid(FluidVariant resource, VoidType voidType) {
		for (VoidUpgradeWrapper voidUpgrade : backpackWrapper.getUpgradeHandler().getTypeWrappers(VoidUpgradeItem.TYPE)) {
			if (voidUpgrade.shouldVoidFluid(resource, voidType)) {
				return true;
			}
		}
		return false;
	}

	private class TankSlot implements SingleSlotStorage<FluidVariant> {
		private final int index;

		private TankSlot(int index) {
			this.index = index;
		}

		@Override
		public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			if (isInvalidTank(index) || !isValid(index, resource)) {
				return 0;
			}
			return getAllTanks().get(index).insert(resource, maxAmount, transaction, false);
		}

		@Override
		public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
			if (isInvalidTank(index)) {
				return 0;
			}
			return getAllTanks().get(index).extract(resource, maxAmount, transaction, false);
		}

		@Override
		public boolean isResourceBlank() {
			return getResource().isBlank();
		}

		@Override
		public FluidVariant getResource() {
			return BackpackFluidHandler.this.getResource(index);
		}

		@Override
		public long getAmount() {
			return getAmountAsLong(index);
		}

		@Override
		public long getCapacity() {
			return isInvalidTank(index) ? 0 : getAllTanks().get(index).getCapacity();
		}
	}
}
