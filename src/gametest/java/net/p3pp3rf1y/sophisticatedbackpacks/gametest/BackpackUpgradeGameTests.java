package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.deposit.DepositUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.restock.RestockUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;

/**
 * Server-side behaviour checks for item upgrades. Run with: ./gradlew runGameTest
 *
 * Not testable headless (GUI/menu or client driven, no server entry point): crafting upgrade (container menu only),
 * tool swapper (driven by block-break/attack events from the client side handler), stonecutter, smelting menus, jukebox.
 */
public class BackpackUpgradeGameTests {
	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static ItemStack backpackWith(Item... upgrades) {
		ItemStack stack = new ItemStack(ModItems.BACKPACK.get());
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		for (int i = 0; i < upgrades.length; i++) {
			wrapper.getUpgradeHandler().setStackInSlot(i, new ItemStack(upgrades[i]));
		}
		return stack;
	}

	private static <T> T upgrade(ItemStack backpack, Class<T> cls) {
		List<T> list = BackpackWrapper.fromStack(backpack).getUpgradeHandler().getWrappersThatImplement(cls);
		check(!list.isEmpty(), "upgrade wrapper not found: " + cls.getSimpleName());
		return list.get(0);
	}

	private static long count(ItemStack backpack, Item item) {
		long total = 0;
		var inv = BackpackWrapper.fromStack(backpack).getInventoryHandler();
		for (int i = 0; i < inv.getSlotCount(); i++) {
			ItemStack s = inv.getStackInSlot(i);
			if (s.is(item)) {
				total += s.getCount();
			}
		}
		return total;
	}

