package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.crafting.BackpackUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedbackpacks.crafting.BasicBackpackRecipe;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

/**
 * Checks that the backpack recipes are loaded and actually craft what a player gets in a crafting table:
 * match + assemble through the real server RecipeManager, plus one full menu-level craft so the
 * ResultSlotMixin -> CommonEventHandler.onBackpackCrafted -> completeTierUpgrade flow runs as for a player.
 * Run with: ./gradlew runGameTest
 */
public class BackpackCraftingGameTests {
	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static RecipeHolder<CraftingRecipe> recipe(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		RecipeHolder<?> holder = server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
				Identifier.fromNamespaceAndPath("sophisticatedbackpacks", name))).orElse(null);
		check(holder != null, "recipe sophisticatedbackpacks:" + name + " is not loaded (dropped by a load condition or failed to parse)");
		return (RecipeHolder<CraftingRecipe>) holder;
	}

	/** 3x3 grid filled row-major: SLS / SCS / LLL from backpack.json. */
	private static CraftingInput backpackInput() {
		return CraftingInput.of(3, 3, List.of(
				new ItemStack(Items.STRING), new ItemStack(Items.LEATHER), new ItemStack(Items.STRING),
				new ItemStack(Items.STRING), new ItemStack(Items.CHEST), new ItemStack(Items.STRING),
				new ItemStack(Items.LEATHER), new ItemStack(Items.LEATHER), new ItemStack(Items.LEATHER)));
	}

	/** 3x3 grid filled row-major: " P " / SBS / RRR from pickup_upgrade.json. */
	private static CraftingInput pickupUpgradeInput() {
		return CraftingInput.of(3, 3, List.of(
				ItemStack.EMPTY, new ItemStack(Items.STICKY_PISTON), ItemStack.EMPTY,
				new ItemStack(Items.STRING), new ItemStack(ModItems.UPGRADE_BASE.get()), new ItemStack(Items.STRING),
				new ItemStack(Items.REDSTONE), new ItemStack(Items.REDSTONE), new ItemStack(Items.REDSTONE)));
	}

	/** 3x3 grid filled row-major: III/IBI/III (iron_backpack.json) or DDD/DBD/DDD (diamond_backpack.json). */
	private static CraftingInput tierUpgradeInput(ItemStack sourceBackpack, Item metal) {
		List<ItemStack> items = new ArrayList<>();
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				items.add(x == 1 && y == 1 ? sourceBackpack : new ItemStack(metal));
			}
		}
		return CraftingInput.of(3, 3, items);
	}

	private static Optional<RecipeHolder<CraftingRecipe>> findRecipe(GameTestHelper helper, CraftingInput input) {
		return helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
	}

	private static ItemStack backpackWithSlotData(ItemStack stack) {
		// materializes contents uuid + NUMBER_OF_INVENTORY_SLOTS / NUMBER_OF_UPGRADE_SLOTS on the stack
		BackpackWrapper.fromStack(stack).getInventoryHandler();
		return stack;
	}

	// (a) basic backpack
	@GameTest
	public void backpackRecipeExistsWithBasicBackpackSerializer(GameTestHelper helper) {
		RecipeHolder<CraftingRecipe> holder = recipe(helper, "backpack");
		check(holder.value() instanceof BasicBackpackRecipe, "backpack recipe is not a BasicBackpackRecipe: " + holder.value().getClass().getName());
		check(holder.value().getSerializer() == ModItems.BASIC_BACKPACK_RECIPE_SERIALIZER.get(),
				"backpack recipe serializer is not sophisticatedbackpacks:basic_backpack");
		helper.succeed();
	}

	@GameTest
	public void backpackRecipeMatchesAndAssemblesBackpackItem(GameTestHelper helper) {
		CraftingInput input = backpackInput();
		Optional<RecipeHolder<CraftingRecipe>> found = findRecipe(helper, input);
		check(found.isPresent(), "no crafting recipe matched the leather+string+chest grid (backpack.json is broken or was dropped)");
		RecipeHolder<CraftingRecipe> holder = found.get();
		check(holder.id().identifier().getPath().equals("backpack"), "matched recipe is " + holder.id() + ", not backpack");
		ItemStack result = holder.value().assemble(input);
		check(result.getItem() instanceof BackpackItem, "assembled item is " + result.getItem() + ", not a BackpackItem");
		check(result.getItem() == ModItems.BACKPACK.get(), "assembled " + result.getItem() + ", expected sophisticatedbackpacks:backpack");
		check(!result.has(ModCoreDataComponents.STORAGE_UUID.get()), "freshly assembled backpack must have no contents uuid");
		helper.succeed();
	}

	// (b) pickup upgrade (vanilla shaped recipe with the same load condition)
	@GameTest
	public void pickupUpgradeRecipeMatchesAndAssembles(GameTestHelper helper) {
		CraftingInput input = pickupUpgradeInput();
		Optional<RecipeHolder<CraftingRecipe>> found = findRecipe(helper, input);
		check(found.isPresent(), "no crafting recipe matched the pickup upgrade grid");
		RecipeHolder<CraftingRecipe> holder = found.get();
		check(holder.id().identifier().getPath().equals("pickup_upgrade"), "matched recipe is " + holder.id() + ", not pickup_upgrade");
		ItemStack result = holder.value().assemble(input);
		check(result.getItem() == ModItems.PICKUP_UPGRADE.get(), "assembled " + result.getItem() + ", expected pickup_upgrade");
		helper.succeed();
	}

	// (c) tier upgrade iron -> gold (same 9 columns, upgrade completes synchronously)
	@GameTest
	public void ironToGoldBackpackUpgradeMatchesAndAssembles(GameTestHelper helper) {
		recipe(helper, "iron_backpack"); // must be loaded too, it is the source item's own recipe
		CraftingInput input = tierUpgradeInput(backpackWithSlotData(new ItemStack(ModItems.IRON_BACKPACK.get())), Items.GOLD_INGOT);
		Optional<RecipeHolder<CraftingRecipe>> found = findRecipe(helper, input);
		check(found.isPresent(), "no crafting recipe matched the iron->gold grid");
		RecipeHolder<CraftingRecipe> holder = found.get();
		check(holder.id().identifier().getPath().equals("gold_backpack"), "matched recipe is " + holder.id() + ", not gold_backpack");
		check(holder.value() instanceof BackpackUpgradeRecipe, "gold_backpack recipe is not a BackpackUpgradeRecipe: " + holder.value().getClass().getName());
		ItemStack result = holder.value().assemble(input);
		check(result.getItem() == ModItems.GOLD_BACKPACK.get(), "assembled " + result.getItem() + ", expected gold_backpack");
		check(result.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 0) == 81,
				"result inventory slots: " + result.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 0) + ", expected 81");
		check(!result.has(ModDataComponents.TIER_UPGRADE_OPERATION_ID.get()),
				"iron->gold keeps the 9-column layout, so the upgrade must complete synchronously without an operation id");
		helper.succeed();
	}

	// (d) tier upgrade gold -> diamond (9 -> 12 columns): the result carries TIER_UPGRADE_OPERATION_ID
	// and completing the craft (ResultSlotMixin -> CommonEventHandler.onBackpackCrafted) expands the inventory
	@GameTest
	public void goldToDiamondUpgradeCarriesTierOperationId(GameTestHelper helper) {
		CraftingInput input = tierUpgradeInput(backpackWithSlotData(new ItemStack(ModItems.GOLD_BACKPACK.get())), Items.DIAMOND);
		Optional<RecipeHolder<CraftingRecipe>> found = findRecipe(helper, input);
		check(found.isPresent(), "no crafting recipe matched the gold->diamond grid");
		RecipeHolder<CraftingRecipe> holder = found.get();
		check(holder.id().identifier().getPath().equals("diamond_backpack"), "matched recipe is " + holder.id() + ", not diamond_backpack");
		ItemStack result = holder.value().assemble(input);
		check(result.getItem() == ModItems.DIAMOND_BACKPACK.get(), "assembled " + result.getItem() + ", expected diamond_backpack");
		check(result.has(ModDataComponents.TIER_UPGRADE_OPERATION_ID.get()),
				"gold->diamond changes the column layout (9 -> 12), the result must carry TIER_UPGRADE_OPERATION_ID");
		helper.succeed();
	}

	/** Full menu-level craft: fill a real CraftingMenu grid and take the result out of the ResultSlot,
	 * so the ResultSlotMixin / CommonEventHandler.onBackpackCrafted path runs exactly as for a player. */
	@GameTest
	public void tierUpgradeCompletesThroughRealMenuCraft(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		CraftingMenu menu = new CraftingMenu(1, player.getInventory(),
				ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))));
		Container craftSlots = getCraftSlots(menu);
		CraftingInput input = tierUpgradeInput(backpackWithSlotData(new ItemStack(ModItems.GOLD_BACKPACK.get())), Items.DIAMOND);
		for (int i = 0; i < 9; i++) {
			craftSlots.setItem(i, input.getItem(i).copy());
		}
		var resultSlot = menu.getSlot(0);
		check(resultSlot.hasItem(), "result slot is empty after filling the grid (recipe did not match in the menu)");
		check(resultSlot.getItem().getItem() == ModItems.DIAMOND_BACKPACK.get(), "menu result is " + resultSlot.getItem() + ", expected diamond_backpack");
		// ResultSlot#safeTake -> checkTakeAchievements -> mixin -> completeTierUpgrade
		ItemStack taken = resultSlot.safeTake(1, 1, player);
		check(taken.getItem() == ModItems.DIAMOND_BACKPACK.get(), "taken " + taken.getItem() + ", expected diamond_backpack");
		check(!taken.has(ModDataComponents.TIER_UPGRADE_OPERATION_ID.get()),
				"taken stack still carries TIER_UPGRADE_OPERATION_ID; completeTierUpgrade did not run");
		check(taken.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 0) == 108,
				"inventory slots after upgrade: " + taken.getOrDefault(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS.get(), 0));
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(taken);
		check(wrapper.getInventoryHandler().getSlotCount() == 108,
				"inventory handler size after upgrade: " + wrapper.getInventoryHandler().getSlotCount());
		helper.succeed();
	}

	/** Right-clicking a crafting table must open the crafting menu. Guards the Fabric
	 * BlockEvents.USE_ITEM_ON contract in Core's CommonEventHandler: returning the non-null
	 * InteractionResult.PASS there cancels vanilla block use, so the crafting table (and every
	 * other block) never opens its screen. */
	@GameTest
	public void craftingTableOpensWithItemInHand(GameTestHelper helper) {
		helper.setBlock(new net.minecraft.core.BlockPos(1, 2, 1), Blocks.CRAFTING_TABLE);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 2, 1));
		BlockHitResult hitResult = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos, false);
		// with a held item: the Core USE_ITEM_ON listener used to answer PASS (non-null) for this case,
		// which Fabric treats as "handled" and skips the block's own use logic
		player.getInventory().setItem(0, new ItemStack(Items.STICK));
		InteractionResult result = player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hitResult);
		check(player.containerMenu instanceof CraftingMenu,
				"crafting table did not open with an item in hand (USE_ITEM_ON listener swallowed the click): gameMode returned " + result
						+ ", open menu " + player.containerMenu.getClass().getName());
		player.doCloseContainer();
		// and with an empty hand (vanilla useWithoutItem path)
		player.getInventory().setItem(0, ItemStack.EMPTY);
		player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hitResult);
		check(player.containerMenu instanceof CraftingMenu, "crafting table did not open with an empty hand");
		helper.succeed();
	}

	private static Container getCraftSlots(CraftingMenu menu) {
		for (int i = 1; i <= 9; i++) {
			if (menu.getSlot(i).container instanceof CraftingContainer craftingContainer) {
				return craftingContainer;
			}
		}
		throw new AssertionError("no crafting container in CraftingMenu");
	}
}
