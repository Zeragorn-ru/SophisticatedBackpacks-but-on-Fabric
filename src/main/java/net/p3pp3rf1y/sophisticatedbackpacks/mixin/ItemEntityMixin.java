package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void sophisticatedbackpacks$onPlayerTouch(Player player, CallbackInfo ci) {
		if (!player.level().isClientSide() && CommonEventHandler.onItemPickup(player, (ItemEntity) (Object) this)) {
			ci.cancel();
		}
	}
}