	private static void insert(ItemStack backpack, Item item, int amount) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(backpack, ContainerItemContext.withConstant(backpack));
		check(storage != null, "no item storage");
		try (Transaction tx = Transaction.openOuter()) {
			storage.insert(ItemVariant.of(item), amount, tx);
			tx.commit();
		}
	}

	private static void setAllowList(FilterLogic logic, boolean allow, Item... items) {
		logic.setAllowList(allow);
		for (int i = 0; i < items.length; i++) {
			logic.getFilterHandler().setStackInSlot(i, new ItemStack(items[i]));
		}
	}

	private static ServerPlayer playerWith(GameTestHelper helper, ItemStack backpack) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		// mock players spawn at 0,0,0 (unloaded chunk); move into the test structure so world entities are reachable
		var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5));
		player.setPos(pos.x, pos.y, pos.z);
		player.getInventory().setItem(20, backpack);
		return player;
	}

	private static ItemEntity dropAt(GameTestHelper helper, ServerPlayer player, Item item, int count) {
		ItemEntity entity = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(item, count));
		entity.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static ChestBlockEntity chest(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.CHEST);
		return (ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
	}

	private static Storage<ItemVariant> storageOf(GameTestHelper helper) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), null);
		check(storage != null, "no storage on chest");
		return storage;
	}

	// (1) pickup upgrade
	@GameTest
	public void pickupUpgradeAbsorbsItemEntity(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.PICKUP_UPGRADE.get());
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity entity = dropAt(helper, player, Items.COBBLESTONE, 10);
		check(CommonEventHandler.onItemPickup(player, entity), "pickup was not handled by the backpack");
		check(entity.getItem().isEmpty(), "entity still holds items: " + entity.getItem());
		check(count(backpack, Items.COBBLESTONE) == 10, "backpack has " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void pickupUpgradeRespectsFilter(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.PICKUP_UPGRADE.get());
		setAllowList(upgrade(backpack, PickupUpgradeWrapper.class).getFilterLogic(), true, Items.COBBLESTONE);
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity dirt = dropAt(helper, player, Items.DIRT, 5);
		check(!CommonEventHandler.onItemPickup(player, dirt), "filtered item must not be taken by backpack");
		check(count(backpack, Items.DIRT) == 0, "dirt leaked into backpack");
		ItemEntity cobble = dropAt(helper, player, Items.COBBLESTONE, 5);
		check(CommonEventHandler.onItemPickup(player, cobble), "allowed item not taken");
		check(count(backpack, Items.COBBLESTONE) == 5, "cobble count " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void pickupWithoutUpgradeDoesNothing(GameTestHelper helper) {
		ItemStack backpack = backpackWith();
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity entity = dropAt(helper, player, Items.COBBLESTONE, 10);
		check(!CommonEventHandler.onItemPickup(player, entity), "backpack without pickup upgrade took items");
		helper.succeed();
	}

	// (2) magnet upgrade
	@GameTest
	public void magnetUpgradePullsItemsOnTick(GameTestHelper helper) {
		MagnetUpgradeWrapper.onWorldUnload(); // server tick sets the global cooldown; reset like a fresh world
		ItemStack backpack = backpackWith(ModItems.MAGNET_UPGRADE.get());
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity entity = dropAt(helper, player, Items.COBBLESTONE, 12);
		upgrade(backpack, ITickableUpgrade.class).tick(player, helper.getLevel(), player.blockPosition());
		check(entity.getItem().isEmpty() || !entity.isAlive(), "item entity not consumed: " + entity.getItem());
		check(count(backpack, Items.COBBLESTONE) == 12, "backpack has " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void magnetUpgradeRespectsFilter(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.MAGNET_UPGRADE.get());
		setAllowList(upgrade(backpack, MagnetUpgradeWrapper.class).getFilterLogic(), false, Items.DIRT);
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity dirt = dropAt(helper, player, Items.DIRT, 3);
		ItemEntity cobble = dropAt(helper, player, Items.COBBLESTONE, 4);
		upgrade(backpack, ITickableUpgrade.class).tick(player, helper.getLevel(), player.blockPosition());
		check(count(backpack, Items.DIRT) == 0 && dirt.isAlive(), "denylisted dirt was pulled");
		check(count(backpack, Items.COBBLESTONE) == 4, "cobble not pulled");
		helper.succeed();
	}

	// (3) filter logic
	@GameTest
	public void filterAllowAndDenyList(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.PICKUP_UPGRADE.get());
		FilterLogic logic = upgrade(backpack, IFilteredUpgrade.class).getFilterLogic();
		setAllowList(logic, true, Items.COBBLESTONE);
		check(logic.matchesFilter(new ItemStack(Items.COBBLESTONE)), "allowlist rejects listed");
		check(!logic.matchesFilter(new ItemStack(Items.DIRT)), "allowlist accepts unlisted");
		check(logic.matchesFilter(ItemVariant.of(Items.COBBLESTONE)) && !logic.matchesFilter(ItemVariant.of(Items.DIRT)), "variant allowlist");
		check(!logic.matchesFilter(ItemStack.EMPTY), "empty stack matched");
		logic.setAllowList(false);
		check(!logic.matchesFilter(new ItemStack(Items.COBBLESTONE)), "denylist accepts listed");
		check(logic.matchesFilter(new ItemStack(Items.DIRT)), "denylist rejects unlisted");
		helper.succeed();
	}

	// (4) deposit / restock
	@GameTest
	public void depositUpgradeMovesItemsIntoContainer(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.DEPOSIT_UPGRADE.get());
		insert(backpack, Items.COBBLESTONE, 100);
		insert(backpack, Items.DIRT, 30);
		DepositUpgradeWrapper deposit = upgrade(backpack, DepositUpgradeWrapper.class);
		setAllowList(deposit.getFilterLogic(), true, Items.COBBLESTONE);
		ChestBlockEntity container = chest(helper);
		var moved = deposit.depositToHandler(storageOf(helper));
		int inContainer = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			check(container.getItem(i).isEmpty() || container.getItem(i).is(Items.COBBLESTONE), "unexpected deposit " + container.getItem(i));
			inContainer += container.getItem(i).getCount();
		}
		check(!moved.isEmpty() && inContainer == 100, "container has " + inContainer + " moved " + moved.size());
		check(count(backpack, Items.COBBLESTONE) == 0, "cobble remains in backpack: " + count(backpack, Items.COBBLESTONE));
		check(count(backpack, Items.DIRT) == 30, "dirt was deposited though filtered");
		helper.succeed();
	}

	@GameTest
	public void depositIntoFullContainerKeepsItems(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.DEPOSIT_UPGRADE.get());
		insert(backpack, Items.COBBLESTONE, 10);
		DepositUpgradeWrapper deposit = upgrade(backpack, DepositUpgradeWrapper.class);
		setAllowList(deposit.getFilterLogic(), true, Items.COBBLESTONE);
		ChestBlockEntity container = chest(helper);
		for (int i = 0; i < container.getContainerSize(); i++) {
			container.setItem(i, new ItemStack(Items.DIRT, 64));
		}
		deposit.depositToHandler(storageOf(helper));
		check(count(backpack, Items.COBBLESTONE) == 10, "items lost on failed deposit: " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void restockUpgradeTakesMatchingItemsFromContainer(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.RESTOCK_UPGRADE.get());
		insert(backpack, Items.COBBLESTONE, 1);
		RestockUpgradeWrapper restock = upgrade(backpack, RestockUpgradeWrapper.class);
		setAllowList(restock.getFilterLogic(), true, Items.COBBLESTONE);
		ChestBlockEntity container = chest(helper);
		container.setItem(0, new ItemStack(Items.COBBLESTONE, 40));
		container.setItem(1, new ItemStack(Items.DIRT, 40));
		var moved = restock.restockFromHandler(storageOf(helper));
		check(!moved.isEmpty(), "nothing restocked");
		check(count(backpack, Items.COBBLESTONE) == 41, "cobble " + count(backpack, Items.COBBLESTONE));
		check(count(backpack, Items.DIRT) == 0, "dirt was restocked though filtered");
		check(container.getItem(0).isEmpty() && container.getItem(1).getCount() == 40, "container state wrong");
		helper.succeed();
	}

	// (5) refill upgrade
	@GameTest
	public void refillUpgradeTopsUpHotbarStack(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.REFILL_UPGRADE.get());
		insert(backpack, Items.COBBLESTONE, 128);
		RefillUpgradeWrapper refill = upgrade(backpack, RefillUpgradeWrapper.class);
		setAllowList(refill.getFilterLogic(), true, Items.COBBLESTONE);
		ServerPlayer player = playerWith(helper, backpack);
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 10));
		refill.tick(player, helper.getLevel(), player.blockPosition());
		int inPlayer = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack s = player.getInventory().getItem(i);
			if (s.is(Items.COBBLESTONE)) {
				inPlayer += s.getCount();
			}
		}
		check(player.getInventory().getItem(0).getCount() == 64, "hotbar stack is " + player.getInventory().getItem(0).getCount());
		check(count(backpack, Items.COBBLESTONE) == 128 - 54, "backpack has " + count(backpack, Items.COBBLESTONE) + " player " + inPlayer);
		helper.succeed();
	}

	// (6) void upgrade
	@GameTest
	public void advancedVoidUpgradeDestroysFilteredInsert(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.ADVANCED_VOID_UPGRADE.get());
		var voidWrapper = upgrade(backpack, net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper.class);
		setAllowList(voidWrapper.getFilterLogic(), true, Items.COBBLESTONE);
		voidWrapper.setVoidType(net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidType.ALWAYS);
		insert(backpack, Items.COBBLESTONE, 64);
		insert(backpack, Items.DIRT, 64);
		check(count(backpack, Items.COBBLESTONE) == 0, "cobble not voided: " + count(backpack, Items.COBBLESTONE));
		check(count(backpack, Items.DIRT) == 64, "dirt voided though not in allowlist");
		helper.succeed();
	}

	@GameTest
	public void voidUpgradeVoidsSlotOverflow(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.VOID_UPGRADE.get());
		var voidWrapper = upgrade(backpack, net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper.class);
		voidWrapper.setVoidType(net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidType.SLOT_OVERFLOW);
		setAllowList(voidWrapper.getFilterLogic(), true, Items.COBBLESTONE);
		insert(backpack, Items.COBBLESTONE, 64);
		// fill every other slot so the only cobble slot is full
		var inv = BackpackWrapper.fromStack(backpack).getInventoryHandler();
		for (int i = 1; i < inv.getSlotCount(); i++) {
			inv.setStackInSlot(i, new ItemStack(Items.STONE_BUTTON, 64));
		}
		long before = count(backpack, Items.COBBLESTONE);
		insert(backpack, Items.COBBLESTONE, 20);
		check(before == 64 && count(backpack, Items.COBBLESTONE) == 64, "overflow not handled: " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	// (6) feeding upgrade
	@GameTest
	public void feedingUpgradeFeedsHungryPlayer(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.FEEDING_UPGRADE.get());
		insert(backpack, Items.BREAD, 5);
		ServerPlayer player = playerWith(helper, backpack);
		player.getFoodData().setFoodLevel(5);
		var feeding = upgrade(backpack, FeedingUpgradeWrapper.class);
		feeding.tick(player, helper.getLevel(), player.blockPosition());
		check(player.getFoodData().getFoodLevel() > 5, "food level unchanged: " + player.getFoodData().getFoodLevel());
		check(count(backpack, Items.BREAD) < 5, "no bread consumed, food " + player.getFoodData().getFoodLevel() + " slot0=" + BackpackWrapper.fromStack(backpack).getInventoryHandler().getStackInSlot(0) + " slot1=" + BackpackWrapper.fromStack(backpack).getInventoryHandler().getStackInSlot(1));
		helper.succeed();
	}

	@GameTest
	public void feedingUpgradeLeavesFullPlayerAlone(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.FEEDING_UPGRADE.get());
		insert(backpack, Items.BREAD, 5);
		ServerPlayer player = playerWith(helper, backpack);
		player.getFoodData().setFoodLevel(20);
		upgrade(backpack, FeedingUpgradeWrapper.class).tick(player, helper.getLevel(), player.blockPosition());
		check(count(backpack, Items.BREAD) == 5, "bread eaten by a full player");
		helper.succeed();
	}

	// (6) compacting upgrade
	@GameTest
	public void compactingUpgradeCompactsTwoByTwo(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.COMPACTING_UPGRADE.get());
		// basic compacting only compacts reversible (uncraftable) recipes by default; sand -> sandstone has no reverse recipe
		upgrade(backpack, net.p3pp3rf1y.sophisticatedcore.upgrades.compacting.CompactingUpgradeWrapper.class).setCompactNonUncraftable(true);
		insert(backpack, Items.SAND, 8);
		check(count(backpack, Items.SANDSTONE) == 2 && count(backpack, Items.SAND) == 0,
				"sand " + count(backpack, Items.SAND) + " sandstone " + count(backpack, Items.SANDSTONE));
		helper.succeed();
	}

	@GameTest
	public void advancedCompactingUpgradeCompactsThreeByThree(GameTestHelper helper) {
		ItemStack backpack = backpackWith(ModItems.ADVANCED_COMPACTING_UPGRADE.get());
		insert(backpack, Items.IRON_INGOT, 20);
		check(count(backpack, Items.IRON_BLOCK) == 2 && count(backpack, Items.IRON_INGOT) == 2,
				"ingots " + count(backpack, Items.IRON_INGOT) + " blocks " + count(backpack, Items.IRON_BLOCK));
		helper.succeed();
	}
}
