package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.INestedUpgradeWrappers;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Client gametest of the omni upgrade tab: tab with the places grid, paging and a settings tab of a hosted upgrade. */
public class BackpackOmniClientGameTest implements FabricClientGameTest {
	private static final List<Item> HOSTED = List.of(ModItems.PICKUP_UPGRADE.get(), ModItems.FEEDING_UPGRADE.get(), ModItems.MAGNET_UPGRADE.get(),
			ModItems.ADVANCED_VOID_UPGRADE.get(), ModItems.STACK_UPGRADE_TIER_1.get(), ModItems.COMPACTING_UPGRADE.get(), ModItems.SMELTING_UPGRADE.get());

	private static ItemStack omniBackpack(int openTab) {
		ItemStack stack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		var wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.OMNI_UPGRADE.get()));
		var omni = wrapper.getUpgradeHandler().getTypeWrappers(OmniUpgradeItem.TYPE).getFirst();
		for (int i = 0; i < HOSTED.size(); i++) {
			omni.setInner(i, new ItemStack(HOSTED.get(i)));
		}
		omni.setInner(40, new ItemStack(ModItems.JUKEBOX_UPGRADE.get()));
		wrapper.setOpenTabId(openTab);
		return stack;
	}

	private static void openBackpack(ClientGameTestContext context, TestSingleplayerContext sp, int openTab) {
		sp.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			player.getInventory().setItem(4, omniBackpack(openTab));
		});
		context.waitTicks(10);
		context.getInput().pressKey(GLFW.GLFW_KEY_5);
		context.waitTicks(5);
		context.getInput().pressMouse(1);
		context.waitTicks(25);
	}

	/** screen position of the first visible omni slot, the tab content origin is one pixel up and left of it */
	private static double[] firstOmniSlot(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			if (!(mc.gui.screen() instanceof StorageScreenBase<?> screen)) {
				throw new AssertionError("storage screen not open");
			}
			var container = screen.getMenu().getUpgradeContainers().get(0);
			if (!(container instanceof OmniUpgradeContainer omni)) {
				throw new AssertionError("no omni container at key 0: " + screen.getMenu().getUpgradeContainers().keySet());
			}
			Slot first = omni.getSlots().stream().filter(s -> s.x > -1000).findFirst().orElseThrow(() -> new AssertionError("no visible omni slot"));
			return new double[] {screen.getGuiLeft() + first.x, screen.getGuiTop() + first.y, mc.getWindow().getGuiScale()};
		});
	}

	private static int visibleOmniSlots(ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			var screen = (StorageScreenBase<?>) mc.gui.screen();
			var omni = (OmniUpgradeContainer) screen.getMenu().getUpgradeContainers().get(0);
			return (int) omni.getSlots().stream().filter(s -> s.x > -1000).count();
		});
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			openBackpack(context, sp, 0);
			int places = OmniUpgradeItem.getPlaces();
			System.out.println("[BackpackOmniClientGameTest] places " + places + " visible " + visibleOmniSlots(context));
			if (visibleOmniSlots(context) != 36) {
				throw new AssertionError("expected 36 visible omni slots on first page, got " + visibleOmniSlots(context));
			}
			context.takeScreenshot("backpack-omni-1-tab-first-page");

			// next page through the page button below the grid
			double[] first = firstOmniSlot(context);
			double nextX = first[0] - 1 + 9 * 18 - 6;
			double nextY = first[1] - 1 + 4 * 18 + 4 + 6;
			context.getInput().setCursorPos(nextX * first[2], nextY * first[2]);
			context.waitTicks(3);
			context.getInput().pressMouse(0);
			context.waitTicks(5);
			context.takeScreenshot("backpack-omni-2-tab-second-page");
			int second = visibleOmniSlots(context);
			System.out.println("[BackpackOmniClientGameTest] visible after next " + second);

			// close, then open straight on the settings tab of the hosted pickup upgrade (composite key)
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(5);
			openBackpack(context, sp, INestedUpgradeWrappers.nestedKey(0, 0));
			context.takeScreenshot("backpack-omni-3-hosted-pickup-tab");
		}
	}
}
