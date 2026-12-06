package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Restores NeoForge's IBlockExtension#getExplosionResistance for backpack blocks with the everlasting upgrade.
 */
@Mixin(ExplosionDamageCalculator.class)
public abstract class ExplosionDamageCalculatorMixin {
	@Inject(method = "getBlockExplosionResistance", at = @At("HEAD"), cancellable = true)
	private void sophisticatedbackpacks$everlastingBackpackResistsExplosions(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state,
			FluidState fluid, CallbackInfoReturnable<Optional<Float>> cir) {
		if (BackpackBlock.hasEverlastingUpgrade(level, pos)) {
			cir.setReturnValue(Optional.of((float) BackpackBlock.BEDROCK_RESISTANCE));
		}
	}
}
