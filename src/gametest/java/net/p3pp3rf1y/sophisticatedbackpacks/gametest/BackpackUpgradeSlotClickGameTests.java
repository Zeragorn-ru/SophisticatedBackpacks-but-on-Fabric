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
}
