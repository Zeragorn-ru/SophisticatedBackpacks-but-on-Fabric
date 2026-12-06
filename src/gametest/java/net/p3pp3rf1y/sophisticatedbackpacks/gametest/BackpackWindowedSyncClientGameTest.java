package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import org.lwjgl.glfw.GLFW;

/**
 * 600 slot backpack in windowed sync mode (600 > default windowedSyncThreshold 300): items outside the current page window are unknown to
 * the client until paged to, and search results are fetched from the server.
 */
public class BackpackWindowedSyncClientGameTest implements FabricClientGameTest {
	private static final int SLOT_COUNT = 600;
	private static final int FAR_SLOT = 450;
	private static final int SEARCH_SLOT = 333;

	private static ItemStack hugeBackpack() {
		ItemStack stack = new ItemStack(ModItems.IRON_BACKPACK.get());
		var wrapper = BackpackWrapper.fromStack(stack);
		wrapper.setSlotNumbers(SLOT_COUNT, ModItems.IRON_BACKPACK.get().getNumberOfUpgradeSlots());
		var handler = wrapper.getInventoryHandler();
		handler.setStackInSlot(2, new ItemStack(Items.DIAMOND, 3));
		handler.setStackInSlot(FAR_SLOT, new ItemStack(Items.COAL, 10));
		handler.setStackInSlot(SEARCH_SLOT, new ItemStack(Items.EMERALD, 7));
		return stack;
	}

	private static StorageContainerMenuBase<?> menu(Minecraft mc) {
		return (StorageContainerMenuBase<?>) mc.player.containerMenu;
	}

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		StorageContainerMenuBase.windowedSyncSinglePlayerOverride = true;
		try {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
				sp.getServer().runCommand("gamemode creative @s");
				sp.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().get(0);
					player.getInventory().setItem(4, hugeBackpack());
				});
				context.waitTicks(10);
				context.getInput().pressKey(GLFW.GLFW_KEY_5);
				context.waitTicks(5);
				context.getInput().pressMouse(1);
				context.waitTicks(30);

				check(context.computeOnClient(mc -> menu(mc).isClientWindowed()), "client was not told about windowed mode");
				check(!context.computeOnClient(mc -> menu(mc).getSlot(2).getItem().isEmpty()), "slot 2 (inside the first window) must be synced");
				// note: in single player the client shares the storage wrapper with the integrated server, so "unknown outside the window" is
				// asserted by the server gametests (BackpackWindowedSyncGameTests); here the real client/server round trip is checked
				context.takeScreenshot("backpack-windowed-1-first-page");

				// page forward until the far slot is on screen; its contents must survive the windowed sync and be shown
				int pages = 0;
				while (context.computeOnClient(mc -> ((StorageScreenBase<?>) mc.gui.screen()).getMenu().getSlot(FAR_SLOT).y < 0) && pages < 20) {
					context.getInput().pressKey(GLFW.GLFW_KEY_PAGE_DOWN);
					context.waitTicks(8);
					pages++;
				}
				System.out.println("[BackpackWindowedSyncClientGameTest] far slot " + FAR_SLOT + " visible after " + pages + " page(s)");
				check(pages > 0 && pages < 20, "far slot never became visible (" + pages + ")");
				context.waitTicks(10);
				ItemStack far = context.computeOnClient(mc -> menu(mc).getSlot(FAR_SLOT).getItem().copy());
				check(far.is(Items.COAL) && far.getCount() == 10, "far slot content wrong: " + far);
				context.takeScreenshot("backpack-windowed-2-far-page");

				// search: result comes from the server, the hit (slot 333) is fetched into the window and shown alone
				context.runOnClient(mc -> ((StorageScreenBase<?>) mc.gui.screen()).setExternalSearchPhrase("emerald"));
				context.waitTicks(20);
				check(context.computeOnClient(mc -> menu(mc).isSearchResult("emerald", SEARCH_SLOT)), "search result missing slot " + SEARCH_SLOT);
				ItemStack hit = context.computeOnClient(mc -> menu(mc).getSlot(SEARCH_SLOT).getItem().copy());
				check(hit.is(Items.EMERALD) && hit.getCount() == 7, "search hit contents not synced: " + hit);
				context.takeScreenshot("backpack-windowed-3-search");

				context.runOnClient(mc -> ((StorageScreenBase<?>) mc.gui.screen()).setExternalSearchPhrase(""));
				context.waitTicks(20);
				context.takeScreenshot("backpack-windowed-4-search-cleared");
				context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
				context.waitTicks(5);
			}
		} finally {
			StorageContainerMenuBase.windowedSyncSinglePlayerOverride = null;
		}
	}
}
