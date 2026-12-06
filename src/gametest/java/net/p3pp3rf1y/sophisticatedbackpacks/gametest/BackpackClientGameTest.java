package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Client gametest taking screenshots of the backpack GUI / block / worn rendering.
 */
public class BackpackClientGameTest implements FabricClientGameTest {
	private static ItemStack filled(net.minecraft.world.item.Item item) {
		ItemStack stack = new ItemStack(item);
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		try (Transaction tx = Transaction.openOuter()) {
			storage.insert(ItemVariant.of(Items.COBBLESTONE), 200, tx);
			storage.insert(ItemVariant.of(Items.DIAMOND), 7, tx);
			storage.insert(ItemVariant.of(Items.OAK_LOG), 64, tx);
			storage.insert(ItemVariant.of(Items.APPLE), 5, tx);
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
				player.getInventory().setItem(0, filled(ModItems.BACKPACK.get()));
				player.getInventory().setItem(1, filled(ModItems.IRON_BACKPACK.get()));
				player.getInventory().setItem(2, new ItemStack(ModItems.BACKPACK.get()));
			});
			context.waitTicks(5);

			// inventory screen with backpacks in hotbar
			context.setScreen(() -> new InventoryScreen(context.computeOnClient(mc -> mc.player)));
			context.waitTicks(5);
			context.takeScreenshot("backpack-1-inventory");
			context.setScreen(() -> null);
			context.waitTicks(3);

			// open backpack GUI via right-click use
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("backpack-2-gui-basic");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);

			// iron backpack GUI
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(1));
			context.waitTicks(3);
			context.getInput().pressMouse(1);
			context.waitTicks(20);
			context.takeScreenshot("backpack-3-gui-iron");
			context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(10);

			// place block in front of the player
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0).getInventory().setSelectedSlot(0));
			sp.getServer().runCommand("tp @s 0 -60 0 0 20");
			context.waitTicks(10);
			context.takeScreenshot("backpack-4-held");
			sp.getServer().runCommand("setblock 0 -60 2 sophisticatedbackpacks:iron_backpack"); sp.getServer().runCommand("setblock -1 -60 2 minecraft:stone");
			sp.getServer().runCommand("setblock 1 -60 2 sophisticatedbackpacks:backpack");
			sp.getServer().runCommand("tp @s 0.5 -60 -3 0 10");
			context.waitTicks(10);
			context.takeScreenshot("backpack-5-block");

			// worn on chest, third person
			sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().get(0)
					.setItemSlot(EquipmentSlot.CHEST, filled(ModItems.BACKPACK.get())));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("backpack-6-worn-front");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(10);
			context.takeScreenshot("backpack-7-worn-back");
		}
	}
}
