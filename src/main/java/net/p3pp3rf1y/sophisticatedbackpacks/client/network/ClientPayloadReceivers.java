package net.p3pp3rf1y.sophisticatedbackpacks.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackAdditionalContentsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackContentsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackSettingsPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.MobCatcherCaptureEffectPayload;
import net.p3pp3rf1y.sophisticatedbackpacks.network.SyncClientInfoPayload;

public final class ClientPayloadReceivers {
	private ClientPayloadReceivers() {
	}

	public static void registerClientReceivers() {
		receive(BackpackContentsPayload.TYPE, ClientPayloadHandlers::onBackpackContents);
		receive(BackpackAdditionalContentsPayload.TYPE, ClientPayloadHandlers::onBackpackAdditionalContents);
		receive(BackpackSettingsPayload.TYPE, ClientPayloadHandlers::onBackpackSettings);
		receive(SyncClientInfoPayload.TYPE, ClientPayloadHandlers::onSyncClientInfo);
		receive(MobCatcherCaptureEffectPayload.TYPE, ClientPayloadHandlers::onMobCatcherCaptureEffect);
	}

	private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, ClientPlayNetworking.PlayPayloadHandler<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type, handler);
	}
}
