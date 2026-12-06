package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

/** Placing upgrades into upgrade slots through real menu clicks (what a player does). */
public class BackpackUpgradeSlotClickGameTests {
	private static final int PLAYER_SLOT = 20;

	private static void place(GameTestHelper helper, Item upgrade) {
		ItemStack backpack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		BackpackWrapper.fromStack(backpack).getInventoryHandler();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		if (menu.upgradeSlots.isEmpty()) {
			throw new AssertionError("no upgrade slots in menu");
		}
		var slot = menu.upgradeSlots.getFirst();
		menu.setCarried(new ItemStack(upgrade));
		if (!slot.mayPlace(menu.getCarried())) {
			throw new AssertionError("mayPlace false for " + upgrade + " handlerValid=" + net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper.fromStack(backpack).getUpgradeHandler().isValid(0, net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(menu.getCarried())) + " canAdd=" + ((net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem<?>) upgrade).canAddUpgradeTo(menu.getStorageWrapper(), menu.getCarried(), true, false) + " error=" + menu.getErrorUpgradeSlotChangeResult().map(r -> r.getErrorMessage().map(m -> m.getString()).orElse("?")).orElse("none"));
		}
		menu.clicked(slot.index, 0, ContainerInput.PICKUP, player);
		ItemStack placed = menu.upgradeSlots.getFirst().getItem();
		if (placed.getItem() != upgrade) {
			throw new AssertionError("upgrade not placed via click: slot has " + placed + ", carried " + menu.getCarried());
		}
	}

	@GameTest
	public void clickPlacesStackUpgrade(GameTestHelper helper) {
		place(helper, ModItems.STACK_UPGRADE_TIER_1.get());
		helper.succeed();
	}

	@GameTest
	public void clickPlacesMagnetUpgrade(GameTestHelper helper) {
		place(helper, ModItems.MAGNET_UPGRADE.get());
		helper.succeed();
	}

	@GameTest
	public void upgradeRecipesAreLoaded(GameTestHelper helper) {
		var rm = helper.getLevel().getServer().getRecipeManager();
		java.util.Set<String> ids = new java.util.TreeSet<>();
		rm.getRecipes().forEach(h -> ids.add(h.id().identifier().toString()));
		StringBuilder missing = new StringBuilder();
		for (String n : new String[] {"magnet_upgrade", "stack_upgrade_tier_1", "pickup_upgrade", "capacity_upgrade_1", "omni_upgrade", "backpack"}) {
			if (!ids.contains("sophisticatedbackpacks:" + n)) {
				missing.append(n).append(' ');
			}
		}
		long total = ids.stream().filter(i -> i.startsWith("sophisticatedbackpacks:")).count();
		if (missing.length() > 0) {
			throw new AssertionError("recipes missing: " + missing + " (loaded sophisticatedbackpacks recipes: " + total + ")");
		}
		helper.succeed();
	}

