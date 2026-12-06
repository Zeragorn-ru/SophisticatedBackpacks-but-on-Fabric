package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores NeoForge's IBlockExtension#canEntityDestroy for backpack blocks with the everlasting upgrade: wither and
 * ender dragon cannot break them. Vanilla routes their block breaking through Level#destroyBlock with themselves as the entity.
 */
@Mixin(Level.class)
public abstract class LevelDestroyBlockMixin {
	@Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
	private void sophisticatedbackpacks$everlastingBackpackSurvivesWitherAndDragon(BlockPos pos, boolean drop, Entity entity, int recursionLeft,
			CallbackInfoReturnable<Boolean> cir) {
		if ((entity instanceof WitherBoss || entity instanceof EnderDragon) && BackpackBlock.hasEverlastingUpgrade((Level) (Object) this, pos)) {
			cir.setReturnValue(false);
		}
	}
}
