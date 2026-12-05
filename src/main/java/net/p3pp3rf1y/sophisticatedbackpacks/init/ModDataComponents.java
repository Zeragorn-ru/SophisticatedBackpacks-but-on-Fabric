package net.p3pp3rf1y.sophisticatedbackpacks.init;

import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.inception.InventoryOrder;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.toolswapper.ToolSwapMode;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class ModDataComponents {
	public static final ModRegistration.Entry<DataComponentType<Identifier>> LOOT_TABLE = register("loot_table",
			() -> new DataComponentType.Builder<Identifier>().persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<Float>> LOOT_FACTOR = register("loot_factor",
			() -> new DataComponentType.Builder<Float>().persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());

	public static final ModRegistration.Entry<DataComponentType<Integer>> COLUMNS_TAKEN = register("columns_taken",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final ModRegistration.Entry<DataComponentType<Integer>> TIER_UPGRADE_SOURCE_COLUMNS = register("tier_upgrade_source_columns",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
	public static final ModRegistration.Entry<DataComponentType<Integer>> TIER_UPGRADE_SOURCE_INVENTORY_SLOTS = register(
			"tier_upgrade_source_inventory_slots",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
	public static final ModRegistration.Entry<DataComponentType<Integer>> TIER_UPGRADE_SOURCE_UPGRADE_SLOTS = register(
			"tier_upgrade_source_upgrade_slots",
			() -> new DataComponentType.Builder<Integer>().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

	public static final ModRegistration.Entry<DataComponentType<UUID>> TIER_UPGRADE_OPERATION_ID = register("tier_upgrade_operation_id",
			() -> new DataComponentType.Builder<UUID>().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<Boolean>> LINKED_MOB_CATCHER = register("linked_mob_catcher",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final ModRegistration.Entry<DataComponentType<String>> ITEM_NAME = register("item_name",
			() -> new DataComponentType.Builder<String>().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	public static final ModRegistration.Entry<DataComponentType<Boolean>> FILTER_BY_INVENTORY = register("filter_by_inventory",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final ModRegistration.Entry<DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> OMNI_CONTENTS = register("omni_contents",
			() -> new DataComponentType.Builder<net.minecraft.world.item.component.ItemContainerContents>()
					.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
					.networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<java.util.List<Integer>>> OMNI_COUNTS = register("omni_counts",
			() -> new DataComponentType.Builder<java.util.List<Integer>>().persistent(Codec.INT.listOf())
					.networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())).build());

	public static final ModRegistration.Entry<DataComponentType<InventoryOrder>> INVENTORY_ORDER = register("inventory_order",
			() -> new DataComponentType.Builder<InventoryOrder>().persistent(InventoryOrder.CODEC).networkSynchronized(InventoryOrder.STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<Map<Integer, RefillUpgradeWrapper.TargetSlot>>> TARGET_SLOTS = register("target_slots",
			() -> new DataComponentType.Builder<Map<Integer, RefillUpgradeWrapper.TargetSlot>>().persistent(RefillUpgradeWrapper.TARGET_SLOTS_CODEC)
					.networkSynchronized(RefillUpgradeWrapper.TARGET_SLOTS_STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<Boolean>> SHOULD_SWAP_WEAPON = register("should_swap_weapon",
			() -> new DataComponentType.Builder<Boolean>().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final ModRegistration.Entry<DataComponentType<ToolSwapMode>> TOOL_SWAP_MODE = register("tool_swap_mode",
			() -> new DataComponentType.Builder<ToolSwapMode>().persistent(ToolSwapMode.CODEC).networkSynchronized(ToolSwapMode.STREAM_CODEC).build());

	public static final ModRegistration.Entry<DataComponentType<Identifier>> TEMPLATE_NAME = register("template_location",
			() -> new DataComponentType.Builder<Identifier>().persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC).build());

	private static <T> ModRegistration.Entry<DataComponentType<T>> register(String name, Supplier<DataComponentType<T>> factory) {
		return ModRegistration.register(BuiltInRegistries.DATA_COMPONENT_TYPE, name, factory);
	}

	/**
	 * Components are registered eagerly in static init; this forces class initialization from the mod entrypoint.
	 */
	public static void register() {
		// no-op, see class javadoc
	}
}
