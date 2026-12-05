package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Screenshots of backpack slots holding more than a vanilla stack (stack upgrades): 80 / 120 items in one slot, and a six digit count.
 */
public class BackpackStackScreenshotClientGameTest implements FabricClientGameTest {
	private static ItemStack backpack(Item backpackItem, Item stackUpgrade, int upgrades, Object... itemAndCount) {
		ItemStack stack = new ItemStack(backpackItem);
		BackpackWrapper wrapper = (BackpackWrapper) BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		for (int i = 0; i < upgrades; i++) {
			wrapper.getUpgradeHandler().setStackInSlot(i, new ItemStack(stackUpgrade));
		}
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		try (Transaction tx = Transaction.openOuter()) {
			for (int i = 0; i < itemAndCount.length; i += 2) {
				storage.insert(ItemVariant.of((Item) itemAndCount[i]), ((Number) itemAndCount[i + 1]).longValue(), tx);
			}
			tx.commit();
		}
		return stack;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				// stack upgrade tier 1 (x2): 80 / 120 / 100 items in single slots
				player.getInventory().setItem(0, backpack(ModItems.IRON_BACKPACK.get(), ModItems.STACK_UPGRADE_TIER_1.get(), 1,
						Items.COBBLESTONE, 80, Items.OAK_LOG, 120, Items.APPLE, 100, Items.DIAMOND, 7));
				// three tier 4 upgrades (x4096): six digit count
				player.getInventory().setItem(1, backpack(ModItems.NETHERITE_BACKPACK.get(), ModItems.STACK_UPGRADE_TIER_4.get(), 3,
						Items.COBBLESTONE, 100000, Items.OAK_LOG, 250000, Items.DIAMOND, 1234));
				player.getInventory().setSelectedSlot(0);
			});
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("stack-1-80-items-in-slot");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);

			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(1));
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("stack-2-six-digit-counts");
		}
	}
}
