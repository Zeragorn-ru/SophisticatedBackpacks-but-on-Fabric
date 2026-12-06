package net.p3pp3rf1y.sophisticatedbackpacks.client;

import net.fabricmc.api.ClientModInitializer;
import net.p3pp3rf1y.sophisticatedbackpacks.client.network.ClientPayloadReceivers;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItemsClient;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.refill.RefillUpgradeTab;

public class SophisticatedBackpacksFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientPayloadReceivers.registerClientReceivers();
		ModItemsClient.register();
		// ClientEventHandler.register also registers KeybindHandler, renderers, models, tint sources, block colors, tooltips and reload listeners
		ClientEventHandler.register();
		RefillUpgradeTab.register();
	}
}
