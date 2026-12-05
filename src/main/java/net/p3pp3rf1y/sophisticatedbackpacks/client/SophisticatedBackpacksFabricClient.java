package net.p3pp3rf1y.sophisticatedbackpacks.client;

import net.fabricmc.api.ClientModInitializer;
import net.p3pp3rf1y.sophisticatedbackpacks.client.network.ClientPayloadReceivers;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItemsClient;

public class SophisticatedBackpacksFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPayloadReceivers.registerClientReceivers();
		ModItemsClient.register();
		KeybindHandler.register();
		// TODO(port): ClientEventHandler.registerHandlers (still NeoForge IEventBus based, owned by the client agent).
		// TODO(port): client tooltip component factories (ClientBackpackContentsTooltip, ClientLinkedStorageTooltip, ClientMobCatcherHealthTooltip), block/item tint sources,
		// entity/block entity renderers and the client reload listeners (BackpackTintSources, ModBlockColors, ClientEventHandler.registerReloadListener) once ported.
	}
}
