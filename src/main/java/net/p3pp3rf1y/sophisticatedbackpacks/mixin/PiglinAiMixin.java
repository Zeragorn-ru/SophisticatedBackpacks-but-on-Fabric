package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores NeoForge's IItemExtension#makesPiglinsNeutral for the gold backpack: a player carrying one (worn or in
 * their inventory, as the backpack lookup enumerates them) is treated like a player in gold armor.
 */
@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
	@Inject(method = "isWearingSafeArmor", at = @At("HEAD"), cancellable = true)
	private static void sophisticatedbackpacks$goldBackpackIsSafeArmor(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof Player player && carriesGoldBackpack(player)) {
			cir.setReturnValue(true);
		}
	}

	private static boolean carriesGoldBackpack(Player player) {
		return PlayerInventoryProvider.get()
				.findBackpack(player, (backpack, inventoryHandlerName, identifier, slot) -> backpack.is(ModItems.GOLD_BACKPACK.get()))
				.isPresent();
	}
}
