package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Server-side runtime checks of the Fabric port. Run with: ./gradlew runGameTest
 */
public class BackpackGameTests {
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);

	private static Storage<ItemVariant> storageOf(ItemStack stack) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		if (storage == null) {
			throw new AssertionError("no ItemStorage.ITEM for backpack stack");
		}
		return storage;
	}

	private static ItemStack newBackpack() {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		// force contents uuid / wrapper creation so the item storage lookup is non-empty
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		return stack;
	}

	private static long count(Storage<ItemVariant> storage) {
		long total = 0;
		for (var view : storage) {
			if (view.getResource().equals(COBBLE)) {
				total += view.getAmount();
			}
		}
		return total;
	}

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	@GameTest
	public void itemRegistersAndSlotCounts(GameTestHelper helper) {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		check(!stack.isEmpty() && stack.getItem() instanceof BackpackItem, "backpack item missing");
		BackpackItem item = (BackpackItem) stack.getItem();
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		check(item.getNumberOfSlots() > 0, "no slots on item");
		check(wrapper.getInventoryHandler().getSlotCount() == item.getNumberOfSlots(),
				"inventory slots " + wrapper.getInventoryHandler().getSlotCount() + " != " + item.getNumberOfSlots());
		check(wrapper.getUpgradeHandler().getSlotCount() == item.getNumberOfUpgradeSlots(),
				"upgrade slots " + wrapper.getUpgradeHandler().getSlotCount() + " != " + item.getNumberOfUpgradeSlots());
		helper.succeed();
	}

	@GameTest
	public void insertCommit(GameTestHelper helper) {
		ItemStack stack = newBackpack();
		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 64, tx) == 64, "insert did not accept 64");
			tx.commit();
		}
		check(count(storageOf(stack)) == 64, "contents not present after commit: " + count(storageOf(stack)));
		helper.succeed();
	}

	@GameTest
	public void insertRollback(GameTestHelper helper) {
		ItemStack stack = newBackpack();
		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 64, tx) == 64, "insert did not accept 64");
			// no commit: closes -> aborts
		}
		check(count(storageOf(stack)) == 0, "rollback left items: " + count(storageOf(stack)));
		check(BackpackWrapper.fromStack(stack).getInventoryHandler().getStackInSlot(0).isEmpty(), "slot 0 not empty after rollback");
		helper.succeed();
	}

	@GameTest
	public void extract(GameTestHelper helper) {
		ItemStack stack = newBackpack();
		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			storage.insert(COBBLE, 40, tx);
			tx.commit();
		}
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.extract(COBBLE, 15, tx) == 15, "extract returned wrong amount");
			tx.commit();
		}
		check(count(storageOf(stack)) == 25, "remaining should be 25 but is " + count(storageOf(stack)));
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.extract(COBBLE, 100, tx) == 25, "extract of rest wrong");
			tx.commit();
		}
		check(count(storageOf(stack)) == 0, "not empty after full extract");
		helper.succeed();
	}

	@GameTest
	public void placedBlockStorage(GameTestHelper helper) {
		BlockPos rel = new BlockPos(1, 1, 1);
		helper.setBlock(rel, ModBlocks.BACKPACK.get());
		BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(rel));
		check(be instanceof net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity, "no backpack block entity: " + be);
		// a block set without going through BackpackItem has no backpack stack; assign one like placement does
		((net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity) be).setBackpack(new ItemStack(ModItems.BACKPACK.get()));
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(rel), null);
		check(storage != null, "ItemStorage.SIDED.find returned null");
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 10, tx) == 10, "block storage did not accept items");
			tx.commit();
		}
		check(count(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(rel), null)) == 10, "block contents missing");
		helper.succeed();
	}

	@GameTest
	public void stackCodecRoundTrip(GameTestHelper helper) {
		ItemStack stack = newBackpack();
		try (Transaction tx = Transaction.openOuter()) {
			storageOf(stack).insert(COBBLE, 32, tx);
			tx.commit();
		}
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		var json = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
		ItemStack decoded = ItemStack.CODEC.parse(ops, json).getOrThrow();
		check(decoded != stack && decoded.getItem() == stack.getItem(), "decode produced wrong item");
		check(count(storageOf(decoded)) == 32, "contents lost in round trip: " + count(storageOf(decoded)));
		helper.succeed();
	}
}
