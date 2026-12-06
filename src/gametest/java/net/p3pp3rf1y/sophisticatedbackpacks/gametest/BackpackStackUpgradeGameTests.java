package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.network.SyncSlotStackPayload;
import net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeItem;

/**
 * Stack upgrade limits with more than 1,000,000 items of one kind, Fabric Storage transactions and codec round trips.
 * Run with: ./gradlew runGameTest
 */
public class BackpackStackUpgradeGameTests {
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);
	private static final int COBBLE_STACK = 64;
	private static final int TIER4_ONLY_SLOT_LIMIT = 262_144; // 16 * 16 * 16 * 64
	private static final int MILLION = 1_000_000;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static Storage<ItemVariant> storageOf(ItemStack stack) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		if (storage == null) {
			throw new AssertionError("no ItemStorage.ITEM for backpack stack");
		}
		return storage;
	}

	/** Upgrades are set directly (like BackpackUpgradeGameTests) so the stack-size check of the install path does not hide the limit math. */
	private static ItemStack backpackWithStackUpgrades(Item backpack, Item... upgrades) {
		ItemStack stack = new ItemStack(backpack);
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler(); // creates the contents, so the upgrade handler has slots
		for (int i = 0; i < upgrades.length; i++) {
			wrapper.getUpgradeHandler().setStackInSlot(i, new ItemStack(upgrades[i]));
		}
		return stack;
	}

	private static long cobbleCount(ItemStack stack) {
		long total = 0;
		for (var view : storageOf(stack)) {
			if (view.getResource().equals(COBBLE)) {
				total += view.getAmount();
			}
		}
		return total;
	}

	private static int slotLimit(ItemStack stack) {
		return StackUpgradeItem.getInventorySlotLimit(BackpackWrapper.fromStack(stack));
	}

	private static int insertCobble(ItemStack stack, long amount) {
		try (Transaction tx = Transaction.openOuter()) {
			long accepted = storageOf(stack).insert(COBBLE, amount, tx);
			tx.commit();
			return (int) accepted;
		}
	}

	private static int nonEmptySlots(ItemStack stack) {
		var handler = BackpackWrapper.fromStack(stack).getInventoryHandler();
		int nonEmpty = 0;
		for (int i = 0; i < handler.getSlotCount(); i++) {
			if (!handler.getStackInSlot(i).isEmpty()) {
				nonEmpty++;
			}
		}
		return nonEmpty;
	}

	private static int maxSlotCount(ItemStack stack) {
		var handler = BackpackWrapper.fromStack(stack).getInventoryHandler();
		int max = 0;
		for (int i = 0; i < handler.getSlotCount(); i++) {
			max = Math.max(max, handler.getStackInSlot(i).getCount());
		}
		return max;
	}

	private static ItemStack strongestNetheriteBackpack() {
		// netherite has 7 upgrade slots; 3 is the per-storage cap of the stack upgrade group, so the best real stack is 3 x tier 4
		return backpackWithStackUpgrades(ModItems.NETHERITE_BACKPACK.get(), ModItems.STACK_UPGRADE_TIER_4.get(), ModItems.STACK_UPGRADE_TIER_4.get(),
				ModItems.STACK_UPGRADE_TIER_4.get());
	}

	@GameTest
	public void multipliersMatchConfiguredTiers(GameTestHelper helper) {
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_STARTER_TIER.get()).getStackSizeMultiplier() == 1.5D, "starter tier is not 1.5x");
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_TIER_1.get()).getStackSizeMultiplier() == 2D, "tier 1 is not 2x");
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_TIER_2.get()).getStackSizeMultiplier() == 4D, "tier 2 is not 4x");
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_TIER_3.get()).getStackSizeMultiplier() == 8D, "tier 3 is not 8x");
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_TIER_4.get()).getStackSizeMultiplier() == 16D, "tier 4 is not 16x");
		check(((StackUpgradeItem) ModItems.STACK_UPGRADE_OMEGA_TIER.get()).getStackSizeMultiplier() == Integer.MAX_VALUE, "omega is not MAX_VALUE");
		check(slotLimit(new ItemStack(ModItems.NETHERITE_BACKPACK.get())) == 64, "no upgrade should mean 64 per slot");
		check(slotLimit(strongestNetheriteBackpack()) == TIER4_ONLY_SLOT_LIMIT, "3 x tier 4 limit is not 262144: " + slotLimit(strongestNetheriteBackpack()));
		check(slotLimit(backpackWithStackUpgrades(ModItems.NETHERITE_BACKPACK.get(), ModItems.STACK_UPGRADE_STARTER_TIER.get(),
				ModItems.STACK_UPGRADE_TIER_4.get(), ModItems.STACK_UPGRADE_TIER_4.get())) == 384 * 64,
				"starter + 2 x tier 4 is not 384x");
		check(slotLimit(backpackWithStackUpgrades(ModItems.NETHERITE_BACKPACK.get(), ModItems.STACK_UPGRADE_OMEGA_TIER.get(),
				ModItems.STACK_UPGRADE_TIER_4.get(), ModItems.STACK_UPGRADE_TIER_4.get())) == Integer.MAX_VALUE,
				"omega combination did not saturate at Integer.MAX_VALUE");
		helper.succeed();
	}

	@GameTest
	public void millionCobbleAcrossSlotsCommitted(GameTestHelper helper) {
		ItemStack stack = strongestNetheriteBackpack();
		int accepted = insertCobble(stack, MILLION + 1000);
		check(accepted == MILLION + 1000, "insert accepted " + accepted + ", expected " + (MILLION + 1000));
		check(cobbleCount(stack) == MILLION + 1000, "stored " + cobbleCount(stack) + " after commit");

		int slotsUsed = nonEmptySlots(stack);
		check(slotsUsed == (MILLION + 1000 + TIER4_ONLY_SLOT_LIMIT - 1) / TIER4_ONLY_SLOT_LIMIT,
				"used " + slotsUsed + " slots for 1,001,000 cobble, expected 4");
		check(maxSlotCount(stack) == TIER4_ONLY_SLOT_LIMIT, "fullest slot holds " + maxSlotCount(stack) + ", expected 262144");
		helper.succeed();
	}

	@GameTest
	public void partialExtractAndRollback(GameTestHelper helper) {
		ItemStack stack = strongestNetheriteBackpack();
		insertCobble(stack, MILLION);
		check(cobbleCount(stack) == MILLION, "setup insert failed: " + cobbleCount(stack));

		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			long extracted = storage.extract(COBBLE, 300_000L, tx);
			check(extracted == 300_000L, "extract returned " + extracted);
			tx.commit();
		}
		check(cobbleCount(stack) == 700_000L, "after committed extract: " + cobbleCount(stack));

		try (Transaction tx = Transaction.openOuter()) {
			check(storage.extract(COBBLE, 1_000L, tx) == 1_000L, "rollback extract not accepted");
			// no commit: closing the transaction aborts it
		}
		check(cobbleCount(stack) == 700_000L, "rolled back extract changed contents: " + cobbleCount(stack));

		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 5_000L, tx) == 5_000L, "rollback insert not accepted");
		}
		check(cobbleCount(stack) == 700_000L, "rolled back insert changed contents: " + cobbleCount(stack));
		helper.succeed();
	}

	@GameTest
	public void codecRoundTripKeepsMillionAndUpgrades(GameTestHelper helper) {
		ItemStack stack = strongestNetheriteBackpack();
		insertCobble(stack, MILLION);

		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		var tag = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
		ItemStack decoded = ItemStack.CODEC.parse(ops, tag).getOrThrow();

		check(cobbleCount(decoded) == MILLION, "codec round trip stored " + cobbleCount(decoded) + ", expected 1000000");
		check(slotLimit(decoded) == TIER4_ONLY_SLOT_LIMIT, "codec round trip lost the stack upgrades: limit " + slotLimit(decoded));
		check(nonEmptySlots(decoded) == 4, "codec round trip changed slot usage: " + nonEmptySlots(decoded));
		helper.succeed();
	}

	@GameTest
	public void omegaTierNearIntMaxDoesNotOverflow(GameTestHelper helper) {
		ItemStack stack = backpackWithStackUpgrades(ModItems.NETHERITE_BACKPACK.get(), ModItems.STACK_UPGRADE_OMEGA_TIER.get(),
				ModItems.STACK_UPGRADE_TIER_4.get(), ModItems.STACK_UPGRADE_TIER_4.get());
		check(slotLimit(stack) == Integer.MAX_VALUE, "omega limit is " + slotLimit(stack));

		int accepted = insertCobble(stack, Integer.MAX_VALUE);
		check(accepted == Integer.MAX_VALUE, "insert of Integer.MAX_VALUE accepted " + accepted);
		check(maxSlotCount(stack) == Integer.MAX_VALUE, "first slot holds " + maxSlotCount(stack) + ", expected Integer.MAX_VALUE");
		check(cobbleCount(stack) == Integer.MAX_VALUE, "total after MAX insert: " + cobbleCount(stack));

		int more = insertCobble(stack, 1);
		check(more == 1, "one more item was not accepted into the next slot");
		long total = cobbleCount(stack);
		check(total == (long) Integer.MAX_VALUE + 1L, "total overflowed or lost items: " + total);

		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Codec<ItemStack> codec = ItemStack.CODEC;
		ItemStack decoded = codec.parse(ops, codec.encodeStart(ops, stack).getOrThrow()).getOrThrow();
		check(cobbleCount(decoded) == (long) Integer.MAX_VALUE + 1L, "codec round trip lost amount above int range: " + cobbleCount(decoded));

		// network sync of a single slot must carry a full int count (ItemStack.OPTIONAL_STREAM_CODEC writes the count as VarInt)
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		SyncSlotStackPayload.STREAM_CODEC.encode(buf, new SyncSlotStackPayload(1, 0, 0, new ItemStack(Items.COBBLESTONE, Integer.MAX_VALUE)));
		int synced = SyncSlotStackPayload.STREAM_CODEC.decode(buf).stack().getCount();
		buf.release();
		check(synced == Integer.MAX_VALUE, "slot sync payload carried count " + synced);
		helper.succeed();
	}
}
