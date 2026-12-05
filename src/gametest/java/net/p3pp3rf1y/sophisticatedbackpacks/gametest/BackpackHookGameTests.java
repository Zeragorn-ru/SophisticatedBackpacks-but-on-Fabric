package net.p3pp3rf1y.sophisticatedbackpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.everlasting.EverlastingBackpackItemEntity;

import java.util.List;

/**
 * Checks of the mixin hooks that restore NeoForge behaviour: piglin neutrality by gold backpack, everlasting dropped
 * backpacks, everlasting placed backpacks vs explosions, wither and ender dragon. Run with: ./gradlew runGameTest
 */
public class BackpackHookGameTests {
	private static void check(boolean cond, String msg) {
		if (!cond) {
			throw new AssertionError(msg);
		}
	}

	@SuppressWarnings("unchecked")
	private static EntityType<WitherBoss> witherType() {
		return (EntityType<WitherBoss>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", "wither"));
	}

	@SuppressWarnings("unchecked")
	private static EntityType<EnderDragon> enderDragonType() {
		return (EntityType<EnderDragon>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath("minecraft", "ender_dragon"));
	}

	private static ItemStack backpackWithEverlasting(ItemStack backpack) {
		IBackpackWrapper wrapper = BackpackWrapper.fromStack(backpack);
		wrapper.getInventoryHandler();
		wrapper.getUpgradeHandler().setStackInSlot(0, new ItemStack(ModItems.EVERLASTING_UPGRADE.get()));
		return backpack;
	}

	@GameTest
	public void goldBackpackMakesPiglinsNeutral(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().add(new ItemStack(ModItems.GOLD_BACKPACK.get()));
		check(PiglinAi.isWearingSafeArmor(player), "piglins are not neutral to a player carrying a gold backpack");
		helper.succeed();
	}

	@GameTest
	public void otherBackpacksDoNotMakePiglinsNeutral(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().add(new ItemStack(ModItems.IRON_BACKPACK.get()));
		check(!PiglinAi.isWearingSafeArmor(player), "piglins are neutral to a player carrying only an iron backpack");
		helper.succeed();
	}

	@GameTest
	public void everlastingDroppedBackpackIsEverlastingEntity(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 spot = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		level.addFreshEntity(new ItemEntity(level, spot.x, spot.y, spot.z, backpackWithEverlasting(new ItemStack(ModItems.NETHERITE_BACKPACK.get()))));

		List<EverlastingBackpackItemEntity> entities = level.getEntitiesOfClass(EverlastingBackpackItemEntity.class, new AABB(spot, spot).inflate(2));
		check(entities.size() == 1, "expected one everlasting backpack item entity, found " + entities.size());
		helper.succeed();
	}

	@GameTest
	public void everlastingDroppedBackpackSurvivesLava(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 spot = helper.absoluteVec(new Vec3(2.5, 2, 2.5));
		level.addFreshEntity(new ItemEntity(level, spot.x, spot.y, spot.z, backpackWithEverlasting(new ItemStack(ModItems.NETHERITE_BACKPACK.get()))));
		EverlastingBackpackItemEntity entity = level.getEntitiesOfClass(EverlastingBackpackItemEntity.class, new AABB(spot, spot).inflate(2)).getFirst();

		boolean damaged = entity.hurtServer(level, level.damageSources().lava(), 10);
		check(!damaged, "everlasting backpack item entity took lava damage");
		check(entity.isAlive(), "everlasting backpack item entity died from lava");
		helper.succeed();
	}

	@GameTest
	public void everlastingPlacedBackpackResistsExplosion(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, ModBlocks.BACKPACK.get());
		BackpackBlockEntity blockEntity = helper.getBlockEntity(pos, BackpackBlockEntity.class);
		blockEntity.setBackpack(backpackWithEverlasting(new ItemStack(ModItems.NETHERITE_BACKPACK.get())));

		BlockPos absolute = helper.absolutePos(pos);
		helper.getLevel().explode(null, absolute.getX() + 0.5, absolute.getY() + 0.5, absolute.getZ() + 0.5, 8f, Level.ExplosionInteraction.BLOCK);
		check(helper.getBlockState(pos).getBlock() instanceof BackpackBlock, "everlasting backpack block was destroyed by an explosion");
		helper.succeed();
	}

	@GameTest
	public void everlastingPlacedBackpackSurvivesWither(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, ModBlocks.BACKPACK.get());
		helper.getBlockEntity(pos, BackpackBlockEntity.class).setBackpack(backpackWithEverlasting(new ItemStack(ModItems.NETHERITE_BACKPACK.get())));

		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(pos);
		WitherBoss wither = new WitherBoss(witherType(), level);
		check(!level.destroyBlock(absolute, true, wither), "wither reported destroying an everlasting backpack block");
		check(level.getBlockState(absolute).getBlock() instanceof BackpackBlock, "wither removed an everlasting backpack block");
		helper.succeed();
	}

	@GameTest
	public void everlastingPlacedBackpackSurvivesEnderDragon(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, ModBlocks.BACKPACK.get());
		helper.getBlockEntity(pos, BackpackBlockEntity.class).setBackpack(backpackWithEverlasting(new ItemStack(ModItems.NETHERITE_BACKPACK.get())));

		ServerLevel level = helper.getLevel();
		BlockPos absolute = helper.absolutePos(pos);
		EnderDragon dragon = new EnderDragon(enderDragonType(), level);
		check(!level.destroyBlock(absolute, true, dragon), "ender dragon reported destroying an everlasting backpack block");
		check(level.getBlockState(absolute).getBlock() instanceof BackpackBlock, "ender dragon removed an everlasting backpack block");
		helper.succeed();
	}
}
