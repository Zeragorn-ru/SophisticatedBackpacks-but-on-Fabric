package net.p3pp3rf1y.sophisticatedbackpacks.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Shadow
	private ClientLevel level;

	@Inject(method = "handleBlockEntityData", at = @At("TAIL"))
	private void sophisticatedbackpacks$onBlockEntityData(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
		if (level == null) {
			return;
		}
		level.getBlockEntity(packet.getPos(), packet.getType()).ifPresent(be -> {
			if (be instanceof BackpackBlockEntity backpackBlockEntity) {
				try (ProblemReporter.ScopedCollector collector = new ProblemReporter.ScopedCollector(backpackBlockEntity.problemPath(), org.slf4j.LoggerFactory.getLogger("sophisticatedbackpacks"))) {
					backpackBlockEntity.onDataPacket(((ClientPacketListener) (Object) this).getConnection(), TagValueInput.create(collector, level.registryAccess(), packet.getTag()));
				}
			}
		});
	}
}
