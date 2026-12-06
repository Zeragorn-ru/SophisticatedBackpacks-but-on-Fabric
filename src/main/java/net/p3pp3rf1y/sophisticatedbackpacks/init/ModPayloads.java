package net.p3pp3rf1y.sophisticatedbackpacks.init;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.*;

public class ModPayloads {
	private ModPayloads() {
	}

	/**
	 * Registers every payload type on both sides and the server-side receivers. Call from the common ModInitializer.
	 * Client receivers live in client.network.ClientPayloadReceivers.
	 */
	public static void registerPayloads() {
		serverbound(BackpackOpenPayload.TYPE, BackpackOpenPayload.STREAM_CODEC, BackpackOpenPayload::handlePayload);
		serverbound(UpgradeTogglePayload.TYPE, UpgradeTogglePayload.STREAM_CODEC, UpgradeTogglePayload::handlePayload);
		serverbound(RequestBackpackInventoryContentsPayload.TYPE, RequestBackpackInventoryContentsPayload.STREAM_CODEC,
				RequestBackpackInventoryContentsPayload::handlePayload);
		clientbound(BackpackContentsPayload.TYPE, BackpackContentsPayload.STREAM_CODEC);
		clientbound(BackpackAdditionalContentsPayload.TYPE, BackpackAdditionalContentsPayload.STREAM_CODEC);
		clientbound(BackpackSettingsPayload.TYPE, BackpackSettingsPayload.STREAM_CODEC);
		serverbound(InventoryInteractionPayload.TYPE, InventoryInteractionPayload.STREAM_CODEC, InventoryInteractionPayload::handlePayload);
		serverbound(BlockToolSwapPayload.TYPE, BlockToolSwapPayload.STREAM_CODEC, BlockToolSwapPayload::handlePayload);
		serverbound(EntityToolSwapPayload.TYPE, EntityToolSwapPayload.STREAM_CODEC, EntityToolSwapPayload::handlePayload);
		serverbound(BackpackClosePayload.TYPE, BackpackClosePayload.STREAM_CODEC, BackpackClosePayload::handlePayload);
		clientbound(SyncClientInfoPayload.TYPE, SyncClientInfoPayload.STREAM_CODEC);
		serverbound(AnotherPlayerBackpackOpenPayload.TYPE, AnotherPlayerBackpackOpenPayload.STREAM_CODEC, AnotherPlayerBackpackOpenPayload::handlePayload);
		serverbound(BlockPickPayload.TYPE, BlockPickPayload.STREAM_CODEC, BlockPickPayload::handlePayload);
		serverbound(RequestPlayerSettingsPayload.TYPE, RequestPlayerSettingsPayload.STREAM_CODEC, RequestPlayerSettingsPayload::handlePayload);
		clientbound(MobCatcherCaptureEffectPayload.TYPE, MobCatcherCaptureEffectPayload.STREAM_CODEC);
		serverbound(MobCatcherReleasePayload.TYPE, MobCatcherReleasePayload.STREAM_CODEC, MobCatcherReleasePayload::handlePayload);
	}

	private static <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
			ServerPlayNetworking.PlayPayloadHandler<T> handler) {
		PayloadTypeRegistry.serverboundPlay().register(type, codec);
		ServerPlayNetworking.registerGlobalReceiver(type, handler);
	}

	private static <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		PayloadTypeRegistry.clientboundPlay().register(type, codec);
	}
}
