package net.p3pp3rf1y.sophisticatedbackpacks.init;

import team.reborn.energy.api.EnergyStorage;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;

import java.util.Set;

public class ModBlocks {
	private ModBlocks() {
	}

	public static final ModRegistration.Entry<BackpackBlock> BACKPACK = ModRegistration.registerBlock("backpack", BackpackBlock::new);
	public static final ModRegistration.Entry<BackpackBlock> COPPER_BACKPACK = ModRegistration.registerBlock("copper_backpack", BackpackBlock::new);
	public static final ModRegistration.Entry<BackpackBlock> IRON_BACKPACK = ModRegistration.registerBlock("iron_backpack", BackpackBlock::new);
	public static final ModRegistration.Entry<BackpackBlock> GOLD_BACKPACK = ModRegistration.registerBlock("gold_backpack", BackpackBlock::new);
	public static final ModRegistration.Entry<BackpackBlock> DIAMOND_BACKPACK = ModRegistration.registerBlock("diamond_backpack", BackpackBlock::new);
	public static final ModRegistration.Entry<BackpackBlock> NETHERITE_BACKPACK = ModRegistration.registerBlock("netherite_backpack",
			properties -> new BackpackBlock(1200, properties));

	@SuppressWarnings("ConstantConditions") // no datafixer type needed
	public static final ModRegistration.Entry<BlockEntityType<BackpackBlockEntity>> BACKPACK_TILE_TYPE = ModRegistration.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, "backpack",
			() -> new BlockEntityType<>(BackpackBlockEntity::new, Set.of(BACKPACK.get(), COPPER_BACKPACK.get(), IRON_BACKPACK.get(), GOLD_BACKPACK.get(),
					DIAMOND_BACKPACK.get(), NETHERITE_BACKPACK.get())));

	/**
	 * Blocks and block entity types are registered eagerly in static init; this forces class initialization and wires block-related events.
	 */
	public static void register() {
		// BackpackBlock.playerInteract must have the UseBlockCallback signature (Player, Level, InteractionHand, BlockHitResult) -> InteractionResult
		UseBlockCallback.EVENT.register(BackpackBlock::playerInteract);
		registerStorages();
	}

	private static void registerStorages() {
		// TODO(port): Fabric Transfer API lookups, handler return types depend on BackpackBlockEntity porting (Storage<ItemVariant> / Storage<FluidVariant>).
		ItemStorage.SIDED.registerForBlockEntity(BackpackBlockEntity::getExternalItemHandler, BACKPACK_TILE_TYPE.get());
		FluidStorage.SIDED.registerForBlockEntity(BackpackBlockEntity::getExternalFluidHandler, BACKPACK_TILE_TYPE.get());
		EnergyStorage.SIDED.registerForBlockEntity(BackpackBlockEntity::getExternalEnergyHandler, BACKPACK_TILE_TYPE.get());
	}
}
