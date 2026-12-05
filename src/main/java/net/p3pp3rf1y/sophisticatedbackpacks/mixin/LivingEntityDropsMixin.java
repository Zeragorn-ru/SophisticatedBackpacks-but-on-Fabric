package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDropsMixin {
	// Items added by the handler (the spawned backpack) are spawned here; NeoForge's LivingDropsEvent collected all drops, only additions matter for backpacks
	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
	private void sophisticatedbackpacks$onDropAllDeathLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
		List<ItemEntity> drops = new ArrayList<>();
		CommonEventHandler.onLivingDrops((LivingEntity) (Object) this, source, drops);
		drops.forEach(level::addFreshEntity);
	}
}
