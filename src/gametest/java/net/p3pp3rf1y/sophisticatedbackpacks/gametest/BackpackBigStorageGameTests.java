package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import io.netty.buffer.Unpooled;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.common.gui.HighStackCountSynchronizer;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.network.SyncContainerStacksPayload;

/**
 * Big backpack performance numbers (PERF lines on stdout) and sparse-storage checks. Run with: ./gradlew runGameTest
 */
public class BackpackBigStorageGameTests {
	private static final int PLAYER_SLOT = 20;
	private static final int FILLED_SLOTS = 50;
	private static final int BROADCASTS = 100;
	private static final long MAX_MENU_PLUS_BROADCAST_MILLIS = 10_000;
	private static final int MAX_SPARSE_BYTES = 20 * 1024;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static void perf(String line) {
		System.out.println("PERF " + line);
	}

	private static String ms(long nanos) {
		return String.format(Locale.ROOT, "%.3f", nanos / 1_000_000D);
	}

	private static ServerPlayer playerWith(GameTestHelper helper, ItemStack backpack) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		// mock players spawn at 0,0,0 (unloaded chunk); move into the test structure
		var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5));
		player.setPos(pos.x, pos.y, pos.z);
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		return player;
	}

	/** Distinct stackable items, one per filled slot, so every filled slot holds a different kind. */
	private static List<Item> distinctItems(int count) {
		List<Item> items = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item != Items.AIR && new ItemStack(item).getMaxStackSize() == 64) {
				items.add(item);
				if (items.size() == count) {
					break;
				}
			}
		}
		check(items.size() == count, "not enough distinct 64-stack items: " + items.size());
		return items;
	}

	private static int sizeOfNbt(CompoundTag tag) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(bytes)) {
			NbtIo.write(tag, out);
		}
		return bytes.size();
	}

	private static void runBigStorage(GameTestHelper helper, int slots) throws IOException {
		ItemStack backpack = new ItemStack(ModItems.BACKPACK.get());
		backpack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), slots);
		BackpackWrapper.fromStack(backpack).getInventoryHandler();

		Storage<ItemVariant> storage = ItemStorage.ITEM.find(backpack, ContainerItemContext.withConstant(backpack));
		check(storage != null, "no ItemStorage.ITEM for backpack");
		try (Transaction tx = Transaction.openOuter()) {
			for (Item item : distinctItems(FILLED_SLOTS)) {
				check(storage.insert(ItemVariant.of(item), 64, tx) == 64, "insert of " + item + " not accepted");
			}
			tx.commit();
		}
		var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
		int filled = 0;
		for (int i = 0; i < handler.getSlotCount(); i++) {
			if (!handler.getStackInSlot(i).isEmpty()) {
				filled++;
			}
		}
		check(filled == FILLED_SLOTS, "expected " + FILLED_SLOTS + " filled slots, got " + filled);

		String label = "slots=" + slots;
		ServerPlayer player = playerWith(helper, backpack);

		// (a) server-side menu construction
		long t0 = System.nanoTime();
		BackpackContainer menu = new BackpackContainer(1, player,
				new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		long constructNanos = System.nanoTime() - t0;
		perf(label + " (a) menu construction ms=" + ms(constructNanos) + " menuSlots=" + menu.slots.size());

		// full-state sync first, then 100 consecutive broadcasts
		menu.setSynchronizer(new HighStackCountSynchronizer(player));
		menu.sendAllDataToRemote();
		long b0 = System.nanoTime();
		for (int i = 0; i < BROADCASTS; i++) {
			menu.broadcastChanges();
		}
		long broadcastNanos = System.nanoTime() - b0;
		double avgBroadcastMs = broadcastNanos / 1_000_000D / BROADCASTS;
		perf(String.format(Locale.ROOT, "%s (b) broadcastChanges x%d total ms=%s avg ms/call=%.4f", label, BROADCASTS, ms(broadcastNanos), avgBroadcastMs));
		check(constructNanos + broadcastNanos < MAX_MENU_PLUS_BROADCAST_MILLIS * 1_000_000L,
				label + ": menu + broadcasts took " + ms(constructNanos + broadcastNanos) + " ms");

		// (c) ItemStack.CODEC size and encode time for the backpack item
		var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		long e0 = System.nanoTime();
		CompoundTag stackTag = (CompoundTag) ItemStack.CODEC.encodeStart(ops, backpack).getOrThrow();
		long encodeNanos = System.nanoTime() - e0;
		int stackBytes = sizeOfNbt(stackTag);
		perf(label + " (c) ItemStack.CODEC encode ms=" + ms(encodeNanos) + " nbtBytes=" + stackBytes);

		// (c) the stored contents (BackpackStorage contents, ContainerContents.CODEC), where the 50 items actually live
		Optional<ContainerContents> contents = BackpackWrapper.fromStack(backpack).getCanonicalBackpackContents();
		check(contents.isPresent(), "backpack contents not found in storage");
		long c0 = System.nanoTime();
		CompoundTag contentsTag = (CompoundTag) ContainerContents.CODEC.encodeStart(ops, contents.get()).getOrThrow();
		long contentsEncodeNanos = System.nanoTime() - c0;
		int contentsBytes = sizeOfNbt(contentsTag);
		perf(label + " (c) ContainerContents.CODEC encode ms=" + ms(contentsEncodeNanos) + " nbtBytes=" + contentsBytes);
		check(contentsBytes < MAX_SPARSE_BYTES, label + ": stored contents are " + contentsBytes + " bytes, not sparse (limit " + MAX_SPARSE_BYTES + ")");

		// (d) initial full-sync packet payload (SyncContainerStacksPayload) for every menu slot
		List<ItemStack> slotStacks = menu.slots.stream().map(Slot::getItem).toList();
		SyncContainerStacksPayload payload = new SyncContainerStacksPayload(menu.containerId, 0, slotStacks, ItemStack.EMPTY);
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		long p0 = System.nanoTime();
		SyncContainerStacksPayload.STREAM_CODEC.encode(buf, payload);
		long payloadNanos = System.nanoTime() - p0;
		int payloadBytes = buf.readableBytes();
		buf.release();
		perf(label + " (d) full-sync SyncContainerStacksPayload encode ms=" + ms(payloadNanos) + " bytes=" + payloadBytes + " entries=" + slotStacks.size());

		helper.succeed();
	}

	@GameTest
	public void bigStorage5000Slots(GameTestHelper helper) throws IOException {
		runBigStorage(helper, 5000);
	}

	@GameTest
	public void bigStorage10240Slots(GameTestHelper helper) throws IOException {
		runBigStorage(helper, 10240);
	}
}
