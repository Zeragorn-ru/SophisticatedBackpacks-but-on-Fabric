package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.Identifier;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

import java.util.List;

/**
 * Loot checks of the Fabric port: chest loot injection (loot/ChestLootInjection, guarded by BackpackLootEnabledCondition)
 * and the copy_backpack_data block drop. Run with: ./gradlew runGameTest
 */
public class BackpackLootGameTests {
	private static final ResourceKey<LootTable> SIMPLE_DUNGEON = ResourceKey.create(Registries.LOOT_TABLE,
			Identifier.fromNamespaceAndPath("minecraft", "chests/simple_dungeon"));
	// the inject/chests/simple_dungeon pool has a 10 out of 100 weight chance of a backpack per roll, so 500 rolls all but guarantee one
	private static final int CHEST_ROLLS = 500;

	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	private static int backpacksFromChestRolls(GameTestHelper helper, int rolls) {
		ServerLevel level = helper.getLevel();
		LootTable table = level.getServer().reloadableRegistries().getLootTable(SIMPLE_DUNGEON);
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO))
				.create(LootContextParamSets.CHEST);
		RandomSource random = level.getRandom();
		int backpacks = 0;
		for (int roll = 0; roll < rolls; roll++) {
			for (ItemStack stack : table.getRandomItems(params, random.nextLong())) {
				if (stack.getItem() instanceof BackpackItem) {
					backpacks++;
				}
			}
		}
		return backpacks;
	}

	@GameTest
	public void chestLootInjectsBackpacksWhenEnabled(GameTestHelper helper) {
		boolean previous = Config.COMMON.chestLootEnabled.get();
		try {
			Config.COMMON.chestLootEnabled.set(true);
			int backpacks = backpacksFromChestRolls(helper, CHEST_ROLLS);
			check(backpacks > 0, "no backpack from " + CHEST_ROLLS + " simple_dungeon rolls with chestLootEnabled=true");
		} finally {
			Config.COMMON.chestLootEnabled.set(previous);
		}
		helper.succeed();
	}

	@GameTest
	public void chestLootInjectsNoBackpacksWhenDisabled(GameTestHelper helper) {
		boolean previous = Config.COMMON.chestLootEnabled.get();
		try {
			Config.COMMON.chestLootEnabled.set(false);
			int backpacks = backpacksFromChestRolls(helper, CHEST_ROLLS);
			check(backpacks == 0, backpacks + " backpacks from simple_dungeon rolls with chestLootEnabled=false");
		} finally {
			Config.COMMON.chestLootEnabled.set(previous);
		}
		helper.succeed();
	}

	@GameTest
	public void brokenBackpackBlockDropsItemWithContents(GameTestHelper helper) {
		ItemStack original = new ItemStack(ModItems.BACKPACK.get());
		BackpackWrapper.fromStack(original).getInventoryHandler().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));

		BlockPos pos = new BlockPos(1, 2, 1);
		helper.setBlock(pos, ModBlocks.BACKPACK.get());
		BackpackBlockEntity blockEntity = helper.getBlockEntity(pos, BackpackBlockEntity.class);
		blockEntity.setBackpack(original);

		BlockPos absolute = helper.absolutePos(pos);
		ServerLevel level = helper.getLevel();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		level.destroyBlock(absolute, true, player);

		List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(3));
		ItemStack dropped = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.getItem() instanceof BackpackItem).findFirst()
				.orElseThrow(() -> new AssertionError("breaking the backpack block dropped no backpack item"));
		ItemStack droppedContents = BackpackWrapper.fromStack(dropped).getInventoryHandler().getStackInSlot(0);
		check(ItemStack.isSameItemSameComponents(new ItemStack(Items.COBBLESTONE, 10), droppedContents),
				"dropped backpack contents " + droppedContents + " != cobblestone x10");
		helper.succeed();
	}
}
