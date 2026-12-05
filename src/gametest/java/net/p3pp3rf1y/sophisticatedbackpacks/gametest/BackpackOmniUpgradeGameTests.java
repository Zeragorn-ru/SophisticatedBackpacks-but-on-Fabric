package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import com.mojang.serialization.DataResult;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeItem;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni.OmniUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.INestedUpgradeWrappers;

/** Server-side checks of the omni (all-in-one) upgrade container. */
public class BackpackOmniUpgradeGameTests {
	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	/** backpack with omni upgrade in upgrade slot 0 */
	private static ItemStack omniBackpack() {
		ItemStack stack = new ItemStack(ModItems.NETHERITE_BACKPACK.get());
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(stack);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.OMNI_UPGRADE.get()));
		return stack;
	}

	private static OmniUpgradeWrapper omni(ItemStack backpack) {
		return BackpackWrapper.fromStack(backpack).getUpgradeHandler().getTypeWrappers(OmniUpgradeItem.TYPE).getFirst();
	}

	/** places an upgrade into the omni, validating through the rules first */
	private static void place(ItemStack backpack, int place, Item item) {
		ItemStack stack = new ItemStack(item);
		check(omni(backpack).canPlace(place, stack, false).successful(), "rules refused " + item);
		omni(backpack).setInner(place, stack);
	}

	private static <T> T upgrade(ItemStack backpack, Class<T> cls) {
		var list = BackpackWrapper.fromStack(backpack).getUpgradeHandler().getWrappersThatImplement(cls);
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

	private static Storage<ItemVariant> storage(ItemStack backpack) {
		Storage<ItemVariant> storage = ItemStorage.ITEM.find(backpack, ContainerItemContext.withConstant(backpack));
		check(storage != null, "no item storage");
		return storage;
	}

	private static ServerPlayer playerWith(GameTestHelper helper, ItemStack backpack) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1.0, 1.5));
		player.setPos(pos.x, pos.y, pos.z);
		player.getInventory().setItem(20, backpack);
		return player;
	}

	@GameTest
	public void placesAreSumOfPerTypeLimits(GameTestHelper helper) {
		int expected = 0;
		int multi = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			if (item instanceof IUpgradeItem<?> && !(item instanceof OmniUpgradeItem)) {
				int limit = OmniUpgradeItem.getTypeLimit(item);
				expected += limit;
				if (limit == 64) {
					multi++;
				}
			}
		}
		check(multi == 3, "expected smelting, smoking, blasting as multi instance but got " + multi);
		check(OmniUpgradeItem.getTypeLimit(ModItems.FEEDING_UPGRADE.get()) == 1, "feeding limit");
		check(OmniUpgradeItem.getTypeLimit(ModItems.SMELTING_UPGRADE.get()) == 64, "smelting limit");
		check(OmniUpgradeItem.getPlaces() == Math.min(expected, OmniUpgradeItem.MAX_PLACES), "places " + OmniUpgradeItem.getPlaces() + " expected " + expected);
		check(omni(omniBackpack()).getPlaceCount() == OmniUpgradeItem.getPlaces(), "wrapper place count");
		helper.succeed();
	}

	@GameTest
	public void omniRefusesNonUpgradesAndNestingAndDuplicates(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		OmniUpgradeWrapper omni = omni(backpack);
		check(!omni.canPlace(0, new ItemStack(Items.DIRT), false).successful(), "dirt accepted");
		check(!omni.canPlace(0, new ItemStack(ModItems.OMNI_UPGRADE.get()), false).successful(), "nested omni accepted");
		check(!omni.canPlace(0, new ItemStack(ModItems.FEEDING_UPGRADE.get(), 2), false).successful(), "stack of 2 accepted");
		check(omni.canPlace(0, new ItemStack(ModItems.FEEDING_UPGRADE.get()), false).successful(), "feeding refused");
		place(backpack, 0, ModItems.FEEDING_UPGRADE.get());
		check(!omni(backpack).canPlace(1, new ItemStack(ModItems.FEEDING_UPGRADE.get()), false).successful(), "second feeding accepted (limit 1)");
		check(omni(backpack).canPlace(0, new ItemStack(ModItems.FEEDING_UPGRADE.get()), false).successful(), "replacing feeding with feeding refused");
		// a second omni upgrade can't be installed directly either
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
		check(!((IUpgradeItem<?>) ModItems.OMNI_UPGRADE.get()).canAddUpgradeTo(wrapper, new ItemStack(ModItems.OMNI_UPGRADE.get()), true, false).successful(),
				"second omni accepted");
		helper.succeed();
	}

	@GameTest
	public void omniMultiInstanceAndGroupLimits(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
		int limit = Math.min(64, ModItems.SMELTING_UPGRADE.get().getUpgradesPerStorage(wrapper.getStorageType()));
		// smelting is a multi instance upgrade, but the existing per storage limits still apply (cooking group is limited to 1 by default)
		int placed = 0;
		for (int i = 0; i < 64; i++) {
			if (!omni(backpack).canPlace(i, new ItemStack(ModItems.SMELTING_UPGRADE.get()), false).successful()) {
				break;
			}
			omni(backpack).setInner(i, new ItemStack(ModItems.SMELTING_UPGRADE.get()));
			placed++;
		}
		int groupLimit = ModItems.SMELTING_UPGRADE.get().getUpgradesInGroupPerStorage(wrapper.getStorageType());
		check(placed == Math.min(Math.min(64, limit), groupLimit), "placed " + placed + " smelting upgrades, limits " + limit + "/" + groupLimit);
		check(!omni(backpack).canPlace(placed, new ItemStack(ModItems.SMOKING_UPGRADE.get()), false).successful() || groupLimit > placed,
				"group limit not respected by smoking upgrade");
		helper.succeed();
	}

	@GameTest
	public void stackUpgradeGroupLimitCountsOmniAndDirectUpgrades(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
		int groupLimit = ModItems.STACK_UPGRADE_TIER_1.get().getUpgradesInGroupPerStorage(wrapper.getStorageType());
		check(groupLimit == 3, "expected stack group limit 3 by default, got " + groupLimit);
		wrapper.getUpgradeHandler().setStackInSlot(1, new ItemStack(ModItems.STACK_UPGRADE_TIER_1.get())); // direct
		place(backpack, 0, ModItems.STACK_UPGRADE_TIER_2.get());
		place(backpack, 1, ModItems.STACK_UPGRADE_TIER_3.get());
		check(!omni(backpack).canPlace(2, new ItemStack(ModItems.STACK_UPGRADE_TIER_4.get()), false).successful(), "4th stack upgrade accepted in omni");
		check(!((IUpgradeItem<?>) ModItems.STACK_UPGRADE_TIER_4.get()).canAddUpgradeTo(wrapper, new ItemStack(ModItems.STACK_UPGRADE_TIER_4.get()), true, false)
				.successful(), "4th stack upgrade accepted directly although 2 are in omni");
		helper.succeed();
	}

	@GameTest
	public void hostedUpgradesAreFlattenedIntoWrappers(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 0, ModItems.PICKUP_UPGRADE.get());
		place(backpack, 5, ModItems.FEEDING_UPGRADE.get());
		var handler = BackpackWrapper.fromStack(backpack).getUpgradeHandler();
		check(handler.getWrappersThatImplement(PickupUpgradeWrapper.class).size() == 1, "pickup wrapper not exposed");
		check(handler.getWrappersThatImplement(FeedingUpgradeWrapper.class).size() == 1, "feeding wrapper not exposed");
		check(handler.getSlotWrappers().containsKey(INestedUpgradeWrappers.nestedKey(0, 0)), "composite key missing: " + handler.getSlotWrappers().keySet());
		check(handler.getSlotWrappers().containsKey(INestedUpgradeWrappers.nestedKey(0, 5)), "composite key missing: " + handler.getSlotWrappers().keySet());
		check(!handler.getTypeWrappers(net.p3pp3rf1y.sophisticatedcore.upgrades.pickup.PickupUpgradeItem.TYPE).isEmpty(), "type wrapper missing");
		// removal makes it disappear again
		omni(backpack).setInner(0, ItemStack.EMPTY);
		check(handler.getWrappersThatImplement(PickupUpgradeWrapper.class).isEmpty(), "pickup wrapper still exposed after removal");
		helper.succeed();
	}

	@GameTest
	public void pickupUpgradeInOmniAbsorbsItemEntity(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 3, ModItems.PICKUP_UPGRADE.get());
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity entity = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.COBBLESTONE, 10));
		entity.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(entity);
		check(CommonEventHandler.onItemPickup(player, entity), "pickup in omni was not handled");
		check(entity.getItem().isEmpty(), "entity still holds items");
		check(count(backpack, Items.COBBLESTONE) == 10, "backpack has " + count(backpack, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void pickupFilterInsideOmniIsRespectedAndPersisted(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 3, ModItems.PICKUP_UPGRADE.get());
		var logic = upgrade(backpack, PickupUpgradeWrapper.class).getFilterLogic();
		logic.setAllowList(true);
		logic.getFilterHandler().setStackInSlot(0, new ItemStack(Items.COBBLESTONE));
		// the filter lives in the omni upgrade's own stack components
		ItemStack omniStack = BackpackWrapper.fromStack(backpack).getUpgradeHandler().getStackInSlot(0);
		ItemStack innerStack = omni(backpack).getInner(3);
		check(!innerStack.isEmpty() && omniStack.has(net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents.OMNI_CONTENTS.get()), "omni stack has no contents component");
		ServerPlayer player = playerWith(helper, backpack);
		ItemEntity dirt = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.DIRT, 4));
		dirt.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(dirt);
		check(!CommonEventHandler.onItemPickup(player, dirt), "filtered item taken");
		ItemEntity cobble = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.COBBLESTONE, 4));
		cobble.setNoPickUpDelay();
		helper.getLevel().addFreshEntity(cobble);
		check(CommonEventHandler.onItemPickup(player, cobble), "allowed item not taken");
		helper.succeed();
	}

	@GameTest
	public void feedingUpgradeInOmniFeedsPlayer(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 1, ModItems.FEEDING_UPGRADE.get());
		try (Transaction tx = Transaction.openOuter()) {
			storage(backpack).insert(ItemVariant.of(Items.BREAD), 5, tx);
			tx.commit();
		}
		ServerPlayer player = playerWith(helper, backpack);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		player.getFoodData().setFoodLevel(5);
		upgrade(backpack, FeedingUpgradeWrapper.class).tick(player, helper.getLevel(), player.blockPosition());
		check(player.getFoodData().getFoodLevel() > 5, "food level unchanged");
		check(count(backpack, Items.BREAD) < 5, "no bread consumed");
		helper.succeed();
	}

	@GameTest
	public void voidUpgradeInOmniVoidsInsertsAndIsRollbackSafe(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 2, ModItems.ADVANCED_VOID_UPGRADE.get());
		var voidWrapper = upgrade(backpack, VoidUpgradeWrapper.class);
		voidWrapper.getFilterLogic().setAllowList(true);
		voidWrapper.getFilterLogic().getFilterHandler().setStackInSlot(0, new ItemStack(Items.COBBLESTONE));
		try (Transaction tx = Transaction.openOuter()) {
			storage(backpack).insert(ItemVariant.of(Items.COBBLESTONE), 32, tx);
			// aborted: nothing may remain
		}
		check(count(backpack, Items.COBBLESTONE) == 0, "aborted insert left items");
		try (Transaction tx = Transaction.openOuter()) {
			storage(backpack).insert(ItemVariant.of(Items.COBBLESTONE), 32, tx);
			storage(backpack).insert(ItemVariant.of(Items.DIRT), 32, tx);
			tx.commit();
		}
		check(count(backpack, Items.COBBLESTONE) == 0, "voided cobblestone ended up in the backpack");
		check(count(backpack, Items.DIRT) == 32, "dirt missing");
		helper.succeed();
	}

	@GameTest
	public void hostedUpgradesSurviveItemStackRoundTrip(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 0, ModItems.PICKUP_UPGRADE.get());
		place(backpack, 7, ModItems.MAGNET_UPGRADE.get());
		upgrade(backpack, PickupUpgradeWrapper.class).getFilterLogic().getFilterHandler().setStackInSlot(0, new ItemStack(Items.GOLD_INGOT));

		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		Tag encoded = ItemStack.CODEC.encodeStart(ops, backpack).getOrThrow();
		DataResult<ItemStack> decoded = ItemStack.CODEC.parse(ops, encoded);
		ItemStack copy = decoded.getOrThrow();

		var handler = BackpackWrapper.fromStack(copy).getUpgradeHandler();
		check(handler.getWrappersThatImplement(PickupUpgradeWrapper.class).size() == 1, "pickup lost in round trip");
		check(handler.getWrappersThatImplement(net.p3pp3rf1y.sophisticatedcore.upgrades.magnet.MagnetUpgradeWrapper.class).size() == 1, "magnet lost in round trip");
		OmniUpgradeWrapper copyOmni = handler.getTypeWrappers(OmniUpgradeItem.TYPE).getFirst();
		check(copyOmni.getInner(0).is(ModItems.PICKUP_UPGRADE.get()) && copyOmni.getInner(7).is(ModItems.MAGNET_UPGRADE.get()), "slots shifted in round trip");
		check(handler.getWrappersThatImplement(PickupUpgradeWrapper.class).getFirst().getFilterLogic().getFilterHandler().getStackInSlot(0).is(Items.GOLD_INGOT),
				"hosted upgrade state (filter) lost in round trip");
		helper.succeed();
	}

	@GameTest
	public void hostedUpgradeWrappersAreExposedAsUpgradeWrappers(GameTestHelper helper) {
		ItemStack backpack = omniBackpack();
		place(backpack, 0, ModItems.PICKUP_UPGRADE.get());
		for (IUpgradeWrapper wrapper : BackpackWrapper.fromStack(backpack).getUpgradeHandler().getSlotWrappers().values()) {
			check(wrapper.getUpgradeStack().getItem() instanceof IUpgradeItem<?>, "non upgrade wrapper");
		}
		helper.succeed();
	}
}
