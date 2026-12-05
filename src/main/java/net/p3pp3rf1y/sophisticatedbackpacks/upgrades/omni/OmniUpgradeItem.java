package net.p3pp3rf1y.sophisticatedbackpacks.upgrades.omni;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackTranslationHelper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * All-in-one upgrade container. Takes one upgrade slot and hosts any number of other upgrades (one of each type, 64 of each multi instance type) that work
 * as if they were installed directly in the storage.
 */
public class OmniUpgradeItem extends UpgradeItemBase<OmniUpgradeWrapper> {
	public static final UpgradeType<OmniUpgradeWrapper> TYPE = new UpgradeType<>(OmniUpgradeWrapper::new);
	public static final int MULTI_INSTANCE_LIMIT = 64;
	/** vanilla item container contents limit, which is what the omni slots are persisted with */
	public static final int MAX_PLACES = 256;
	private static final List<String> DEFAULT_MULTI_INSTANCE = List.of("sophisticatedbackpacks:smelting_upgrade", "sophisticatedbackpacks:smoking_upgrade",
			"sophisticatedbackpacks:blasting_upgrade");
	public static final List<UpgradeConflictDefinition> UPGRADE_CONFLICT_DEFINITIONS = List.of(
			new UpgradeConflictDefinition(OmniUpgradeItem.class::isInstance, 0, BackpackTranslationHelper.INSTANCE.translError("add.omni_exists")));

	private static List<String> cachedMultiInstanceIds = null;
	private static int cachedPlaces = -1;
	private static Set<Item> cachedMultiInstanceItems = Set.of();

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

	private static List<String> configuredMultiInstanceIds() {
		try {
			return List.copyOf(Config.SERVER.omniMultiInstanceUpgrades.get());
		} catch (IllegalStateException e) {
			return DEFAULT_MULTI_INSTANCE;
		}
	}

	private static synchronized void ensureCache() {
		List<String> ids = configuredMultiInstanceIds();
		if (ids.equals(cachedMultiInstanceIds) && cachedPlaces >= 0) {
			return;
		}
		Set<Item> multi = new HashSet<>();
		int places = 0;
		for (Item item : BuiltInRegistries.ITEM) {
			if (!(item instanceof IUpgradeItem<?>) || item instanceof OmniUpgradeItem) {
				continue;
			}
			if (ids.contains(BuiltInRegistries.ITEM.getKey(item).toString())) {
				multi.add(item);
				places += MULTI_INSTANCE_LIMIT;
			} else {
				places++;
			}
		}
		cachedMultiInstanceIds = ids;
		cachedMultiInstanceItems = multi;
		cachedPlaces = Math.min(places, MAX_PLACES);
	}

	/** Number of slots in the omni upgrade: sum of per type limits of all upgrade items except the omni upgrade itself. */
	public static int getPlaces() {
		ensureCache();
		return cachedPlaces;
	}

	public static boolean isMultiInstance(Item item) {
		ensureCache();
		return cachedMultiInstanceItems.contains(item);
	}

	public static int getTypeLimit(Item item) {
		return isMultiInstance(item) ? MULTI_INSTANCE_LIMIT : 1;
	}
}
