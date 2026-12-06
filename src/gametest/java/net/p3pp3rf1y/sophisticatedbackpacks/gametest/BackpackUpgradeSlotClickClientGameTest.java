package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase.StorageUpgradeSlot;
import net.p3pp3rf1y.sophisticatedcore.common.gui.IFilterSlot;

import java.util.List;

/**
 * Real mouse clicks in an open backpack screen: a stack upgrade and a magnet upgrade are picked up from the player's
 * hotbar and clicked into the first two upgrade slots, then diamonds are picked up and clicked into a storage slot.
 * Each step is screenshotted and the server-side backpack contents are asserted.
 */
public class BackpackUpgradeSlotClickClientGameTest implements FabricClientGameTest {
	private static final int BACKPACK_INVENTORY_SLOT = 0;
	private static final int HOTBAR_STACK_UPGRADE = 1;
	private static final int HOTBAR_MAGNET_UPGRADE = 2;
	private static final int HOTBAR_DIAMONDS = 3;
	private static final int DIAMONDS = 8;

	/** left click on the center of a screen slot, the cursor position is in gui pixels scaled to the window */
	private static void clickSlot(ClientGameTestContext context, Slot slot) {
		double[] pos = context.computeOnClient(mc -> {
			StorageScreenBase<?> screen = (StorageScreenBase<?>) mc.gui.screen();
			return new double[] {(screen.getGuiLeft() + slot.x + 8) * mc.getWindow().getGuiScale(),
					(screen.getGuiTop() + slot.y + 8) * mc.getWindow().getGuiScale()};
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTicks(3);
		context.getInput().pressMouse(0);
		context.waitTicks(8);
	}

	private static Slot findSlot(ClientGameTestContext context, java.util.function.Predicate<Slot> predicate, String what) {
		return context.computeOnClient(mc -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.gui.screen();
			if (screen == null) {
				throw new AssertionError("no screen open while looking for " + what);
			}
			for (Slot slot : screen.getMenu().slots) {
				if (predicate.test(slot)) {
					return slot;
				}
			}
			throw new AssertionError("no " + what + " slot on the screen");
		});
	}

	private static List<Slot> upgradeSlots(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.gui.screen();
			return List.copyOf(((net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase<?>) screen.getMenu()).upgradeSlots);
		});
	}

	private static Slot hotbarSlot(ClientGameTestContext context, int hotbarIndex) {
		return findSlot(context, slot -> slot.container instanceof Inventory && slot.getContainerSlot() == hotbarIndex, "hotbar " + hotbarIndex);
	}

	private static Slot storageSlot(ClientGameTestContext context) {
		return findSlot(context, slot -> !(slot.container instanceof Inventory) && !(slot instanceof StorageUpgradeSlot) && !(slot instanceof IFilterSlot)
				&& slot.x > -1000 && slot.mayPlace(new ItemStack(Items.DIAMOND)), "storage");
	}

	private static ItemStack serverUpgrade(TestSingleplayerContext sp, int upgradeSlot) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			return BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_INVENTORY_SLOT)).getUpgradeHandler().getStackInSlot(upgradeSlot).copy();
		});
	}

	private static int serverDiamonds(TestSingleplayerContext sp) {
		return sp.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			var handler = BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_INVENTORY_SLOT)).getInventoryHandler();
			int total = 0;
			for (int i = 0; i < handler.getSlotCount(); i++) {
				ItemStack stack = handler.getStackInSlot(i);
				if (stack.is(Items.DIAMOND)) {
					total += stack.getCount();
				}
			}
			return total;
		});
	}

	private static void assertUpgrade(TestSingleplayerContext sp, int upgradeSlot, Item expected, String label) {
		ItemStack stack = serverUpgrade(sp, upgradeSlot);
		System.out.println("[BackpackUpgradeSlotClickClientGameTest] " + label + ": upgrade slot " + upgradeSlot + " = " + stack);
		if (!stack.is(expected)) {
			throw new AssertionError(label + ": upgrade slot " + upgradeSlot + " holds " + stack + ", expected " + expected);
		}
	}


	/** compares what the client menu shows with the server menu, slot by slot (catches duplicated or vanished stacks) */
	private static void assertInSync(ClientGameTestContext context, TestSingleplayerContext sp, String label) {
		List<String> client = context.computeOnClient(mc -> {
			var menu = mc.player.containerMenu;
			List<String> out = new java.util.ArrayList<>();
			for (int i = 0; i < menu.slots.size(); i++) {
				out.add(menu.getSlot(i).getItem().toString());
			}
			if (menu instanceof net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase<?> sm) {
				sm.upgradeSlots.forEach(u -> out.add("U:" + u.getItem()));
			}
			out.add("C:" + menu.getCarried());
			return out;
		});
		List<String> server = sp.getServer().computeOnServer(server0 -> {
			var menu = server0.getPlayerList().getPlayers().get(0).containerMenu;
			List<String> out = new java.util.ArrayList<>();
			for (int i = 0; i < menu.slots.size(); i++) {
				out.add(menu.getSlot(i).getItem().toString());
			}
			if (menu instanceof net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase<?> sm) {
				sm.upgradeSlots.forEach(u -> out.add("U:" + u.getItem()));
			}
			out.add("C:" + menu.getCarried());
			return out;
		});
		if (!client.equals(server)) {
			for (int i = 0; i < Math.max(client.size(), server.size()); i++) {
				String c = i < client.size() ? client.get(i) : "-";
				String sv = i < server.size() ? server.get(i) : "-";
				if (!c.equals(sv)) {
					System.out.println("[BackpackUpgradeSlotClickClientGameTest] DESYNC " + label + " index " + i + ": client=" + c + " server=" + sv);
				}
			}
			throw new AssertionError("client/server menu desync after " + label);
		}
		System.out.println("[BackpackUpgradeSlotClickClientGameTest] in sync after " + label);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode survival @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				player.getInventory().setItem(BACKPACK_INVENTORY_SLOT, new ItemStack(ModItems.COPPER_BACKPACK.get()));
				player.getInventory().setItem(HOTBAR_STACK_UPGRADE, new ItemStack(ModItems.STACK_UPGRADE_TIER_1.get()));
				player.getInventory().setItem(HOTBAR_MAGNET_UPGRADE, new ItemStack(ModItems.OMNI_UPGRADE.get()));
				player.getInventory().setItem(HOTBAR_DIAMONDS, new ItemStack(Items.DIAMOND, DIAMONDS));
				player.getInventory().setSelectedSlot(BACKPACK_INVENTORY_SLOT);
			});
			context.waitTicks(5);

			context.getInput().pressMouse(1);
			context.waitTicks(25);
			boolean open = context.computeOnClient(mc -> mc.gui.screen() instanceof StorageScreenBase<?>);
			if (!open) {
				throw new AssertionError("backpack screen did not open");
			}
			context.takeScreenshot("m0807-upgrade-click-0-open");

			List<Slot> upgrades = upgradeSlots(context);
			System.out.println("[BackpackUpgradeSlotClickClientGameTest] upgrade slots on screen: " + upgrades.size());
			if (upgrades.size() < 1) {
				throw new AssertionError("expected at least 1 upgrade slot on screen, got " + upgrades.size());
			}

			// omni upgrade into the only upgrade slot of the copper backpack, then back to the hotbar
			clickSlot(context, hotbarSlot(context, HOTBAR_MAGNET_UPGRADE));
			context.takeScreenshot("m0807-upgrade-click-1-carrying-omni");
			clickSlot(context, upgrades.get(0));
			context.waitTicks(10);
			context.takeScreenshot("m0807-upgrade-click-2-omni-clicked");
			assertUpgrade(sp, 0, ModItems.OMNI_UPGRADE.get(), "omni upgrade click");
			assertInSync(context, sp, "omni upgrade click");
			clickSlot(context, upgrades.get(0));
			clickSlot(context, hotbarSlot(context, HOTBAR_MAGNET_UPGRADE));
			assertInSync(context, sp, "omni taken out");

			// stack upgrade into the same slot
			clickSlot(context, hotbarSlot(context, HOTBAR_STACK_UPGRADE));
			clickSlot(context, upgrades.get(0));
			context.waitTicks(10);
			assertUpgrade(sp, 0, ModItems.STACK_UPGRADE_TIER_1.get(), "stack upgrade click");
			assertInSync(context, sp, "stack upgrade click");

			// diamonds from the hotbar into a storage slot
			clickSlot(context, hotbarSlot(context, HOTBAR_DIAMONDS));
			clickSlot(context, storageSlot(context));
			context.waitTicks(10);
			context.takeScreenshot("m0807-upgrade-click-4-diamonds-to-storage");
			assertInSync(context, sp, "diamonds to storage");
			// take the diamonds back out and the stack upgrade out of its slot
			clickSlot(context, storageSlot(context));
			clickSlot(context, hotbarSlot(context, HOTBAR_DIAMONDS));
			assertInSync(context, sp, "diamonds back to hotbar");
			clickSlot(context, upgrades.get(0));
			clickSlot(context, hotbarSlot(context, HOTBAR_STACK_UPGRADE));
			assertInSync(context, sp, "upgrade taken out");
			int diamonds = serverDiamonds(sp);
			System.out.println("[BackpackUpgradeSlotClickClientGameTest] diamonds in backpack storage: " + diamonds);
			if (diamonds != 0) {
				throw new AssertionError("diamonds should be back in the hotbar, backpack still has " + diamonds);
			}

			// second use: put a stack upgrade and diamonds in again, close the screen, reopen it: nothing may be lost
			clickSlot(context, hotbarSlot(context, HOTBAR_STACK_UPGRADE));
			clickSlot(context, upgrades.get(0));
			clickSlot(context, hotbarSlot(context, HOTBAR_DIAMONDS));
			clickSlot(context, storageSlot(context));
			context.waitTicks(10);
			assertInSync(context, sp, "second placement");
			context.takeScreenshot("m0807-upgrade-click-5-before-close");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(15);
			context.getInput().pressMouse(1);
			context.waitTicks(25);
			boolean reopened = context.computeOnClient(mc -> mc.gui.screen() instanceof StorageScreenBase<?>);
			if (!reopened) {
				throw new AssertionError("backpack screen did not reopen");
			}
			context.takeScreenshot("m0807-upgrade-click-6-reopened");
			assertUpgrade(sp, 0, ModItems.STACK_UPGRADE_TIER_1.get(), "after reopen");
			int afterReopen = serverDiamonds(sp);
			System.out.println("[BackpackUpgradeSlotClickClientGameTest] diamonds after reopen: " + afterReopen);
			if (afterReopen != DIAMONDS) {
				throw new AssertionError("contents lost after close/reopen: diamonds " + afterReopen + ", expected " + DIAMONDS);
			}
			assertInSync(context, sp, "after reopen");
		}
	}
}
