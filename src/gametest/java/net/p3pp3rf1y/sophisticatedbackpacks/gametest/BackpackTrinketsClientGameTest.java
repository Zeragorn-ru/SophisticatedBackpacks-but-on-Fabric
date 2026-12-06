package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * M0807 checklist: backpack in the Trinkets "chest/back" accessory slot. Equips an iron backpack into the slot, takes
 * screenshots of the worn backpack from behind, then removes it and checks the slot is empty again.
 */
public class BackpackTrinketsClientGameTest implements FabricClientGameTest {
	private static final String BACK_SLOT = "chest/back";

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded("trinkets")) {
			throw new AssertionError("Trinkets is not loaded, the back slot cannot be checked");
		}
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			context.waitTicks(5);

			int backSlots = sp.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				TrinketInventory back = TrinketsApi.getAttachment(player).getInventory(BACK_SLOT);
				if (back == null) {
					throw new AssertionError("no " + BACK_SLOT + " trinket inventory on the player, inventories: "
							+ TrinketsApi.getAttachment(player).getInventories().keySet() + ", groups: " + TrinketsApi.getAttachment(player).getGroups().keySet());
				}
				return back.getContainerSize();
			});
			System.out.println("[BackpackTrinketsClientGameTest] chest/back slots: " + backSlots);
			if (backSlots < 1) {
				throw new AssertionError("chest/back has no slot");
			}

			// equip an iron backpack into the back slot
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				TrinketInventory back = TrinketsApi.getAttachment(player).getInventory(BACK_SLOT);
				back.setItem(0, new ItemStack(ModItems.IRON_BACKPACK.get()));
			});
			context.waitTicks(10);
			boolean equipped = sp.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				return TrinketsApi.getAttachment(player).getInventory(BACK_SLOT).getItem(0).is(ModItems.IRON_BACKPACK.get());
			});
			System.out.println("[BackpackTrinketsClientGameTest] equipped in " + BACK_SLOT + ": " + equipped);
			if (!equipped) {
				throw new AssertionError("backpack not in " + BACK_SLOT + " after equip");
			}
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(15);
			System.out.println("[BackpackTrinketsClientGameTest] screenshot " + context.takeScreenshot("m0807-trinkets-1-equipped-back"));

			// remove it again
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				TrinketsApi.getAttachment(player).getInventory(BACK_SLOT).setItem(0, ItemStack.EMPTY);
			});
			context.waitTicks(15);
			boolean removed = sp.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				return TrinketsApi.getAttachment(player).getInventory(BACK_SLOT).getItem(0).isEmpty();
			});
			System.out.println("[BackpackTrinketsClientGameTest] removed from " + BACK_SLOT + ": " + removed);
			if (!removed) {
				throw new AssertionError("backpack still in " + BACK_SLOT + " after removal");
			}
			System.out.println("[BackpackTrinketsClientGameTest] screenshot " + context.takeScreenshot("m0807-trinkets-2-removed"));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		}
	}
}
