package net.p3pp3rf1y.sophisticatedbackpacks;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.api.v5.ModConfigEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;
import net.neoforged.fml.config.ModConfig;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackShapeReloadListener;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.loot.ChestLootInjection;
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
		net.p3pp3rf1y.sophisticatedcore.util.DebugLog.enableIfFlag("sophisticatedbackpacks");
		ConfigRegistry.INSTANCE.register(SophisticatedBackpacks.MOD_ID, ModConfig.Type.COMMON, Config.COMMON_SPEC);
		ConfigRegistry.INSTANCE.register(SophisticatedBackpacks.MOD_ID, ModConfig.Type.SERVER, Config.SERVER_SPEC);
		ModConfigEvents.loading(SophisticatedBackpacks.MOD_ID).register(config -> {
			if (config.getSpec() == Config.SERVER_SPEC) {
				Config.SERVER.onConfigLoad();
			}
		});
		ModConfigEvents.reloading(SophisticatedBackpacks.MOD_ID).register(config -> {
			if (config.getSpec() == Config.SERVER_SPEC) {
				Config.SERVER.onConfigReload();
			}
		});

		// registries (blocks first: item/menu/entity statics reference them)
		ModDataComponents.register();
		ModBlocks.register();
		ModItems.register();
		RecipeSynchronization.synchronizeRecipeSerializer(ModItems.BASIC_BACKPACK_RECIPE_SERIALIZER.get());
		RecipeSynchronization.synchronizeRecipeSerializer(ModItems.BACKPACK_UPGRADE_RECIPE_SERIALIZER.get());
		RecipeSynchronization.synchronizeRecipeSerializer(ModItems.SMITHING_BACKPACK_UPGRADE_RECIPE_SERIALIZER.get());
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
		ChestLootInjection.register();
		BackpackCommand.register();

		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(RegistryLoader.KEY, new RegistryLoader());
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DatapackBackpackTemplateManager.Loader.KEY, DatapackBackpackTemplateManager.Loader.INSTANCE);
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(BackpackShapeReloadListener.KEY, BackpackShapeReloadListener.INSTANCE);

		// TODO(port): DataGenerators.gatherData (NeoForge GatherDataEvent) needs a Fabric DataGeneratorEntrypoint; data/ is excluded from the build.
		// TODO(port): back-slot (Curios) support -> trinkets.
	}
}
