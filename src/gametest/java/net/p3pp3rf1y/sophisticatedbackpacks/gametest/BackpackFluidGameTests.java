package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pump.PumpUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeWrapper;

/**
 * Server-side runtime checks of the fluid side (Fabric FluidVariant / droplets, FluidConstants.BUCKET = 81000).
 */
public class BackpackFluidGameTests {
	private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
	private static final long MILLIBUCKET = FluidConstants.BUCKET / 1000;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static ItemStack newTankBackpack() {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.TANK_UPGRADE.get()));
		return stack;
	}

	private static SingleStackStorage holderOf(ItemStack initial) {
		return new SingleStackStorage() {
			private ItemStack stack = initial;

			@Override
			protected ItemStack getStack() {
				return stack;
			}

			@Override
			protected void setStack(ItemStack newStack) {
				stack = newStack;
			}
		};
	}

	private static Storage<FluidVariant> itemFluid(SingleStackStorage holder) {
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(holder.getResource().toStack(), ContainerItemContext.ofSingleSlot(holder));
		if (storage == null) {
			throw new AssertionError("no FluidStorage.ITEM for " + holder.getResource());
		}
		return storage;
	}

	/** A single tank operation moves at most max(1 bucket, maxInputOutput*rows) like the original, so fill bucket by bucket. */
	private static void fill(Storage<FluidVariant> storage, FluidVariant fluid, long amount) {
		long left = amount;
		while (left > 0) {
			try (Transaction tx = Transaction.openOuter()) {
				long inserted = storage.insert(fluid, left, tx);
				check(inserted > 0, "could not fill " + amount + ", left " + left);
				left -= inserted;
				tx.commit();
			}
		}
	}

	private static long amountOf(Storage<FluidVariant> storage, FluidVariant fluid) {
		long total = 0;
		for (StorageView<FluidVariant> view : storage) {
			if (view.getResource().equals(fluid)) {
				total += view.getAmount();
			}
		}
		return total;
	}

	private static long tankAmount(ItemStack backpack) {
		TankUpgradeWrapper tank = BackpackWrapper.fromStack(backpack).getUpgradeHandler()
				.getTypeWrappers(net.p3pp3rf1y.sophisticatedcore.upgrades.tank.TankUpgradeItem.TYPE).get(0);
		return tank.getAmount();
	}

	private static long expectedCapacity(ItemStack backpack) {
		// original: capacityPerSlotRow (default 4000 mB) * rows, stack multiplier 1; now in droplets
		return 4000L * MILLIBUCKET * BackpackWrapper.fromStack(backpack).getNumberOfSlotRows();
	}

	@GameTest
	public void noTankNoItemFluidStorage(GameTestHelper helper) {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		check(FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) == null, "fluid storage without tank upgrade");
		helper.succeed();
	}

	@GameTest
	public void itemInsertCommitAndCapacity(GameTestHelper helper) {
		SingleStackStorage holder = holderOf(newTankBackpack());
		long capacity = expectedCapacity(holder.getResource().toStack());
		check(capacity > 0, "zero expected capacity");

		long total = 0;
		for (int i = 0; i < 10000 && total < capacity + FluidConstants.BUCKET; i++) {
			try (Transaction tx = Transaction.openOuter()) {
				long inserted = itemFluid(holder).insert(WATER, Long.MAX_VALUE / 2, tx);
				if (inserted == 0) {
					break;
				}
				total += inserted;
				tx.commit();
			}
		}
		check(total == capacity, "inserted total " + total + " != tank capacity " + capacity);
		check(amountOf(itemFluid(holder), WATER) == capacity, "stored amount " + amountOf(itemFluid(holder), WATER));
		check(tankAmount(holder.getResource().toStack()) == capacity, "wrapper tank amount " + tankAmount(holder.getResource().toStack()));
		for (StorageView<FluidVariant> view : itemFluid(holder)) {
			check(view.getCapacity() == capacity, "view capacity " + view.getCapacity() + " != " + capacity);
		}
		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).insert(WATER, FluidConstants.BUCKET, tx) == 0, "full tank accepted more");
			check(itemFluid(holder).insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET, tx) == 0, "tank with water accepted lava");
		}
		helper.succeed();
	}

	@GameTest
	public void itemInsertExactBucket(GameTestHelper helper) {
		SingleStackStorage holder = holderOf(newTankBackpack());
		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).insert(WATER, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "bucket not accepted");
			tx.commit();
		}
		check(amountOf(itemFluid(holder), WATER) == 81000, "amount " + amountOf(itemFluid(holder), WATER));
		check(tankAmount(holder.getResource().toStack()) == 81000, "persisted amount " + tankAmount(holder.getResource().toStack()));
		helper.succeed();
	}

	@GameTest
	public void rollbackInsertAndExtract(GameTestHelper helper) {
		SingleStackStorage holder = holderOf(newTankBackpack());
		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).insert(WATER, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "insert failed");
			check(amountOf(itemFluid(holder), WATER) == FluidConstants.BUCKET, "not visible inside transaction");
		}
		check(amountOf(itemFluid(holder), WATER) == 0, "insert rollback left fluid: " + amountOf(itemFluid(holder), WATER));
		check(tankAmount(holder.getResource().toStack()) == 0, "insert rollback persisted fluid");

		fill(itemFluid(holder), WATER, 2 * FluidConstants.BUCKET);
		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).extract(WATER, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "extract failed");
		}
		check(amountOf(itemFluid(holder), WATER) == 2 * FluidConstants.BUCKET, "extract rollback: " + amountOf(itemFluid(holder), WATER));
		check(tankAmount(holder.getResource().toStack()) == 2 * FluidConstants.BUCKET, "extract rollback persisted");

		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).extract(WATER, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "extract failed");
			tx.commit();
		}
		check(amountOf(itemFluid(holder), WATER) == FluidConstants.BUCKET, "after extract: " + amountOf(itemFluid(holder), WATER));
		try (Transaction tx = Transaction.openOuter()) {
			check(itemFluid(holder).extract(WATER, 10 * FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "extract of rest wrong");
			tx.commit();
		}
		check(amountOf(itemFluid(holder), WATER) == 0 && tankAmount(holder.getResource().toStack()) == 0, "not empty");
		helper.succeed();
	}

	@GameTest
	public void placedBlockFluidStorage(GameTestHelper helper) {
		BlockPos rel = new BlockPos(1, 1, 1);
		helper.setBlock(rel, ModBlocks.BACKPACK.get());
		BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(rel));
		check(be instanceof BackpackBlockEntity, "no backpack block entity: " + be);
		((BackpackBlockEntity) be).setBackpack(newTankBackpack());
		BlockPos abs = helper.absolutePos(rel);
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), abs, null);
		check(storage != null, "FluidStorage.SIDED.find returned null");
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(WATER, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET, "block storage did not accept a bucket");
		}
		check(amountOf(FluidStorage.SIDED.find(helper.getLevel(), abs, null), WATER) == 0, "block rollback failed");
		fill(storage, WATER, 3 * FluidConstants.BUCKET);
		check(amountOf(FluidStorage.SIDED.find(helper.getLevel(), abs, null), WATER) == 3 * FluidConstants.BUCKET, "block contents missing");
		helper.succeed();
	}

	@GameTest
	public void waterBucketFillsAndEmptiesTank(GameTestHelper helper) {
		SingleStackStorage backpack = holderOf(newTankBackpack());
		SingleStackStorage bucket = holderOf(new ItemStack(Items.WATER_BUCKET));
		try (Transaction tx = Transaction.openOuter()) {
			long moved = StorageUtil.move(itemFluid(bucket), itemFluid(backpack), f -> true, Long.MAX_VALUE, tx);
			check(moved == FluidConstants.BUCKET, "moved " + moved + " from water bucket into tank");
			tx.commit();
		}
		check(bucket.getResource().toStack().is(Items.BUCKET), "bucket not empty after transfer: " + bucket.getResource());
		check(amountOf(itemFluid(backpack), WATER) == FluidConstants.BUCKET, "tank amount " + amountOf(itemFluid(backpack), WATER));

		try (Transaction tx = Transaction.openOuter()) {
			long moved = StorageUtil.move(itemFluid(backpack), itemFluid(bucket), f -> true, Long.MAX_VALUE, tx);
			check(moved == FluidConstants.BUCKET, "moved " + moved + " from tank into empty bucket");
			tx.commit();
		}
		check(bucket.getResource().toStack().is(Items.WATER_BUCKET), "bucket not filled: " + bucket.getResource());
		check(amountOf(itemFluid(backpack), WATER) == 0, "tank not drained");
		helper.succeed();
	}

	@GameTest
	public void xpBucketFillsAndEmptiesTank(GameTestHelper helper) {
		FluidVariant xp = FluidVariant.of(ModFluids.XP_STILL.get());
		SingleStackStorage backpack = holderOf(newTankBackpack());
		SingleStackStorage bucket = holderOf(new ItemStack(ModFluids.XP_BUCKET.get()));
		try (Transaction tx = Transaction.openOuter()) {
			long moved = StorageUtil.move(itemFluid(bucket), itemFluid(backpack), f -> true, Long.MAX_VALUE, tx);
			check(moved == FluidConstants.BUCKET, "moved " + moved + " from xp bucket into tank");
			tx.commit();
		}
		check(bucket.getResource().toStack().is(Items.BUCKET), "xp bucket not empty after transfer");
		check(amountOf(itemFluid(backpack), xp) == FluidConstants.BUCKET, "xp tank amount");
		try (Transaction tx = Transaction.openOuter()) {
			long moved = StorageUtil.move(itemFluid(backpack), itemFluid(bucket), f -> true, Long.MAX_VALUE, tx);
			check(moved == FluidConstants.BUCKET, "moved " + moved + " from tank into empty bucket");
			tx.commit();
		}
		check(bucket.getResource().toStack().is(ModFluids.XP_BUCKET.get()), "bucket not xp bucket: " + bucket.getResource());
		check(amountOf(itemFluid(backpack), xp) == 0, "xp tank not drained");
		helper.succeed();
	}

	@GameTest
	public void stackCodecRoundTrip(GameTestHelper helper) {
		SingleStackStorage holder = holderOf(newTankBackpack());
		fill(itemFluid(holder), WATER, 3 * FluidConstants.BUCKET);
		ItemStack stack = holder.getResource().toStack();
		long before = tankAmount(stack);
		check(before > 0, "nothing stored");
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		var json = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
		ItemStack decoded = ItemStack.CODEC.parse(ops, json).getOrThrow();
		check(decoded != stack && decoded.getItem() == stack.getItem(), "decode produced wrong item");
		check(tankAmount(decoded) == before, "tank amount lost: " + tankAmount(decoded) + " != " + before);
		check(amountOf(itemFluid(holderOf(decoded)), WATER) == before, "item storage lost fluid");
		helper.succeed();
	}

	private static BackpackBlockEntity placePumpBackpack(GameTestHelper helper, BlockPos rel, boolean input) {
		helper.setBlock(rel, ModBlocks.BACKPACK.get());
		BackpackBlockEntity be = (BackpackBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
		ItemStack stack = new ItemStack(ModItems.IRON_BACKPACK.get());
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		var upgrades = BackpackWrapper.fromStack(stack).getUpgradeHandler();
		upgrades.setStackInSlot(0, new ItemStack(ModItems.TANK_UPGRADE.get()));
		upgrades.setStackInSlot(1, new ItemStack(ModItems.PUMP_UPGRADE.get()));
		be.setBackpack(stack);
		PumpUpgradeWrapper pump = be.getBackpackWrapper().getUpgradeHandler().getTypeWrappers(ModItems.PUMP_UPGRADE.get().getType()).get(0);
		pump.setIsInput(input);
		pump.setInteractWithWorld(true);
		return be;
	}

	@GameTest
	public void pumpPullsSourceBlockFromWorld(GameTestHelper helper) {
		BlockPos rel = new BlockPos(1, 1, 1);
		BackpackBlockEntity be = placePumpBackpack(helper, rel, true);
		BlockPos water = rel.above();
		helper.setBlock(water, Blocks.WATER);
		check(helper.getLevel().getFluidState(helper.absolutePos(water)).isSource(), "water source setup failed");
		PumpUpgradeWrapper pump = be.getBackpackWrapper().getUpgradeHandler().getTypeWrappers(ModItems.PUMP_UPGRADE.get().getType()).get(0);
		pump.tick(null, helper.getLevel(), helper.absolutePos(rel));
		long amount = amountOf(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(rel), null), WATER);
		check(amount == FluidConstants.BUCKET, "pump tank amount " + amount);
		check(helper.getLevel().getFluidState(helper.absolutePos(water)).isEmpty(), "source block not removed");
		helper.succeed();
	}

	@GameTest
	public void pumpPlacesSourceBlockIntoWorld(GameTestHelper helper) {
		BlockPos rel = new BlockPos(1, 1, 1);
		BackpackBlockEntity be = placePumpBackpack(helper, rel, false);
		fill(be.getBackpackWrapper().getFluidHandler().orElseThrow(), WATER, 2 * FluidConstants.BUCKET);
		PumpUpgradeWrapper pump = be.getBackpackWrapper().getUpgradeHandler().getTypeWrappers(ModItems.PUMP_UPGRADE.get().getType()).get(0);
		pump.tick(null, helper.getLevel(), helper.absolutePos(rel));
		int placed = 0;
		for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
			if (helper.getLevel().getFluidState(helper.absolutePos(rel).relative(dir)).isSource()) {
				placed++;
				check(dir != net.minecraft.core.Direction.UP, "fluid placed above the backpack");
			}
		}
		check(placed == 1, "expected exactly one placed source block, got " + placed);
		long left = amountOf(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(rel), null), WATER);
		check(left == FluidConstants.BUCKET, "tank should have one bucket left, has " + left);
		helper.succeed();
	}
}
