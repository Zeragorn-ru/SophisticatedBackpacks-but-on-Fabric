package net.p3pp3rf1y.sophisticatedbackpacks.loot;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.p3pp3rf1y.sophisticatedbackpacks.SophisticatedBackpacks;

import java.util.Map;

/**
 * Replacement for the NeoForge global loot modifier (InjectLootModifier): adds the backpack inject loot tables to vanilla chest loot tables,
 * guarded by {@link BackpackLootEnabledCondition} (config option for chest loot).
 */
public final class ChestLootInjection {
	private static final String[] CHEST_TABLES = {"abandoned_mineshaft", "bastion_treasure", "desert_pyramid", "end_city_treasure", "nether_bridge",
			"shipwreck_treasure", "simple_dungeon", "spawn_bonus_chest", "woodland_mansion"};

	private static final Map<ResourceKey<LootTable>, ResourceKey<LootTable>> INJECTIONS = buildInjections();

	private ChestLootInjection() {
	}

	private static Map<ResourceKey<LootTable>, ResourceKey<LootTable>> buildInjections() {
		Map<ResourceKey<LootTable>, ResourceKey<LootTable>> map = new java.util.HashMap<>();
		for (String name : CHEST_TABLES) {
			ResourceKey<LootTable> target = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/" + name));
			ResourceKey<LootTable> inject = ResourceKey.create(Registries.LOOT_TABLE, SophisticatedBackpacks.getIdentifier("inject/chests/" + name));
			map.put(target, inject);
		}
		return map;
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			ResourceKey<LootTable> inject = INJECTIONS.get(key);
			if (inject != null) {
				tableBuilder.withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(BackpackLootEnabledCondition.builder())
						.add(NestedLootTable.lootTableReference(inject)));
			}
		});
	}
}