	@GameTest
	public void clickPlacesEveryUpgrade(GameTestHelper helper) {
		StringBuilder failed = new StringBuilder();
		for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
			var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
			if (!id.getNamespace().startsWith("sophisticated") || !(item instanceof net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem<?>)) {
				continue;
			}
			try {
				place(helper, item);
			} catch (AssertionError e) {
				failed.append(id.getPath()).append(": ").append(e.getMessage()).append("\n");
			}
		}
		if (failed.length() > 0) {
			throw new AssertionError("upgrades not placeable via click:\n" + failed);
		}
		helper.succeed();
	}

	@GameTest
	public void conversionRightClickConvertsInstalledStackUpgrade(GameTestHelper helper) {
		ItemStack backpack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		BackpackWrapper.fromStack(backpack).getInventoryHandler();
		BackpackWrapper.fromStack(backpack).getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.STACK_UPGRADE_TIER_3.get()));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		menu.setCarried(new ItemStack(ModItems.STACK_UPGRADE_TIER_3_TO_TIER_4_CONVERSION.get()));
		menu.clicked(menu.upgradeSlots.getFirst().index, 1, ContainerInput.PICKUP, player);
		ItemStack result = menu.upgradeSlots.getFirst().getItem();
		if (!result.is(ModItems.STACK_UPGRADE_TIER_4.get())) {
			throw new AssertionError("conversion did not convert: slot has " + result);
		}
		helper.succeed();
	}

	@GameTest
	public void capacityUpgradeSmithingRecipeAddsSlots(GameTestHelper helper) {
		var recipe = new net.p3pp3rf1y.sophisticatedbackpacks.crafting.CapacityUpgradeSmithingRecipe(
				net.minecraft.world.item.crafting.Ingredient.of(ModItems.IRON_BACKPACK.get()),
				net.minecraft.world.item.crafting.Ingredient.of(ModItems.CAPACITY_UPGRADE_1.get()));
		ItemStack backpack = new ItemStack(ModItems.IRON_BACKPACK.get());
		BackpackWrapper.fromStack(backpack).getInventoryHandler().setStackInSlot(0, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 3));
		var input = new net.minecraft.world.item.crafting.SmithingRecipeInput(ItemStack.EMPTY, backpack, new ItemStack(ModItems.CAPACITY_UPGRADE_1.get()));
		if (!recipe.matches(input, helper.getLevel())) {
			throw new AssertionError("smithing recipe does not match backpack + capacity upgrade");
		}
		ItemStack result = recipe.assemble(input);
		int before = ((net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem) backpack.getItem()).getNumberOfSlots();
		int after = result.getOrDefault(net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), -1);
		if (after != before + ModItems.CAPACITY_UPGRADE_1.get().getAdditionalSlots()) {
			throw new AssertionError("expected " + (before + 27) + " slots, got " + after);
		}
		if (!BackpackWrapper.fromStack(result).getInventoryHandler().getStackInSlot(0).is(net.minecraft.world.item.Items.DIAMOND)) {
			throw new AssertionError("contents lost");
		}
		helper.succeed();
	}

	private static void stackAndTake(GameTestHelper helper, Item stackUpgrade) {
		ItemStack backpack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		var wrapper = BackpackWrapper.fromStack(backpack);
		wrapper.getInventoryHandler();
		if (stackUpgrade != null) {
			wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(stackUpgrade));
		}
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		String label = String.valueOf(stackUpgrade);
		var slot = menu.getSlot(0);
		// put 10 cobblestone, then add 5 more on top (must stack to 15)
		menu.setCarried(new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 10));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.setCarried(new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 5));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		if (slot.getItem().getCount() != 15 || !menu.getCarried().isEmpty()) {
			throw new AssertionError(label + ": stacking failed: slot " + slot.getItem() + ", carried " + menu.getCarried());
		}
		// the handler (what is saved) must agree with the slot view
		if (wrapper.getInventoryHandler().getStackInSlot(0).getCount() != 15) {
			throw new AssertionError(label + ": handler disagrees: " + wrapper.getInventoryHandler().getStackInSlot(0));
		}
		// take everything out with an empty cursor
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		if (menu.getCarried().getCount() != 15 || !slot.getItem().isEmpty()) {
			throw new AssertionError(label + ": taking out failed: carried " + menu.getCarried() + ", slot " + slot.getItem());
		}
		// put back and take half with right click
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		menu.clicked(0, 1, ContainerInput.PICKUP, player);
		if (menu.getCarried().getCount() != 8 || slot.getItem().getCount() != 7) {
			throw new AssertionError(label + ": right click half failed: carried " + menu.getCarried() + ", slot " + slot.getItem());
		}
	}

	@GameTest
	public void stackingAndTakingWithoutStackUpgrade(GameTestHelper helper) {
		stackAndTake(helper, null);
		helper.succeed();
	}

	@GameTest
	public void stackingAndTakingWithTier1(GameTestHelper helper) {
		stackAndTake(helper, ModItems.STACK_UPGRADE_TIER_1.get());
		helper.succeed();
	}

	@GameTest
	public void stackingAndTakingWithOmega(GameTestHelper helper) {
		stackAndTake(helper, ModItems.STACK_UPGRADE_OMEGA_TIER.get());
		helper.succeed();
	}

	/** the owner's flow: shift-click omni and sand into the backpack, close, reopen, everything must still be there (and removable) */
	@GameTest
	public void quickMoveCloseReopenKeepsContents(GameTestHelper helper) {
		ItemStack backpack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		BackpackWrapper.fromStack(backpack).getInventoryHandler();
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(PLAYER_SLOT, backpack);
		player.getInventory().setItem(1, new ItemStack(ModItems.OMNI_UPGRADE.get()));
		player.getInventory().setItem(2, new ItemStack(net.minecraft.world.item.Items.SAND, 3));
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		int hotbarOmni = -1;
		int hotbarSand = -1;
		for (int i = 0; i < menu.slots.size(); i++) {
			var sl = menu.slots.get(i);
			if (sl.getItem().is(ModItems.OMNI_UPGRADE.get())) {
				hotbarOmni = i;
			} else if (sl.getItem().is(net.minecraft.world.item.Items.SAND)) {
				hotbarSand = i;
			}
		}
		menu.clicked(hotbarOmni, 0, ContainerInput.QUICK_MOVE, player);
		menu.clicked(hotbarSand, 0, ContainerInput.QUICK_MOVE, player);
		menu.removed(player);
		int sandBefore = countSand(BackpackWrapper.fromStack(player.getInventory().getItem(PLAYER_SLOT)));
		BackpackContainer menu2 = new BackpackContainer(2, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, PLAYER_SLOT));
		var wrapper2 = BackpackWrapper.fromStack(player.getInventory().getItem(PLAYER_SLOT));
		int upgrades = 0;
		for (int i = 0; i < wrapper2.getUpgradeHandler().getSlotCount(); i++) {
			if (wrapper2.getUpgradeHandler().getStackInSlot(i).is(ModItems.OMNI_UPGRADE.get())) {
				upgrades++;
			}
		}
		int sand = countSand(wrapper2);
		int menuSand = 0;
		for (var sl : menu2.slots) {
			if (sl instanceof net.p3pp3rf1y.sophisticatedcore.common.gui.StorageInventorySlot && sl.getItem().is(net.minecraft.world.item.Items.SAND)) {
				menuSand += sl.getItem().getCount();
			}
		}
		if (upgrades != 1 || sand != 3 || menuSand != 3 || sandBefore != 3) {
			throw new AssertionError("after reopen: omni upgrades=" + upgrades + " (expected 1), sand in backpack=" + sand + " before reopen=" + sandBefore
					+ " in menu=" + menuSand + " (expected 3), upgrade slots in menu=" + menu2.upgradeSlots.size());
		}
		helper.succeed();
	}

	private static int countSand(net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper wrapper) {
		int total = 0;
		var handler = wrapper.getInventoryHandler();
		for (int i = 0; i < handler.getSlotCount(); i++) {
			if (handler.getStackInSlot(i).is(net.minecraft.world.item.Items.SAND)) {
				total += handler.getStackInSlot(i).getCount();
			}
		}
		return total;
	}
}
