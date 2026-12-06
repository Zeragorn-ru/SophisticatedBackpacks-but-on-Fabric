package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.InventoryScrollPanel;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.PageButton;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;

/**
 * Client gametest for the paginated storage GUI of a backpack with many slots. Takes screenshots of the GUI after
 * each paging action and checks the page index reported by the inventory scroll panel.
 */
public class BackpackPagesClientGameTest implements FabricClientGameTest {
	private static final int SLOT_COUNT = 600;
	private static final int MARKER_SPACING = 50;
	private static final Item[] MARKER_ITEMS = {
			Items.COBBLESTONE, Items.DIAMOND, Items.OAK_LOG, Items.APPLE, Items.IRON_INGOT, Items.GOLD_INGOT,
			Items.REDSTONE, Items.EMERALD, Items.LAPIS_LAZULI, Items.COAL, Items.BREAD, Items.BOOK
	};

	/**
	 * Iron backpack resized to {@link #SLOT_COUNT} inventory slots with a distinct marker item (and a count that
	 * identifies its block) every {@link #MARKER_SPACING} slots, so every page shows something different.
	 */
	private static ItemStack hugeBackpack() {
		ItemStack stack = new ItemStack(ModItems.IRON_BACKPACK.get());
		var wrapper = BackpackWrapper.fromStack(stack);
		wrapper.setSlotNumbers(SLOT_COUNT, ModItems.IRON_BACKPACK.get().getNumberOfUpgradeSlots());
		var handler = wrapper.getInventoryHandler();
		int marker = 0;
		for (int slot = 0; slot < SLOT_COUNT; slot += MARKER_SPACING, marker++) {
			handler.setStackInSlot(slot, new ItemStack(MARKER_ITEMS[marker % MARKER_ITEMS.length], marker + 1));
		}
		return stack;
	}

	private static List<PageButton> pageButtons(Minecraft mc) {
		if (mc.gui.screen() == null) {
			return List.of();
		}
		return mc.gui.screen().children().stream()
				.filter(PageButton.class::isInstance)
				.map(PageButton.class::cast)
				.sorted(Comparator.comparingInt(PageButton::getX))
				.toList();
	}

	private static InventoryScrollPanel scrollPanel(Minecraft mc) {
		if (mc.gui.screen() == null) {
			return null;
		}
		for (GuiEventListener child : mc.gui.screen().children()) {
			if (child instanceof InventoryScrollPanel panel) {
				return panel;
			}
		}
		return null;
	}

	private static void clickWidget(ClientGameTestContext context, PageButton button) {
		double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
		context.getInput().setCursorPos((button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + button.getHeight() / 2.0) * scale);
		context.waitTicks(3);
		context.getInput().pressMouse(0);
	}

	private static void checkPage(ClientGameTestContext context, String label, int expected) {
		if (context.computeOnClient(mc -> scrollPanel(mc) == null)) {
			throw new AssertionError(label + ": no inventory scroll panel");
		}
		int actual = context.computeOnClient(mc -> scrollPanel(mc).getPage());
		int pageCount = context.computeOnClient(mc -> scrollPanel(mc).getPageCount());
		System.out.println("[BackpackPagesClientGameTest] " + label + ": page index " + actual + " of " + pageCount);
		if (actual != expected) {
			throw new AssertionError(label + ": expected page index " + expected + " but was " + actual);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				player.getInventory().setItem(4, hugeBackpack());
				player.getInventory().setItem(5, new ItemStack(ModItems.BACKPACK.get()));
			});
			context.waitTicks(10);
			// hotbar key 5 selects hotbar slot index 4 on the client, which also tells the server
			context.getInput().pressKey(GLFW.GLFW_KEY_5);
			context.waitTicks(5);

			// first page of the 600 slot backpack
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			checkPage(context, "opened", 0);
			int compactPageCount = context.computeOnClient(mc -> scrollPanel(mc).getPageCount());
			System.out.println("[BackpackPagesClientGameTest] compact page count: " + compactPageCount);
			if (compactPageCount != 8) {
				throw new AssertionError("600 slots must fit 8 compact 9-row pages, got " + compactPageCount + " (GUI is still sized by screen height)");
			}
			context.takeScreenshot("backpack-pages-1-first-page");

			// next page button (only the right-most one of the two page buttons)
			PageButton nextButton = context.computeOnClient(mc -> pageButtons(mc).get(1));
			clickWidget(context, nextButton);
			context.waitTicks(5);
			checkPage(context, "after next button", 1);
			context.takeScreenshot("backpack-pages-2-next-button");

			// PageDown key goes one more page
			context.getInput().pressKey(GLFW.GLFW_KEY_PAGE_DOWN);
			context.waitTicks(5);
			checkPage(context, "after PageDown", 2);
			context.takeScreenshot("backpack-pages-3-page-down-key");

			// PageUp goes back
			context.getInput().pressKey(GLFW.GLFW_KEY_PAGE_UP);
			context.waitTicks(5);
			checkPage(context, "after PageUp", 1);

			// Shift + wheel jumps ten pages
			int before = context.computeOnClient(mc -> scrollPanel(mc).getPage());
			int pageCount = context.computeOnClient(mc -> scrollPanel(mc).getPageCount());
			InventoryScrollPanel panel = context.computeOnClient(BackpackPagesClientGameTest::scrollPanel);
			double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
			context.getInput().setCursorPos((panel.getX() + panel.getWidth() / 2.0) * scale, (panel.getY() + panel.getHeight() / 2.0) * scale);
			context.waitTicks(3);
			context.getInput().holdShift();
			context.waitTicks(2);
			context.getInput().scroll(-1);
			context.waitTicks(3);
			context.getInput().releaseShift();
			context.waitTicks(5);
			checkPage(context, "after shift+wheel down", Math.min(before + 10, pageCount - 1));
			context.takeScreenshot("backpack-pages-4-shift-wheel");

			// plain wheel still scrolls by rows, not pages
			int beforePlain = context.computeOnClient(mc -> scrollPanel(mc).getPage());
			context.getInput().scroll(1);
			context.waitTicks(5);
			int afterPlain = context.computeOnClient(mc -> scrollPanel(mc).getPage());
			System.out.println("[BackpackPagesClientGameTest] plain wheel up: page " + beforePlain + " -> " + afterPlain);
			if (Math.abs(afterPlain - beforePlain) > 1) {
				throw new AssertionError("plain wheel moved more than one page: " + beforePlain + " -> " + afterPlain);
			}

			// no scroll panel when everything fits: the small backpack has no page controls
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);
			context.getInput().pressKey(GLFW.GLFW_KEY_6);
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			int pageButtonsWhenInactive = context.computeOnClient(mc -> pageButtons(mc).size());
			System.out.println("[BackpackPagesClientGameTest] page buttons on small backpack: " + pageButtonsWhenInactive);
			if (pageButtonsWhenInactive != 0) {
				throw new AssertionError("page buttons shown without a scroll panel");
			}
			context.takeScreenshot("backpack-pages-5-inactive");
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(5);
		}
	}
}
