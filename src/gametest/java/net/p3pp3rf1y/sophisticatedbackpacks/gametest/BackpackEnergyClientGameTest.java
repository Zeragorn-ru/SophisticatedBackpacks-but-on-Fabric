package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import org.lwjgl.glfw.GLFW;

/**
 * M0807 checklist: battery. A backpack with a battery upgrade is carried in the player's inventory while a second,
 * charged backpack with a battery upgrade sits in its input slot. Energy must move from the charged one to the empty
 * one through the normal game tick, and the battery slot GUI is screenshotted.
 */
public class BackpackEnergyClientGameTest implements FabricClientGameTest {
	private static ItemStack batteryBackpack() {
		ItemStack stack = new ItemStack(ModItems.IRON_BACKPACK.get());
		var wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.BATTERY_UPGRADE.get()));
		return stack;
	}

	private static BatteryUpgradeWrapper battery(ItemStack backpack) {
		return BackpackWrapper.fromStack(backpack).getUpgradeHandler().getTypeWrappers(ModItems.BATTERY_UPGRADE.get().getType()).get(0);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				ItemStack target = batteryBackpack();
				ItemStack source = batteryBackpack();
				// charge the source backpack, then put it into the input slot of the target battery
				// insert is capped per call by the in/out limit, so repeat until the source is full
				long charged = 0;
				for (long got = 1, i = 0; got > 0 && i < 1000; i++) {
					try (Transaction tx = Transaction.openOuter()) {
						got = battery(source).insert(battery(source).getCapacity() - charged, tx);
						tx.commit();
					}
					charged += got;
				}
				System.out.println("[BackpackEnergyClientGameTest] source charged " + charged + " of " + battery(source).getCapacity());
				try (Transaction tx = Transaction.openOuter()) {
					battery(target).getInventory().insert(ItemVariant.of(source), 1, tx);
					tx.commit();
				}
				player.getInventory().setItem(0, target);
				player.getInventory().setSelectedSlot(0);
			});
			context.waitTicks(5);

			long before = sp.getServer().computeOnServer(server -> battery(server.getPlayerList().getPlayers().get(0).getInventory().getItem(0)).getAmount());
			long capacity = sp.getServer().computeOnServer(server -> battery(server.getPlayerList().getPlayers().get(0).getInventory().getItem(0)).getCapacity());
			System.out.println("[BackpackEnergyClientGameTest] target energy before " + before + " of " + capacity);
			context.waitTicks(100);
			long after = sp.getServer().computeOnServer(server -> battery(server.getPlayerList().getPlayers().get(0).getInventory().getItem(0)).getAmount());
			System.out.println("[BackpackEnergyClientGameTest] target energy after 100 ticks " + after);
			if (after <= before) {
				throw new AssertionError("no energy transferred in 100 ticks: " + before + " -> " + after);
			}

			// battery slot GUI of the target backpack
			context.getInput().pressKey(GLFW.GLFW_KEY_5);
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(25);
			System.out.println("[BackpackEnergyClientGameTest] screenshot " + context.takeScreenshot("m0807-energy-1-battery-gui"));
		}
	}
}
