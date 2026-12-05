package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
	private static final int STACKABLE_PLACE = 0;
	private static final int NON_STACKABLE_PLACE = 1;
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
				BackpackWrapper.fromStack(stack).getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.OMNI_UPGRADE.get()));
				player.getInventory().setItem(BACKPACK_SLOT, stack);
				player.getInventory().setSelectedSlot(BACKPACK_SLOT);
			});
			context.waitTicks(5);

			sp.getServer().runOnServer(server -> {
				OmniUpgradeWrapper omni = omniOf(server.getPlayerList().getPlayers().get(0));
				ItemStack cobble = new ItemStack(Items.COBBLESTONE);
				ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
				System.out.println("[BackpackOmniInsertClientGameTest] canPlace cobblestone: " + omni.canPlace(STACKABLE_PLACE, cobble, false));
				System.out.println("[BackpackOmniInsertClientGameTest] canPlace diamond pickaxe: " + omni.canPlace(NON_STACKABLE_PLACE, pickaxe, false));
				omni.setInner(STACKABLE_PLACE, cobble, 64);
				omni.setInner(NON_STACKABLE_PLACE, pickaxe, 1);
				omni.persist();
			});
			context.waitTicks(5);

			int cobbleCount = sp.getServer().computeOnServer(server -> omniOf(server.getPlayerList().getPlayers().get(0)).getInnerCount(STACKABLE_PLACE));
			int pickaxeCount = sp.getServer().computeOnServer(server -> omniOf(server.getPlayerList().getPlayers().get(0)).getInnerCount(NON_STACKABLE_PLACE));
			boolean pickaxeIsPickaxe = sp.getServer().computeOnServer(server ->
					omniOf(server.getPlayerList().getPlayers().get(0)).getInner(NON_STACKABLE_PLACE).is(Items.DIAMOND_PICKAXE));
			System.out.println("[BackpackOmniInsertClientGameTest] stored cobblestone " + cobbleCount + ", diamond pickaxe " + pickaxeCount
					+ " (is pickaxe " + pickaxeIsPickaxe + ")");
			if (cobbleCount != 64) {
				throw new AssertionError("omni stackable insert: expected 64 cobblestone, got " + cobbleCount);
			}
			if (pickaxeCount != 1 || !pickaxeIsPickaxe) {
				throw new AssertionError("omni non-stackable insert failed: count " + pickaxeCount + ", is pickaxe " + pickaxeIsPickaxe);
			}

			// open the backpack on the omni tab
			context.getInput().pressKey(GLFW.GLFW_KEY_5);
			context.waitTicks(5);
			context.getInput().pressMouse(1);
			context.waitTicks(25);
			System.out.println("[BackpackOmniInsertClientGameTest] screenshot " + context.takeScreenshot("m0807-omni-insert-1-tab"));
		}
	}
}
