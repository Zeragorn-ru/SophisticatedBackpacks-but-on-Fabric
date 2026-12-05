package net.p3pp3rf1y.sophisticatedbackpacks.compat.trinkets;

import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

import java.util.Set;
import java.util.function.Function;

/**
 * Trinkets (Trinkets Updated, provides "trinkets") accessory support. Must only be loaded when Trinkets is present.
 * Backpacks are allowed in the chest/back slot via the item tag data/trinkets/tags/item/chest/back.json.
 */
public class TrinketsCompat {
	public static final String TRINKETS = "trinkets";
	private static final Set<String> IDENTIFIERS = Set.of("chest/back");

	private TrinketsCompat() {
	}

	public static void setup() {
		PlayerInventoryProvider.get().addPlayerInventoryHandler(TRINKETS, player -> IDENTIFIERS,
				(player, identifier) -> fromInventory(player, identifier, TrinketInventory::getContainerSize, 0),
				(player, identifier, slot) -> fromInventory(player, identifier, inv -> inv.getItem(slot), ItemStack.EMPTY),
				false, true, false, true,
				(player, identifier, slot) -> fromInventory(player, identifier, inv -> slot < inv.getContainerSize() && inv.isVisible(slot), false));
	}

	private static <T> T fromInventory(LivingEntity entity, String identifier, Function<TrinketInventory, T> getter, T defaultValue) {
		TrinketAttachment attachment = TrinketsApi.getAttachment(entity);
		TrinketInventory inventory = attachment.getInventory(identifier);
		return inventory == null ? defaultValue : getter.apply(inventory);
	}
}
