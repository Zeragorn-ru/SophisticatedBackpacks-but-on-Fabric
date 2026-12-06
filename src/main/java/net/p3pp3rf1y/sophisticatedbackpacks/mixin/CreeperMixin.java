package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class CreeperMixin {
	@Inject(method = "explodeCreeper", at = @At("HEAD"))
	private void sophisticatedbackpacks$onExplode(CallbackInfo ci) {
		CommonEventHandler.onEntityMobGriefing((Entity) (Object) this);
	}
}
