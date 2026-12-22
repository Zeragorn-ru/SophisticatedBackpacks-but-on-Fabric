package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackSlotLimit;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.crafting.CapacityUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

import java.util.List;

/**
 * Capacity upgrade limit, recipe and large-inventory checks. Run with: ./gradlew runGameTest
 */
public class BackpackCapacityGameTests {
	private static final ItemVariant COBBLE = ItemVariant.of(Items.COBBLESTONE);
	private static final int ITEM_CAP = 10240;
	private static final int BIG_INVENTORY_SLOTS = 5000;
	private static final long BIG_INVENTORY_MAX_MILLIS = 3000;

	private static Storage<ItemVariant> storageOf(ItemStack stack) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		if (storage == null) {
			throw new AssertionError("no ItemStorage.ITEM for backpack stack");
		}
		return storage;
	}

	private static ItemStack newBackpack() {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		return stack;
	}

	private static ItemStack withInventorySlots(ItemStack stack, int slots) {
		stack.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), slots);
		return stack;
	}

	private static int inventorySlots(ItemStack stack) {
		return BackpackWrapper.fromStack(stack).getInventoryHandler().getSlotCount();
	}

	private static long count(Storage<ItemVariant> storage) {
		long total = 0;
		for (var view : storage) {
			if (view.getResource().equals(COBBLE)) {
				total += view.getAmount();
			}
		}
		return total;
	}

	private static CraftingInput pair(ItemStack first, ItemStack second) {
		return CraftingInput.of(2, 1, List.of(first, second));
	}

	private static CapacityUpgradeRecipe recipeFor(Item upgrade) {
		return new CapacityUpgradeRecipe(Ingredient.of(upgrade));
	}

	private static int highestTierSlots() {
		return Math.max(
				Math.max(
						Math.max(ModItems.BACKPACK.get().getNumberOfSlots(), ModItems.COPPER_BACKPACK.get().getNumberOfSlots()),
						Math.max(ModItems.IRON_BACKPACK.get().getNumberOfSlots(), ModItems.GOLD_BACKPACK.get().getNumberOfSlots())),
				Math.max(ModItems.DIAMOND_BACKPACK.get().getNumberOfSlots(), ModItems.NETHERITE_BACKPACK.get().getNumberOfSlots()));
	}

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	@GameTest
	public void limitAutoEqualsItemCount(GameTestHelper helper) {
		int itemCount = BuiltInRegistries.ITEM.size();
		int configured = Config.COMMON_SPEC.isLoaded() ? Config.COMMON.maxInventorySlots.get() : 0;
		// automatic mode: min(10240, item count), but never below the highest tier
		check(BackpackSlotLimit.resolve(0, highestTierSlots(), itemCount) == Math.max(Math.min(ITEM_CAP, itemCount), highestTierSlots()),
				"auto limit is not min(10240, item count)");
		check(BackpackSlotLimit.resolve(0, 0, itemCount) == Math.min(ITEM_CAP, itemCount), "auto limit without tier floor is wrong");
		check(BackpackSlotLimit.max() == BackpackSlotLimit.resolve(configured, highestTierSlots(), itemCount),
				"max() does not follow the config value");
		helper.succeed();
	}

	@GameTest
	public void limitRespectsConfigCapAndTierFloor(GameTestHelper helper) {
		int itemCount = BuiltInRegistries.ITEM.size();
		check(BackpackSlotLimit.resolve(50_000, 0, itemCount) == ITEM_CAP, "configured value above 10240 is not capped");
		check(BackpackSlotLimit.resolve(200, 0, itemCount) == 200, "configured value ignored");
		check(BackpackSlotLimit.resolve(10, 120, itemCount) == 120, "limit dropped below the highest tier");
		helper.succeed();
	}

	@GameTest
	public void allCapacityTiersCanBeCraftedAndApplied(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos craftingPos = new BlockPos(1, 2, 1);
		BlockPos smithingPos = new BlockPos(2, 2, 1);
		helper.setBlock(craftingPos, Blocks.CRAFTING_TABLE);
		helper.setBlock(smithingPos, Blocks.SMITHING_TABLE);
		CraftingMenu crafting = new CraftingMenu(1, player.getInventory(),
				ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(craftingPos)));
		SmithingMenu smithing = new SmithingMenu(2, player.getInventory(),
				ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(smithingPos)));
		List<Item> upgrades = List.of(ModItems.CAPACITY_UPGRADE_1.get(), ModItems.CAPACITY_UPGRADE_2.get(),
				ModItems.CAPACITY_UPGRADE_3.get(), ModItems.CAPACITY_UPGRADE_4.get());
		List<Item> materials = List.of(Items.IRON_INGOT, Items.IRON_BLOCK, Items.GOLD_BLOCK, Items.NETHERITE_INGOT);
		int[] additionalSlots = {27, 108, 432, 1728};
		int previousLimit = Config.COMMON.maxInventorySlots.get();
		try {
			Config.COMMON.maxInventorySlots.set(10_240);
			for (int tier = 0; tier < upgrades.size(); tier++) {
				for (int index = 0; index < 9; index++) {
					ItemStack ingredient = index == 4 ? new ItemStack(tier == 0 ? ModItems.UPGRADE_BASE.get() : upgrades.get(tier - 1))
							: tier == 0 && index % 2 == 0 ? ItemStack.EMPTY : new ItemStack(materials.get(tier));
					crafting.getSlot(index + 1).set(ingredient);
				}
				ItemStack upgrade = crafting.getSlot(0).safeTake(1, 1, player);
				check(upgrade.is(upgrades.get(tier)), "Не удалось изготовить расширение уровня " + (tier + 1));
				ItemStack backpack = newBackpack();
				Item backpackItem = backpack.getItem();
				int before = inventorySlots(backpack);
				try (Transaction tx = Transaction.openOuter()) {
					check(storageOf(backpack).insert(COBBLE, 64, tx) == 64, "Не удалось заполнить тестовый рюкзак");
					tx.commit();
				}
				smithing.getSlot(SmithingMenu.BASE_SLOT).set(backpack);
				smithing.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(upgrade);
				ItemStack result = smithing.getSlot(SmithingMenu.RESULT_SLOT).safeTake(1, 1, player);
				check(result.is(backpackItem), "Кузница не выдала рюкзак для уровня " + (tier + 1) + ": " + result);
				check(inventorySlots(result) == before + additionalSlots[tier],
						"Неверная вместимость для уровня " + (tier + 1) + ": " + inventorySlots(result));
				check(count(storageOf(result)) == 64, "Кузница не сохранила содержимое рюкзака");
				check(smithing.getSlot(SmithingMenu.BASE_SLOT).container.isEmpty(), "Кузница не израсходовала ингредиенты");
			}
		} finally {
			Config.COMMON.maxInventorySlots.set(previousLimit);
		}
		helper.succeed();
	}

	@GameTest
	public void recipeAddsSlotsAndKeepsContents(GameTestHelper helper) {
		ItemStack backpack = newBackpack();
		int before = inventorySlots(backpack);
		try (Transaction tx = Transaction.openOuter()) {
			check(storageOf(backpack).insert(COBBLE, 64, tx) == 64, "insert did not accept 64");
			tx.commit();
		}
		ItemStack upgrade = new ItemStack(ModItems.CAPACITY_UPGRADE_1.get());
		CapacityUpgradeRecipe recipe = recipeFor(ModItems.CAPACITY_UPGRADE_1.get());
		CraftingInput input = pair(upgrade, backpack);

		check(recipe.matches(input, helper.getLevel()), "recipe does not match backpack + capacity upgrade 1");
		ItemStack result = recipe.assemble(input);
		check(!result.isEmpty(), "recipe produced no result");
		check(result.getItem() == backpack.getItem(), "result is not the same backpack item");
		check(inventorySlots(result) == before + 27, "result has " + inventorySlots(result) + " slots, expected " + (before + 27));
		check(count(storageOf(result)) == 64, "contents not preserved: " + count(storageOf(result)));
		check(inventorySlots(backpack) == before, "assemble mutated the input backpack");
		helper.succeed();
	}

	@GameTest
	public void recipeRefusesAboveLimitAndWrongInputs(GameTestHelper helper) {
		int limit = BackpackSlotLimit.max();
		CapacityUpgradeRecipe recipe = recipeFor(ModItems.CAPACITY_UPGRADE_1.get());
		ItemStack upgrade = new ItemStack(ModItems.CAPACITY_UPGRADE_1.get());

		ItemStack over = withInventorySlots(newBackpack(), limit - 26);
		check(!recipe.matches(pair(over, upgrade), helper.getLevel()), "recipe accepted a result above the limit");
		check(recipe.assemble(pair(over, upgrade)).isEmpty(), "recipe produced a result above the limit");

		ItemStack exact = withInventorySlots(newBackpack(), limit - 27);
		check(recipe.matches(pair(exact, upgrade), helper.getLevel()), "recipe refused a result exactly at the limit");
		check(inventorySlots(recipe.assemble(pair(exact, upgrade))) == limit, "result at the limit has the wrong slot count");

		check(!recipe.matches(pair(newBackpack(), new ItemStack(Items.COBBLESTONE)), helper.getLevel()), "recipe accepted a non-upgrade item");
		check(!recipe.matches(pair(newBackpack(), new ItemStack(ModItems.CAPACITY_UPGRADE_2.get())), helper.getLevel()),
				"recipe accepted the wrong capacity tier");
		helper.succeed();
	}

	@GameTest
	public void bigBackpackCreateInsertRollbackCodec(GameTestHelper helper) {
		long start = System.nanoTime();
		ItemStack stack = withInventorySlots(newBackpack(), BIG_INVENTORY_SLOTS);
		check(inventorySlots(stack) == BIG_INVENTORY_SLOTS, "backpack has " + inventorySlots(stack) + " slots, expected " + BIG_INVENTORY_SLOTS);

		Storage<ItemVariant> storage = storageOf(stack);
		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 64, tx) == 64, "insert into big backpack not accepted");
			tx.commit();
		}
		check(count(storageOf(stack)) == 64, "committed insert missing");

		try (Transaction tx = Transaction.openOuter()) {
			check(storage.insert(COBBLE, 64, tx) == 64, "second insert not accepted");
			// no commit: closes -> aborts
		}
		check(count(storageOf(stack)) == 64, "rollback left items: " + count(storageOf(stack)));

		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		var json = ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
		ItemStack decoded = ItemStack.CODEC.parse(ops, json).getOrThrow();
		check(inventorySlots(decoded) == BIG_INVENTORY_SLOTS, "codec round trip lost slot count: " + inventorySlots(decoded));
		check(count(storageOf(decoded)) == 64, "codec round trip lost contents");

		long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;
		check(elapsedMillis < BIG_INVENTORY_MAX_MILLIS, "create+insert+codec took " + elapsedMillis + " ms");
		helper.succeed();
	}

	@GameTest
	public void capacityBackpackMenuAcceptsItems(GameTestHelper helper) {
		ItemStack backpack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		BackpackWrapper.fromStack(backpack).setSlotNumbers(144, ModItems.NETHERITE_BACKPACK.get().getNumberOfUpgradeSlots());

		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.getInventory().setItem(0, backpack);
		BackpackContainer menu = new BackpackContainer(1, player, new BackpackContext.Item(PlayerInventoryProvider.MAIN_INVENTORY, 0));
		check(menu.getNumberOfStorageInventorySlots() >= 144,
				"capacity-upgraded menu has only " + menu.getNumberOfStorageInventorySlots() + " slots");

		menu.setCarried(new ItemStack(Items.DIRT, 32));
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		ItemStack stored = BackpackWrapper.fromStack(backpack).getInventoryHandler().getStackInSlot(0);
		check(stored.is(Items.DIRT) && stored.getCount() == 32, "capacity-upgraded backpack did not accept items: " + stored);
		helper.succeed();
	}
}
