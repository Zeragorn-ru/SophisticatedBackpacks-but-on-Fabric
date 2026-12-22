package net.p3pp3rf1y.sophisticatedbackpacks.backpack;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.p3pp3rf1y.sophisticatedcore.util.ItemBase;

import java.util.function.Consumer;

/**
 * Adds a fixed number of inventory slots to a backpack when applied at a smithing table.
 */
public class CapacityUpgradeItem extends ItemBase {
	private final int additionalSlots;

	public CapacityUpgradeItem(int additionalSlots, Item.Properties properties) {
		super(properties);
		this.additionalSlots = additionalSlots;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltipAdder,
			TooltipFlag tooltipFlag) {
		super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, tooltipFlag);
		tooltipAdder.accept(Component.translatable("item.sophisticatedbackpacks.capacity_upgrade.tooltip.slots", additionalSlots));
		tooltipAdder.accept(Component.translatable("item.sophisticatedbackpacks.capacity_upgrade.tooltip.apply"));
		tooltipAdder.accept(Component.translatable("item.sophisticatedbackpacks.capacity_upgrade.tooltip.preserve"));
		tooltipAdder.accept(Component.translatable("item.sophisticatedbackpacks.capacity_upgrade.tooltip.limit"));
	}

	public int getAdditionalSlots() {
		return additionalSlots;
	}
}
