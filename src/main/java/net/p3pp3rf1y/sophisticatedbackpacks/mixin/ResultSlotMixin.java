package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
	@Shadow
	@Final
	private Player player;

	@Shadow
	@Final
	private net.minecraft.world.inventory.CraftingContainer craftSlots;

	@Inject(method = "checkTakeAchievements", at = @At("HEAD"))
	private void sophisticatedbackpacks$onCrafted(ItemStack stack, CallbackInfo ci) {
		CommonEventHandler.onBackpackCrafted(player, stack, craftSlots);
	}
}
