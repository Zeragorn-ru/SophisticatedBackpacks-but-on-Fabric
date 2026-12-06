package net.p3pp3rf1y.sophisticatedbackpacks.backpack;

import net.minecraft.core.registries.BuiltInRegistries;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;

/**
 * Upper bound on the inventory slot count a backpack can reach through capacity upgrades.
 */
public final class BackpackSlotLimit {
	static final int HARD_CAP = 10240;

	private BackpackSlotLimit() {
	}

	public static int max() {
		int configured = Config.COMMON_SPEC.isLoaded() ? Config.COMMON.maxInventorySlots.get() : 0;
		return resolve(configured, highestTierSlots(), BuiltInRegistries.ITEM.size());
	}

	/**
	 * @param configuredValue  value of the maxInventorySlots config, 0 means automatic
	 * @param highestTierSlots inventory slots of the highest backpack tier, the limit is never below this
	 * @param itemCount        number of registered items, used as the automatic limit
	 */
	public static int resolve(int configuredValue, int highestTierSlots, int itemCount) {
		int limit = Math.min(HARD_CAP, configuredValue > 0 ? configuredValue : itemCount);
		return Math.max(limit, highestTierSlots);
	}

	private static int highestTierSlots() {
		return Math.max(
				Math.max(
						Math.max(ModItems.BACKPACK.get().getNumberOfSlots(), ModItems.COPPER_BACKPACK.get().getNumberOfSlots()),
						Math.max(ModItems.IRON_BACKPACK.get().getNumberOfSlots(), ModItems.GOLD_BACKPACK.get().getNumberOfSlots())),
				Math.max(ModItems.DIAMOND_BACKPACK.get().getNumberOfSlots(), ModItems.NETHERITE_BACKPACK.get().getNumberOfSlots()));
	}
}
