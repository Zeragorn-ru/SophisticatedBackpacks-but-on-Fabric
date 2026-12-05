package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * M0807 checklist: every backpack tier. Each tier is checked as an item (GUI opened from the hand) and as a placed
 * block (right click opens the GUI, the lid is shown open and then closes after the GUI is closed).
 */
public class BackpackTiersClientGameTest implements FabricClientGameTest {
	private static final List<String> TIERS = List.of("backpack", "copper_backpack", "iron_backpack", "gold_backpack", "diamond_backpack", "netherite_backpack");

	private static Item itemOf(String tier) {
		return switch (tier) {
			case "backpack" -> ModItems.BACKPACK.get();
			case "copper_backpack" -> ModItems.COPPER_BACKPACK.get();
			case "iron_backpack" -> ModItems.IRON_BACKPACK.get();
			case "gold_backpack" -> ModItems.GOLD_BACKPACK.get();
			case "diamond_backpack" -> ModItems.DIAMOND_BACKPACK.get();
			case "netherite_backpack" -> ModItems.NETHERITE_BACKPACK.get();
			default -> throw new IllegalArgumentException(tier);
		};
	}

	private static boolean storageScreenOpen(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.gui.screen() instanceof StorageScreenBase<?>);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				for (int i = 0; i < TIERS.size(); i++) {
					player.getInventory().setItem(i, new ItemStack(itemOf(TIERS.get(i))));
				}
			});
			context.waitTicks(5);

			// item form: one tier per hotbar slot, right click opens the GUI of the held backpack
			for (int i = 0; i < TIERS.size(); i++) {
				String tier = TIERS.get(i);
				final int slot = i;
				sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(slot));
				context.waitTicks(3);
				context.getInput().pressMouse(1);
				context.waitTicks(20);
				boolean open = storageScreenOpen(context);
				System.out.println("[BackpackTiersClientGameTest] item " + tier + " GUI open: " + open);
				if (!open) {
					throw new AssertionError("item " + tier + ": GUI did not open");
				}
				System.out.println("[BackpackTiersClientGameTest] screenshot " + context.takeScreenshot("m0807-tiers-item-" + tier));
				context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
				context.waitTicks(10);
			}

			// block form: one tier per block at z=2, the player looks at each from z=-3
			sp.getServer().runCommand("tp @s 0.5 -60 -3 0 10");
			for (int i = 0; i < TIERS.size(); i++) {
				String tier = TIERS.get(i);
				sp.getServer().runCommand("setblock " + i + " -60 2 sophisticatedbackpacks:" + tier);
			}
			context.waitTicks(5);
			for (int i = 0; i < TIERS.size(); i++) {
				String tier = TIERS.get(i);
				sp.getServer().runCommand("tp @s " + (i + 0.5) + " -60 -3 0 10");
				context.waitTicks(8);
				context.getInput().pressMouse(1);
				context.waitTicks(20);
				boolean open = storageScreenOpen(context);
				System.out.println("[BackpackTiersClientGameTest] block " + tier + " GUI open: " + open);
				if (!open) {
					throw new AssertionError("block " + tier + ": right click did not open the GUI");
				}
				System.out.println("[BackpackTiersClientGameTest] screenshot " + context.takeScreenshot("m0807-tiers-block-open-" + tier));
				context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
				context.waitTicks(30);
				System.out.println("[BackpackTiersClientGameTest] screenshot " + context.takeScreenshot("m0807-tiers-block-closed-" + tier));
			}
		}
	}
}
