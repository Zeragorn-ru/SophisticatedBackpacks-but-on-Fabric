package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.common.gui.HighStackCountSynchronizer;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.network.SyncSlotRangePayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncSlotStackPayload;
import net.p3pp3rf1y.sophisticatedcore.network.SyncWindowedModePayload;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;

/** Windowed network sync of big storages: only slots inside the client's view window are synchronized. */
public class BackpackWindowedSyncGameTests {
	private static final int PLAYER_SLOT = 20;
	private static final int SLOTS = 5000;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static BackpackContainer open(GameTestHelper helper, List<CustomPacketPayload> sent) {
		ItemStack backpack = new ItemStack(ModItems.BACKPACK.get());
		backpack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), SLOTS);
		var handler = BackpackWrapper.fromStack(backpack).getInventoryHandler();
		handler.setStackInSlot(10, new ItemStack(Items.DIAMOND, 5));
		handler.setStackInSlot(3000, new ItemStack(Items.EMERALD, 7));
		handler.setStackInSlot(4500, new ItemStack(Items.GOLD_INGOT, 2));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5));
		player.setPos(pos.x, pos.y, pos.z);
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		HighStackCountSynchronizer.sendObserver = (p, payload) -> sent.add(payload);
		menu.setSynchronizer(new HighStackCountSynchronizer(player));
		menu.sendAllDataToRemote();
		return menu;
	}

	private static <T> List<T> of(List<CustomPacketPayload> sent, Class<T> type) {
		List<T> out = new ArrayList<>();
		for (CustomPacketPayload p : sent) {
			if (type.isInstance(p)) {
				out.add(type.cast(p));
			}
		}
		return out;
	}

	@GameTest
	public void windowedSyncOnlySendsWindow(GameTestHelper helper) {
		List<CustomPacketPayload> sent = new ArrayList<>();
		try {
			StorageContainerMenuBase.windowedSyncThresholdOverride = null;
			BackpackContainer menu = open(helper, sent);
			check(menu.isWindowedSync(), "5000 slots must be windowed with default threshold");
			check(!of(sent, SyncWindowedModePayload.class).isEmpty(), "windowed mode announcement missing");
			menu.broadcastChanges();
			sent.clear();

			// change inside the initial window (slot 10) is synced, change outside (slot 3000) is not
			menu.getSlot(10).set(new ItemStack(Items.DIAMOND, 9));
			menu.getSlot(3000).set(new ItemStack(Items.EMERALD, 9));
			menu.broadcastChanges();
			List<SyncSlotStackPayload> stackSyncs = of(sent, SyncSlotStackPayload.class);
			check(stackSyncs.size() == 1 && stackSyncs.getFirst().slotNumber() == 10, "expected exactly slot 10 synced, got " + stackSyncs);
			sent.clear();

			// player inventory slots are still synced
			int playerSlot = -1;
			for (Slot slot : menu.slots) {
				if (slot.container instanceof net.minecraft.world.entity.player.Inventory && slot.getContainerSlot() == 3) {
					playerSlot = slot.index;
				}
			}
			check(playerSlot >= SLOTS, "player slot not found");
			menu.getSlot(playerSlot).set(new ItemStack(Items.APPLE, 2));
			menu.broadcastChanges();
			stackSyncs = of(sent, SyncSlotStackPayload.class);
			check(stackSyncs.size() == 1 && stackSyncs.getFirst().slotNumber() == playerSlot, "player slot not synced: " + stackSyncs);
			sent.clear();

			// same window again: nothing newly entered
			menu.setViewWindow(new int[] {0, 180});
			check(of(sent, SyncSlotRangePayload.class).isEmpty(), "unchanged window sent data");

			// shifting by half: exactly the newly entered slots 180..270
			menu.setViewWindow(new int[] {90, 270});
			List<SyncSlotRangePayload> ranges = of(sent, SyncSlotRangePayload.class);
			check(ranges.size() == 1 && ranges.getFirst().startIndex() == 180 && ranges.getFirst().stacks().size() == 90, "bad range after shift: " + ranges);
			sent.clear();

			// jump to slot 3000 region: slot 3000 content (updated to 9 emeralds) arrives, slot 10 no longer synced
			menu.setViewWindow(new int[] {2900, 3100});
			ranges = of(sent, SyncSlotRangePayload.class);
			check(ranges.size() == 1 && ranges.getFirst().startIndex() == 2900 && ranges.getFirst().stacks().size() == 200, "bad range after jump: " + ranges);
			ItemStack emerald = ranges.getFirst().stacks().get(100);
			check(emerald.is(Items.EMERALD) && emerald.getCount() == 9, "slot 3000 content wrong: " + emerald);
			sent.clear();
			menu.getSlot(10).set(new ItemStack(Items.DIAMOND, 1));
			menu.broadcastChanges();
			check(of(sent, SyncSlotStackPayload.class).isEmpty(), "slot 10 must not sync outside the window");

			// below the threshold behaviour is unchanged: every slot is synced
			StorageContainerMenuBase.windowedSyncThresholdOverride = 10_000;
			check(!menu.isWindowedSync(), "threshold override ignored");
			sent.clear();
			menu.broadcastChanges();
			check(of(sent, SyncSlotStackPayload.class).size() == 1 && of(sent, SyncSlotStackPayload.class).getFirst().slotNumber() == 10,
					"non-windowed mode must sync slot 10 again: " + of(sent, SyncSlotStackPayload.class));
		} finally {
			StorageContainerMenuBase.windowedSyncThresholdOverride = null;
			HighStackCountSynchronizer.sendObserver = null;
		}
		helper.succeed();
	}
}
