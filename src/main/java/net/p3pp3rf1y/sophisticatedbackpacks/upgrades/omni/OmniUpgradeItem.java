package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All-in-one upgrade container. Takes one upgrade slot and hosts any number of other upgrades (one of each type, 64 of each multi instance type) that work
 * as if they were installed directly in the storage.
 */
public class OmniUpgradeItem extends UpgradeItemBase<OmniUpgradeWrapper> {
	public static final UpgradeType<OmniUpgradeWrapper> TYPE = new UpgradeType<>(OmniUpgradeWrapper::new);
	private static final List<String> DEFAULT_STACKABLE = List.of("sophisticatedbackpacks:smelting_upgrade=64", "sophisticatedbackpacks:smoking_upgrade=64",
			"sophisticatedbackpacks:blasting_upgrade=64", "sophisticatedbackpacks:tank_upgrade=256", "sophisticatedbackpacks:battery_upgrade=64",
			"sophisticatedbackpacks:pump_upgrade=64", "sophisticatedbackpacks:advanced_pump_upgrade=64");
	public static final List<UpgradeConflictDefinition> UPGRADE_CONFLICT_DEFINITIONS = List.of(
			new UpgradeConflictDefinition(OmniUpgradeItem.class::isInstance, 0, BackpackTranslationHelper.INSTANCE.translError("add.omni_exists")));

	private static List<String> cachedConfig = null;
	private static List<Item> cachedHostedItems = List.of();
	private static Map<Item, Integer> cachedLimits = Map.of();

	public OmniUpgradeItem(Properties properties) {
		super(Config.SERVER.maxUpgradesPerStorage, properties);
	}

	@Override
	public UpgradeType<OmniUpgradeWrapper> getType() {
		return TYPE;
	}

	@Override
	public List<UpgradeConflictDefinition> getUpgradeConflicts() {
		return UPGRADE_CONFLICT_DEFINITIONS;
	}

	private static List<String> configuredStackable() {
		try {
			return List.copyOf(Config.SERVER.omniStackableUpgrades.get());
		} catch (IllegalStateException e) {
			return DEFAULT_STACKABLE;
		}
	}

	private static synchronized void ensureCache() {
		List<String> config = configuredStackable();
		if (config.equals(cachedConfig) && !cachedHostedItems.isEmpty()) {
			return;
		}
		Map<String, Integer> limitsById = new HashMap<>();
		for (String entry : config) {
			int eq = entry.lastIndexOf('=');
			if (eq > 0) {
				try {
					limitsById.put(entry.substring(0, eq), Math.max(1, Integer.parseInt(entry.substring(eq + 1))));
				} catch (NumberFormatException e) {
					// ignored, invalid entries are unstackable
				}
			}
		}
		List<Item> items = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item instanceof IUpgradeItem<?> && !(item instanceof OmniUpgradeItem)) {
				items.add(item);
			}
		}
		items.sort(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
		Map<Item, Integer> limits = new HashMap<>();
		for (Item item : items) {
			limits.put(item, limitsById.getOrDefault(BuiltInRegistries.ITEM.getKey(item).toString(), 1));
		}
		cachedConfig = config;
		cachedHostedItems = List.copyOf(items);
		cachedLimits = limits;
	}

	/** Upgrade types that have a slot in the omni upgrade, one slot per type, ordered by registry name. */
	public static List<Item> getHostedItems() {
		ensureCache();
		return cachedHostedItems;
	}

	/** Number of slots in the omni upgrade (one per upgrade type except the omni upgrade itself). */
	public static int getPlaces() {
		return getHostedItems().size();
	}

	public static int getPlaceIndex(Item item) {
		return getHostedItems().indexOf(item);
	}

	public static int getSlotLimit(Item item) {
		ensureCache();
		return cachedLimits.getOrDefault(item, 1);
	}

	public static boolean isStackable(Item item) {
		return getSlotLimit(item) > 1;
	}
}
