package net.p3pp3rf1y.sophisticatedbackpacks;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackShapeReloadListener;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackStorage;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.DatapackBackpackTemplateManager;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageEndpointAccessProvider;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageEndpointAdapter;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackLinkedStorageHostWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.command.BackpackCommand;
import net.p3pp3rf1y.sophisticatedbackpacks.common.CommonEventHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModCompat;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModPayloads;
import net.p3pp3rf1y.sophisticatedbackpacks.registry.RegistryLoader;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.mobcatcher.MobCatcherContentsData;
import net.p3pp3rf1y.sophisticatedbackpacks.upgrades.mobcatcher.MobCatcherStorage;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointAccessProviders;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointAdapters;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageHostFactories;

public class SophisticatedBackpacksFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		// registries (blocks first: item/menu/entity statics reference them)
		ModDataComponents.register();
		ModBlocks.register();
		ModItems.register();
		ModCompat.register();

		// payload types
		ModPayloads.registerPayloads();

		// events and data
		ContainerContents.SettingsCategoryDataRegistry.register(MobCatcherContentsData.CODEC, MobCatcherContentsData.STREAM_CODEC,
				MobCatcherStorage.CAPTURED_MOBS_TAG);
		LinkedStorageEndpointAdapters.register(new BackpackLinkedStorageEndpointAdapter());
		LinkedStorageHostFactories.register(BackpackLinkedStorageHostWrapper.FACTORY_ID, BackpackLinkedStorageHostWrapper::create);
		LinkedStorageEndpointAccessProviders.register(new BackpackLinkedStorageEndpointAccessProvider());
		CommonEventHandler.register();
		BackpackStorage.register();
		BackpackBlockEntity.register();
		BackpackCommand.register();

		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(RegistryLoader.KEY, new RegistryLoader());
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DatapackBackpackTemplateManager.Loader.KEY, DatapackBackpackTemplateManager.Loader.INSTANCE);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(BackpackShapeReloadListener.KEY, BackpackShapeReloadListener.INSTANCE);

		// TODO(port): DataGenerators.gatherData (NeoForge GatherDataEvent) needs a Fabric DataGeneratorEntrypoint; data/ is excluded from the build.
		// TODO(port): Config.SERVER.onConfigLoad()/onConfigReload() were driven by NeoForge ModConfigEvent; Core's in-memory config has no load events.
		// TODO(port): back-slot (Curios) support -> trinkets.
	}
}
