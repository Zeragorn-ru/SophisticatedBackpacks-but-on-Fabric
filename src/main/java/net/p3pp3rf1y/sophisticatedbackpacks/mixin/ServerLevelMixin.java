package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.everlasting.EverlastingBackpackItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores NeoForge's IItemExtension#createEntity for backpacks: an item entity of a backpack with the everlasting
 * upgrade is swapped for an EverlastingBackpackItemEntity before it is added to the level.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
	private void sophisticatedbackpacks$spawnEverlastingBackpackItem(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof ItemEntity itemEntity && !(entity instanceof EverlastingBackpackItemEntity)) {
			EverlastingBackpackItemEntity everlasting = EverlastingBackpackItemEntity.replacementFor(itemEntity);
			if (everlasting != null) {
				cir.setReturnValue(((ServerLevel) (Object) this).addFreshEntity(everlasting));
			}
		}
	}
}
