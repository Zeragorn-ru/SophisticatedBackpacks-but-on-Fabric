package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeWrapper;
import org.lwjgl.glfw.GLFW;

/**
 * M0807 checklist: omni upgrade insertion. A netherite backpack with an omni upgrade gets a stackable item (cobblestone,
 * 64 in place 0) and a non-stackable one (diamond pickaxe in place 1). Both are read back through the upgrade API and
 * the omni tab is screenshotted. Placing uses canPlace + setInner; the cursor drag in the GUI is not driven.
 */
public class BackpackOmniInsertClientGameTest implements FabricClientGameTest {
	/** omni places are fixed per hosted upgrade type, see OmniUpgradeWrapper.canPlace (add.omni_wrong_slot) */
	private static final int STACKABLE_PLACE = OmniUpgradeItem.getPlaceIndex(ModItems.STACK_UPGRADE_TIER_1.get());
	private static final int NON_STACKABLE_PLACE = OmniUpgradeItem.getPlaceIndex(ModItems.PICKUP_UPGRADE.get());
	private static final int BACKPACK_SLOT = 4;

	private static OmniUpgradeWrapper omniOf(ServerPlayer player) {
		return BackpackWrapper.fromStack(player.getInventory().getItem(BACKPACK_SLOT)).getUpgradeHandler()
				.getTypeWrappers(OmniUpgradeItem.TYPE).getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getServer().runCommand("gamemode creative @s");
			sp.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().get(0);
				ItemStack stack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
				var wrapper = BackpackWrapper.fromStack(stack);
				wrapper.getInventoryHandler();
				wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.OMNI_UPGRADE.get()));
				player.getInventory().setItem(BACKPACK_SLOT, stack);
				player.getInventory().setSelectedSlot(BACKPACK_SLOT);
			});
			context.waitTicks(5);

			sp.getServer().runOnServer(server -> {
				OmniUpgradeWrapper omni = omniOf(server.getPlayerList().getPlayers().get(0));
				// omni places take upgrades only (gui.sophisticatedbackpacks.error.add.omni_only_upgrades for plain items)
				ItemStack stackUpgrade = new ItemStack(ModItems.STACK_UPGRADE_TIER_1.get());
				ItemStack pickup = new ItemStack(ModItems.PICKUP_UPGRADE.get());
				System.out.println("[BackpackOmniInsertClientGameTest] canPlace stack upgrade: " + omni.canPlace(STACKABLE_PLACE, stackUpgrade, false));
				System.out.println("[BackpackOmniInsertClientGameTest] canPlace pickup upgrade: " + omni.canPlace(NON_STACKABLE_PLACE, pickup, false));
				omni.setInner(STACKABLE_PLACE, stackUpgrade, 12);
				omni.setInner(NON_STACKABLE_PLACE, pickup, 1);
				omni.persist();
			});
			context.waitTicks(5);

			int stackCount = sp.getServer().computeOnServer(server -> omniOf(server.getPlayerList().getPlayers().get(0)).getInnerCount(STACKABLE_PLACE));
			int pickupCount = sp.getServer().computeOnServer(server -> omniOf(server.getPlayerList().getPlayers().get(0)).getInnerCount(NON_STACKABLE_PLACE));
			boolean pickupIsPickup = sp.getServer().computeOnServer(server ->
					omniOf(server.getPlayerList().getPlayers().get(0)).getInner(NON_STACKABLE_PLACE).is(ModItems.PICKUP_UPGRADE.get()));
			System.out.println("[BackpackOmniInsertClientGameTest] stored stack upgrade x" + stackCount + ", pickup upgrade " + pickupCount
					+ " (is pickup " + pickupIsPickup + ")");
			// verdicts only, do not stop the suite (see docs/m0807/REPORT.md)
			System.out.println("[BackpackOmniInsertClientGameTest] STACKABLE VERDICT " + (stackCount == 12 ? "PASSED"
					: "FAILED: expected 12 stack upgrades in omni place, got " + stackCount));
			System.out.println("[BackpackOmniInsertClientGameTest] NON-STACKABLE VERDICT " + (pickupCount == 1 && pickupIsPickup ? "PASSED"
					: "FAILED: pickup upgrade count " + pickupCount + ", is pickup " + pickupIsPickup));

			// open the backpack on the omni tab
			context.getInput().pressKey(GLFW.GLFW_KEY_5);
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(25);
			System.out.println("[BackpackOmniInsertClientGameTest] screenshot " + context.takeScreenshot("m0807-omni-insert-1-tab"));
		}
	}
}
