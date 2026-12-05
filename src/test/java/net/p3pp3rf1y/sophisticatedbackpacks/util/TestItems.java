package net.p3pp3rf1y.sophisticatedbackpacks.util;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;

/**
 * Binds test-only component overrides onto item prototypes. Binding replaces the prototype's components, so the
 * item's own defaults (e.g. the backpack render data) are merged in first.
 */
public final class TestItems {
	private TestItems() {}

	public static void setMaxStackSize(Item item, int maxStackSize) {
		bindMerged(item, DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, maxStackSize).build());
	}

	public static void bindMerged(Item item, DataComponentMap overrides) {
		item.builtInRegistryHolder().bindComponents(DataComponentMap.builder().addAll(existingComponents(item)).addAll(overrides).build());
	}

	private static DataComponentMap existingComponents(Item item) {
		try {
			return item.components();
		} catch (NullPointerException notBoundYet) {
			// Vanilla items have no bound prototype components in the test environment ("Components not bound yet")
			return DataComponentMap.EMPTY;
		}
	}
}
