package net.p3pp3rf1y.sophisticatedbackpacks.backpack;

import net.minecraft.world.item.Item;
import net.p3pp3rf1y.sophisticatedcore.util.ItemBase;

/**
 * Adds a fixed number of inventory slots to a backpack when combined with it in a crafting grid, see CapacityUpgradeRecipe.
 */
public class CapacityUpgradeItem extends ItemBase {
	private final int additionalSlots;

	public CapacityUpgradeItem(int additionalSlots, Item.Properties properties) {
		super(properties);
		this.additionalSlots = additionalSlots;
	}

	public int getAdditionalSlots() {
		return additionalSlots;
	}
}
